/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.server.concurrent;

import android.annotation.NonNull;
import android.annotation.Nullable;
import android.os.Binder;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.Trace;

import com.android.internal.os.BackgroundThread;
import com.android.internal.util.ConcurrentUtils;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Standardized executor abstraction for Android system_server.
 *
 * Provides execution tiers for lightweight, background, blocking, and sequential tasks with
 * automatic Perfetto tracing attribution and WorkSource / Binder calling identity propagation.
 */
@android.ravenwood.annotation.RavenwoodKeepWholeClass
public final class SystemServerExecutors {

    private static final Executor sLightweightExecutor;
    private static final Executor sBackgroundExecutor;
    private static final Executor sBlockingExecutor;

    static {
        int cpus = Runtime.getRuntime().availableProcessors();

        ThreadPoolExecutor lightweightPool = new ThreadPoolExecutor(
                cpus,
                cpus,
                60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                new SystemServerThreadFactory("SystemServerExecutors-lightweight",
                        Process.THREAD_PRIORITY_DEFAULT));
        lightweightPool.allowCoreThreadTimeOut(true);
        sLightweightExecutor = new AttributedExecutor(lightweightPool);

        int bgCpus = Math.min(4, cpus);
        ThreadPoolExecutor backgroundPool = new ThreadPoolExecutor(
                bgCpus,
                bgCpus,
                60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                new SystemServerThreadFactory("SystemServerExecutors-background",
                        Process.THREAD_PRIORITY_BACKGROUND));
        backgroundPool.allowCoreThreadTimeOut(true);
        sBackgroundExecutor = new AttributedExecutor(backgroundPool);

        ThreadPoolExecutor blockingPool = new ThreadPoolExecutor(
                0,
                32,
                60L, TimeUnit.SECONDS,
                new SynchronousQueue<>(),
                new SystemServerThreadFactory("SystemServerExecutors-blocking",
                        Process.THREAD_PRIORITY_DEFAULT),
                new ThreadPoolExecutor.CallerRunsPolicy());
        sBlockingExecutor = new AttributedExecutor(blockingPool);
    }

    private SystemServerExecutors() {}

    /**
     * Bounded thread pool tier for CPU-bound or lightweight work.
     * Core & max size: {@link Runtime#availableProcessors()}, thread priority: DEFAULT.
     */
    @NonNull
    public static Executor lightweight() {
        return sLightweightExecutor;
    }

    /**
     * Bounded thread pool tier for background work.
     * Core & max size: {@code Math.min(4, Runtime.availableProcessors())}, thread priority: BACKGROUND.
     */
    @NonNull
    public static Executor background() {
        return sBackgroundExecutor;
    }

    /**
     * Dynamic cached thread pool tier for blocking/IO work.
     * Core size: 0, max size: 32, idle timeout: 60s, thread priority: DEFAULT.
     */
    @NonNull
    public static Executor blocking() {
        return sBlockingExecutor;
    }

    /**
     * FIFO serialized execution backed by a shared parent pool.
     */
    @NonNull
    public static Executor sequential(@NonNull Executor parentPool) {
        Objects.requireNonNull(parentPool, "parentPool must not be null");
        return new AttributedExecutor(ConcurrentUtils.newSequentialExecutor(parentPool));
    }

    /**
     * Wrapper executor that captures caller attribution, WorkSource UID, and Binder calling
     * identity at submission time, and sets them up around the task execution.
     */
    private static class AttributedExecutor implements Executor {
        private final Executor mDelegate;

        AttributedExecutor(Executor delegate) {
            mDelegate = Objects.requireNonNull(delegate);
        }

        @Override
        public void execute(@NonNull Runnable command) {
            Objects.requireNonNull(command, "command must not be null");

            String callerAttribution = Trace.isTagEnabled(Trace.TRACE_TAG_SYSTEM_SERVER)
                    ? getCallerAttribution() : null;
            int workSourceUid = Binder.getCallingWorkSourceUid();
            long identityToken = Binder.clearCallingIdentity();
            Binder.restoreCallingIdentity(identityToken);

            mDelegate.execute(() -> {
                long previousIdentityToken = Binder.clearCallingIdentity();
                Binder.restoreCallingIdentity(identityToken);
                long previousWorkSourceToken = Binder.setCallingWorkSourceUid(workSourceUid);
                if (callerAttribution != null) {
                    Trace.traceBegin(Trace.TRACE_TAG_SYSTEM_SERVER, callerAttribution);
                }
                try {
                    command.run();
                } finally {
                    if (callerAttribution != null) {
                        Trace.traceEnd(Trace.TRACE_TAG_SYSTEM_SERVER);
                    }
                    Binder.restoreCallingWorkSource(previousWorkSourceToken);
                    Binder.restoreCallingIdentity(previousIdentityToken);
                }
            });
        }
    }

