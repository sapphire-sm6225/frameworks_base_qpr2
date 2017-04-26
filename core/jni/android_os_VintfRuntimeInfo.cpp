/*
 * Copyright (C) 2017 The Android Open Source Project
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

#define LOG_TAG "VintfRuntimeInfo"
//#define LOG_NDEBUG 0

#include <JNIHelp.h>
#include <vintf/VintfObject.h>
#include <vintf/parse_string.h>
#include <vintf/parse_xml.h>

#include "core_jni_helpers.h"

namespace android {

using vintf::RuntimeInfo;
using vintf::VintfObject;

static jclass gStringClass;

static struct {
    jclass clazz;
    jmethodID constructorWithCapacity;
    jmethodID put;
} gHashMap;

#define GET_RUNTIME_INFO_OR_RETURN(varname, def)                \
    const RuntimeInfo *varname = VintfObject::GetRuntimeInfo(); \
    if (varname == nullptr) return def;                         \

#define MAP_STRING_METHOD(javaMethod, cppString)                                       \
    static jstring android_os_VintfRuntimeInfo_##javaMethod(JNIEnv* env, jclass clazz) \
    {                                                                                  \
        GET_RUNTIME_INFO_OR_RETURN(info, nullptr);                                     \
        return env->NewStringUTF((cppString).c_str());                                 \
    }                                                                                  \

MAP_STRING_METHOD(getCpuInfo, info->cpuInfo());
MAP_STRING_METHOD(getOsName, info->osName());
MAP_STRING_METHOD(getNodeName, info->nodeName());
MAP_STRING_METHOD(getOsRelease, info->osRelease());
MAP_STRING_METHOD(getOsVersion, info->osVersion());
MAP_STRING_METHOD(getHardwareId, info->hardwareId());
MAP_STRING_METHOD(getKernelVersion, vintf::to_string(info->kernelVersion()));
MAP_STRING_METHOD(getBootAvbVersion, vintf::to_string(info->bootAvbVersion()));
MAP_STRING_METHOD(getBootVbmetaAvbVersion, vintf::to_string(info->bootVbmetaAvbVersion()));


static jlong android_os_VintfRuntimeInfo_getKernelSepolicyVersion(JNIEnv *env, jclass clazz)
{
    GET_RUNTIME_INFO_OR_RETURN(info, 0);
    return static_cast<jlong>(info->kernelSepolicyVersion());
}

static jobject android_os_VintfRuntimeInfo_getKernelConfigs(JNIEnv *env, jclass clazz)
{
    GET_RUNTIME_INFO_OR_RETURN(info, nullptr);
    const auto &cConfigs = info->kernelConfigs();
    jobject jConfigs = env->NewObject(gHashMap.clazz, gHashMap.constructorWithCapacity,
            cConfigs.size());
    for (const auto &pair : cConfigs) {
        (void)env->CallObjectMethod(jConfigs, gHashMap.put,
                env->NewStringUTF(pair.first.c_str()), env->NewStringUTF(pair.second.c_str()));
    }
    return jConfigs;
}

static jobjectArray android_os_VintfRuntimeInfo_getSepolicyFilePaths(JNIEnv* env, jclass clazz) {
    GET_RUNTIME_INFO_OR_RETURN(info, nullptr);
    const auto &cPaths = info->sepolicyFilePaths();
    jobjectArray jPaths = env->NewObjectArray(cPaths.size(), gStringClass, nullptr);
    for (size_t i = 0; i < cPaths.size(); ++i) {
        env->SetObjectArrayElement(jPaths, i, env->NewStringUTF(cPaths[i].c_str()));
    }
    return jPaths;
}

// ----------------------------------------------------------------------------

static const JNINativeMethod gVintfRuntimeInfoMethods[] = {
    {"getKernelSepolicyVersion", "()J", (void*)android_os_VintfRuntimeInfo_getKernelSepolicyVersion},
    {"getCpuInfo", "()Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getCpuInfo},
    {"getOsName", "()Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getOsName},
    {"getNodeName", "()Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getNodeName},
    {"getOsRelease", "()Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getOsRelease},
    {"getOsVersion", "()Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getOsVersion},
    {"getHardwareId", "()Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getHardwareId},
    {"getKernelVersion", "()Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getKernelVersion},
    {"getBootAvbVersion", "()Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getBootAvbVersion},
    {"getBootVbmetaAvbVersion", "()Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getBootVbmetaAvbVersion},
    {"getKernelConfigs", "()Ljava/util/Map;", (void*)android_os_VintfRuntimeInfo_getKernelConfigs},
    {"getSepolicyFilePaths", "()[Ljava/lang/String;", (void*)android_os_VintfRuntimeInfo_getSepolicyFilePaths},
};

const char* const kVintfRuntimeInfoPathName = "android/os/VintfRuntimeInfo";

int register_android_os_VintfRuntimeInfo(JNIEnv* env)
{
    jclass clazz = FindClassOrDie(env, "java/lang/String");
    gStringClass = MakeGlobalRefOrDie(env, clazz);

    clazz = FindClassOrDie(env, "java/util/HashMap");
    gHashMap.clazz = MakeGlobalRefOrDie(env, clazz);
    gHashMap.constructorWithCapacity = GetMethodIDOrDie(env, clazz, "<init>", "(I)V");
    gHashMap.put = GetMethodIDOrDie(env, clazz, "put",
            "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;");

    return RegisterMethodsOrDie(env, kVintfRuntimeInfoPathName, gVintfRuntimeInfoMethods, NELEM(gVintfRuntimeInfoMethods));
}

};
