//
// Copyright (C) 2018 The Android Open Source Project
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//      http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.
//

#include <stdint.h>

#include <memory>
#include <mutex>
#include <vector>

#include <android-base/file.h>
#include <android-base/logging.h>
#include <android-base/thread_annotations.h>
#include <android-base/unique_fd.h>
#include <art_method-inl.h>
#include <dex/dex_file_annotations.h>
#include <globals.h>
#include <mirror/class-inl.h>
#include <monitor_objects_stack_visitor.h>
#include <runtime.h>
#include <runtime_callbacks.h>
#include <scoped_thread_state_change-inl.h>
#include <stack.h>
#include <thread.h>
#include <thread_list.h>
#include <tombstoned/tombstoned.h>

#include <proto/anr.pb.h>

namespace android {
namespace anr {

class AnrProtobufSigquitHandler : public art::RuntimeSigQuitCallback {
 public:
    void SigQuit() override REQUIRES_SHARED(art::Locks::mutator_lock_) {
        LOG(ERROR) << "Sigquit dumping";

        using namespace art;

        struct MyVisitor : public art::MonitorObjectsStackVisitor {
            MyVisitor(Thread* thread, Context* context, proto::Thread* proto_thread_)
                    : MonitorObjectsStackVisitor(thread, context, false, true),
                      proto_thread(proto_thread_),
                      current_frame(nullptr) {}

            VisitMethodResult StartMethod(art::ArtMethod* m, size_t frame_nr ATTRIBUTE_UNUSED)
                    override
                    REQUIRES_SHARED(Locks::mutator_lock_) {
                m = m->GetInterfaceMethodIfProxy(kRuntimePointerSize);
                ObjPtr<mirror::Class> c = m->GetDeclaringClass();
                ObjPtr<mirror::DexCache> dex_cache = c->GetDexCache();
                int line_number = -1;
                if (dex_cache != nullptr) {  // be tolerant of bad input
                    const DexFile* dex_file = dex_cache->GetDexFile();
                    line_number = annotations::GetLineNumFromPC(dex_file, m, GetDexPc(false));
                }

                current_frame = proto_thread->add_stack();

                current_frame->set_method(m->PrettyMethod(false));
                current_frame->set_line(line_number);
                if (m->IsNative()) {
                    current_frame->set_native(true);
                } else {
                    const char* source_file(m->GetDeclaringClassSourceFile());
                    if (source_file != nullptr) {
                        current_frame->set_source(source_file);
                    }
                }
                // Go and visit locks.
                return VisitMethodResult::kContinueMethod;
            }

            VisitMethodResult EndMethod(ArtMethod* m ATTRIBUTE_UNUSED) OVERRIDE {
                current_frame = nullptr;
                return VisitMethodResult::kContinueMethod;
            }

            void VisitWaitingObject(mirror::Object* obj, ThreadState state ATTRIBUTE_UNUSED)
                    OVERRIDE
                    REQUIRES_SHARED(Locks::mutator_lock_) {
                proto::ObjectIdentifier* wait_obj = current_frame->mutable_wait_on();
                SetObject(obj, wait_obj);
            }
            void VisitSleepingObject(mirror::Object* obj ATTRIBUTE_UNUSED) OVERRIDE
                    REQUIRES_SHARED(Locks::mutator_lock_) {
                // TODO: Implement?
            }
            void VisitBlockedOnObject(mirror::Object* obj,
                                      ThreadState state ATTRIBUTE_UNUSED,
                                      uint32_t owner_tid ATTRIBUTE_UNUSED)
                    OVERRIDE
                    REQUIRES_SHARED(Locks::mutator_lock_) {
                proto::ObjectIdentifier* blocked_obj = current_frame->mutable_blocked_on();
                SetObject(obj, blocked_obj);
            }
            void VisitLockedObject(mirror::Object* obj) OVERRIDE
                    REQUIRES_SHARED(Locks::mutator_lock_) {
                proto::ObjectIdentifier* locked_obj = current_frame->add_locked();
                SetObject(obj, locked_obj);
            }

            void SetObject(mirror::Object* obj, proto::ObjectIdentifier* proto_obj)
                    REQUIRES_SHARED(Locks::mutator_lock_) {
                if (obj == nullptr) {
                    // Do nothing. Empty ObjectIdentifier.
                } else {
                    proto_obj->set_type(obj->PrettyTypeOf());
                    if ((obj->GetLockWord(true).GetState() == LockWord::kThinLocked)
                            && Locks::mutator_lock_->IsExclusiveHeld(Thread::Current())) {
                        // Getting the identity hashcode here would result in lock inflation and
                        // suspension of the current thread, which isn't safe if this is the only
                        // runnable thread.
                        proto_obj->set_hash(static_cast<int32_t>(reinterpret_cast<intptr_t>(obj)));
                    } else {
                        proto_obj->set_hash(obj->IdentityHashCode());
                    }
                }
            }

            proto::Thread* proto_thread;
            proto::StackFrame* current_frame;
        };

        class AnrCheckpoint : public Closure {
         public:
            explicit AnrCheckpoint(proto::Process* process) : process_(process), barrier_(0) {}

            void Run(Thread* thread) OVERRIDE {
                // Note thread and self may not be equal if thread was already suspended at the
                // point of the request.
                Thread* self = Thread::Current();
                CHECK(self != nullptr);
                proto::Thread* proto_thread;
                {
                    std::lock_guard<std::mutex> lock(process_mutex_);
                    proto_thread = process_->add_threads();
                }
                std::string thread_name;
                thread->GetThreadName(thread_name);
                if (!thread_name.empty()) {
                    proto_thread->set_name(thread_name);
                }
                proto_thread->set_tid(thread->GetTid());
                {
                    ScopedObjectAccess soa(self);

                    // If flip_function is not null, it means we have run a checkpoint
                    // before the thread wakes up to execute the flip function and the
                    // thread roots haven't been forwarded.  So the following access to
                    // the roots (locks or methods in the frames) would be bad. Run it
                    // here. TODO: clean up.
                    {
                      Closure* flip_func = thread->GetFlipFunction();
                      if (flip_func != nullptr) {
                        flip_func->Run(thread);
                      }
                    }

                    // Dumping the Java stack involves the verifier for locks. The verifier operates under the
                    // assumption that there is no exception pending on entry. Thus, stash any pending exception.
                    // Thread::Current() instead of this in case a thread is dumping the stack of another suspended
                    // thread.
                    StackHandleScope<1> scope(self);
                    Handle<mirror::Throwable> exc;
                    bool have_exception = false;
                    if (thread->IsExceptionPending()) {
                      exc = scope.NewHandle(thread->GetException());
                      thread->ClearException();
                      have_exception = true;
                    }

                    std::unique_ptr<Context> context(Context::Create());
                    MyVisitor visitor(thread, context.get(), proto_thread);
                    visitor.WalkStack();

                    if (have_exception) {
                        thread->SetException(exc.Get());
                    }
                }
                barrier_.Pass(self);
            }

            void WaitForThreadsToRunThroughCheckpoint(size_t threads_running_checkpoint) {
                Thread* self = Thread::Current();
                ScopedThreadStateChange tsc(self, kWaitingForCheckPointsToRun);
                bool timed_out = barrier_.Increment(self, threads_running_checkpoint, 10000);
                // TODO: Do something on timeout?
                UNUSED(timed_out);
            }


         private:
            std::mutex process_mutex_;
            proto::Process* process_ GUARDED_BY(process_mutex_);
            Barrier barrier_;
        };

        std::unique_ptr<proto::Process> process(new proto::Process());
        {
            std::string current_cmd_line;
            if (android::base::ReadFileToString("/proc/self/cmdline", &current_cmd_line)) {
                current_cmd_line.resize(current_cmd_line.find_last_not_of('\0') + 1);
                std::replace(current_cmd_line.begin(), current_cmd_line.end(), '\0', ' ');
                process->set_name(current_cmd_line);
            }
        }
        AnrCheckpoint checkpoint(process.get());
        size_t threads_running_checkpoint =
            Runtime::Current()->GetThreadList()->RunCheckpoint(&checkpoint);
        if (threads_running_checkpoint != 0) {
            checkpoint.WaitForThreadsToRunThroughCheckpoint(threads_running_checkpoint);
        }

        Write(process.get());
    }