    private static String getCallerAttribution() {
        StackTraceElement[] stackTrace = new Throwable().getStackTrace();
        for (StackTraceElement element : stackTrace) {
            String className = element.getClassName();
            if (className.equals(SystemServerExecutors.class.getName())
                    || className.startsWith(SystemServerExecutors.class.getName() + "$")) {
                continue;
            }
            String simpleName = className.substring(className.lastIndexOf('.') + 1);
            return simpleName + "#" + element.getMethodName();
        }
        return "UnknownCaller";
    }

    private static class SystemServerThreadFactory implements ThreadFactory {
        private final String mNamePrefix;
        private final int mPriority;
        private final AtomicInteger mCount = new AtomicInteger(1);

        SystemServerThreadFactory(String namePrefix, int priority) {
            mNamePrefix = namePrefix;
            mPriority = priority;
        }

        @Override
        public Thread newThread(@NonNull Runnable r) {
            return new Thread(null, () -> {
                Process.setThreadPriority(mPriority);
                r.run();
            }, mNamePrefix + "-" + mCount.getAndIncrement());
        }
    }

    /**
     * Flag-gated execution helper that transparently routes execution and platform callback
     * registration between standardized SystemServerExecutors tiers and legacy service Handlers.
     */
    public static final class Dispatcher implements Executor {
        private final Executor mExecutor;
        private final Supplier<Handler> mLegacyHandlerSupplier;
        private volatile Handler mLegacyHandler;

        private Dispatcher(@NonNull Executor executor, @NonNull Supplier<Handler> legacySupplier) {
            mExecutor = Objects.requireNonNull(executor);
            mLegacyHandlerSupplier = Objects.requireNonNull(legacySupplier);
        }

        public static boolean isMigrationEnabled() {
            return com.android.server.flags.Flags.systemServerExecutorMigration();
        }

        /** Standard background thread tier backed by shared background pool or lazy HandlerThread. */
        public static Dispatcher createBackground(@NonNull String legacyThreadName) {
            return create(background(), legacyThreadName, Process.THREAD_PRIORITY_BACKGROUND);
        }

        /** Sequential execution on background tier (guarantees FIFO order without thread lock-in). */
        public static Dispatcher createSequentialBackground(@NonNull String legacyThreadName) {
            return create(sequential(background()), legacyThreadName, Process.THREAD_PRIORITY_BACKGROUND);
        }

        /** Sequential execution on blocking tier (for filesystem / storage / blocking network I/O). */
        public static Dispatcher createSequentialBlocking(@NonNull String legacyThreadName) {
            return create(sequential(blocking()), legacyThreadName, Process.THREAD_PRIORITY_DEFAULT);
        }

        public static Dispatcher create(@NonNull Executor targetExecutor,
                @NonNull String legacyThreadName, int legacyPriority) {
            return new Dispatcher(targetExecutor, () -> {
                HandlerThread thread = new HandlerThread(legacyThreadName, legacyPriority);
                thread.start();
                return thread.getThreadHandler();
            });
        }

        public static Dispatcher create(@NonNull Executor targetExecutor,
                @NonNull Supplier<Handler> legacyHandlerSupplier) {
            return new Dispatcher(targetExecutor, legacyHandlerSupplier);
        }

        private Handler getLegacyHandler() {
            if (mLegacyHandler == null) {
                synchronized (this) {
                    if (mLegacyHandler == null) {
                        mLegacyHandler = mLegacyHandlerSupplier.get();
                    }
                }
            }
            return mLegacyHandler;
        }

        /** Submit task for immediate execution on active execution path. */
        @Override
        public void execute(@NonNull Runnable command) {
            Objects.requireNonNull(command, "command must not be null");
            if (isMigrationEnabled()) {
                mExecutor.execute(command);
            } else {
                getLegacyHandler().post(command);
            }
        }

        /** Submit task for delayed execution. Uses shared system background thread wakeup when migration is ON. */
        public void postDelayed(@NonNull Runnable command, long delayMillis) {
            Objects.requireNonNull(command, "command must not be null");
            if (isMigrationEnabled()) {
                BackgroundThread.getHandler()
                        .postDelayed(() -> mExecutor.execute(command), delayMillis);
            } else {
                getLegacyHandler().postDelayed(command, delayMillis);
            }
        }

        /**
         * Returns a Handler for framework registration APIs (e.g. PackageMonitor, ContentObserver,
         * ConnectivityManager callbacks) requiring a Handler parameter.
         */
        @NonNull
        public Handler getRegistrationHandler() {
            return isMigrationEnabled()
                    ? BackgroundThread.getHandler()
                    : getLegacyHandler();
        }

        @NonNull
        public Looper getRegistrationLooper() {
            return getRegistrationHandler().getLooper();
        }
    }
}
