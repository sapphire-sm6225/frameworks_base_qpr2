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

package com.android.server.connectivity;

import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.os.UserHandle;
import android.provider.Settings;

public class SystemServicesImpl implements Vpn.SystemServices {
    private final Context mContext;

    public SystemServicesImpl(Context context) {
        mContext = context;
    }

    public PendingIntent pendingIntentGetActivityAsUser(Intent intent, int flags, UserHandle user) {
        return PendingIntent.getActivityAsUser(mContext, 0 /*request*/, intent, flags,
                null /*options*/, user);
    }

    public void settingsSecurePutStringForUser(String key, String value, int userId) {
        Settings.Secure.putStringForUser(mContext.getContentResolver(), key, value, userId);
    }

    public void settingsSecurePutIntForUser(String key, int value, int userId) {
        Settings.Secure.putIntForUser(mContext.getContentResolver(), key, value, userId);
    }

    public String settingsSecureGetStringForUser(String key, int userId) {
        return Settings.Secure.getStringForUser(mContext.getContentResolver(), key, userId);
    }

    public int settingsSecureGetIntForUser(String key, int def, int userId) {
        return Settings.Secure.getIntForUser(mContext.getContentResolver(), key, def, userId);
    }
}