    void Write(proto::Process* process) {
        using namespace art;

        android::base::unique_fd tombstone_fd;
        android::base::unique_fd output_fd;
        if (!tombstoned_connect(getpid(), &tombstone_fd, &output_fd, kDebuggerdJavaBacktrace)) {
            LOG(ERROR) << "Could not send ANR protobuf to tombstoned";
        }
        // Suspend while writing, to not block GC.
        ScopedThreadStateChange tsc(Thread::Current(), kWaitingForSignalCatcherOutput);

        // TODO: serialize process.
        size_t size = process->ByteSize();
        std::unique_ptr<uint8_t[]> data(new uint8_t[size]);
        process->SerializeWithCachedSizesToArray(data.get());

        bool success = android::base::WriteFully(output_fd.get(), data.get(), size);
        if (!success) {
            // Truncate the file.
            ftruncate64(output_fd.get(), 0);
        }
        output_fd.reset();

        if (!tombstoned_notify_completion(tombstone_fd)) {
            PLOG(WARNING) << "Unable to notify tombstoned of dump completion";
        }
    }
};

static std::unique_ptr<AnrProtobufSigquitHandler> anr_handler;

// Note: plugins are loaded during startup, at which point there is only one thread.
extern "C" bool ArtPlugin_Initialize() REQUIRES(art::Locks::mutator_lock_) {
    LOG(ERROR) << "Loaded anrprotobuf";

    anr_handler.reset(new AnrProtobufSigquitHandler());

    art::Runtime::Current()->GetRuntimeCallbacks()->AddRuntimeSigQuitCallback(
            anr_handler.get());

    return true;
}

// Note: plugins are unloaded during shutdown, at which point under normal conditions the main
//       thread is the only remaining thread.
extern "C" bool ArtPlugin_Deinitialize() REQUIRES(art::Locks::mutator_lock_) {
    if (anr_handler != nullptr) {
        art::Runtime::Current()->GetRuntimeCallbacks()->RemoveRuntimeSigQuitCallback(
                anr_handler.get());
        anr_handler.reset();
    }
    return true;
}

}  // namespace anr
}  // namespace android
