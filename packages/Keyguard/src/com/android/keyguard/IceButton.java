/*
 * Copyright (C) 2016 The Android Open Source Project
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
 * limitations under the License
 */

package com.android.keyguard;

import com.android.internal.widget.LockPatternUtils;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.Button;
import android.util.Log;
import android.content.Intent;
import android.provider.Settings;
import android.os.UserHandle;

import com.android.keyguard.KeyguardUpdateMonitor;
import com.android.keyguard.R;

/**
 * This class implements ICE button that launches the
 * Contacts Application in ICE mode. The Contacts Application will
 * display available ICE tagged information for the user.
 */
public class IceButton extends Button {

    private static final String TAG = "IceButton";
    private static final boolean DEBUG = false;
    private LockPatternUtils mLockPatternUtils;
    private static final String ACTION_SHOW_ICE =
            "com.android.contacts.action.SHOW_ICE";
    private static final String SHOW_ICE_BUTTON_IN_LOCKSCREEN =
            "show_ice_button";

    public IceButton(Context context) {
        this(context, null);
    }

    public IceButton(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mLockPatternUtils = new LockPatternUtils(mContext);

        boolean iceEnabled = false;
        boolean iceSupported = getResources().
                getBoolean(R.bool.config_enableIceButtonInLockScreen);
        boolean iceIconEnabled = getResources().
                getBoolean(R.bool.config_enableIceIconInLockScreen);
        int iceLabelIndex = getResources().
                getInteger(R.integer.config_IceButtonLabelIndex);

        if (iceSupported) {
            try {
                iceEnabled = (1 == Settings.Secure.getIntForUser(
                        mContext.getContentResolver(),
                        SHOW_ICE_BUTTON_IN_LOCKSCREEN,
                        KeyguardUpdateMonitor.getCurrentUser()));
                if (DEBUG) {
                    Log.d(TAG, "ICE button: " + iceEnabled);
                }
            } catch (Settings.SettingNotFoundException e) {
                Log.e(TAG, "ICE setting not found");
            }
        }

        if (iceSupported && iceEnabled) {
            setVisibility(View.VISIBLE);
        } else {
            setVisibility(View.GONE);
        }

        if (!iceIconEnabled) {
            // Disable icon
            setCompoundDrawablesWithIntrinsicBounds(0, 0, 0, 0);
        }

        if (iceLabelIndex == 0) {
            // Set long label
            setText(getResources().getString(R.string.keyguard_ice_button_label_0));
        } else if (iceLabelIndex == 1) {
            // Set short label
            setText(getResources().getString(R.string.keyguard_ice_button_label_1));
        }

        setOnClickListener(new OnClickListener() {
            public void onClick(View v) {
                launchIceContactInfo();
            }
        });
    }

    /**
     * Launches Contacts in ICE mode.
     */
    private void launchIceContactInfo() {
        Intent intent = new Intent(ACTION_SHOW_ICE);

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);

        mContext.startActivityAsUser(intent,
                new UserHandle(KeyguardUpdateMonitor.getCurrentUser()));

        if (DEBUG) {
            Log.d(TAG, "Starts Contacts: " + ACTION_SHOW_ICE);
        }
    }
}
