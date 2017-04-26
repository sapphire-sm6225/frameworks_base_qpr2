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

package android.os;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import android.util.Log;

/**
 * Object returned by VintfObject.getRuntimeInfo(). Methods return null / 0 on any error.
 *
 * @hide
 */
public class VintfRuntimeInfo {

    private static final String LOG_TAG = "VintfObject";

    private VintfRuntimeInfo() {}

    public static native long getKernelSepolicyVersion();
    public static native String getCpuInfo();
    public static native String getOsName();
    public static native String getNodeName();
    public static native String getOsRelease();
    public static native String getOsVersion();
    public static native String getHardwareId();
    public static native String getKernelVersion();
    public static native String getBootAvbVersion();
    public static native String getBootVbmetaAvbVersion();

}
