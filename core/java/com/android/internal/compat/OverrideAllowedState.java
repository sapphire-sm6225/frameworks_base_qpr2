/*
 * Copyright (C) 2019 The Android Open Source Project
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

package com.android.internal.compat;

import android.annotation.NonNull;
import android.os.Parcel;
import android.os.Parcelable;

/**
 * This class contains all the possible override allowed states.
 *
 */
public final class OverrideAllowedState implements Parcelable {
    /**
     * Change can be overridden.
     */
    public static final int ALLOWED = 0;
    /**
     * Change cannot be overridden, due to the app not being debuggable.
     */
    public static final int DISABLED_NOT_DEBUGGABLE = 1;
    /**
     * Change cannot be overridden, due to the build being non-debuggable and the change being
     * non-targetSdk.
     */
    public static final int DISABLED_NON_TARGET_SDK = 2;
    /**
     * Change cannot be overridden, due to the app's targetSdk being above the change's targetSdk.
     */
    public static final int DISABLED_TARGET_SDK_TOO_HIGH = 3;
    /**
     * Package does not exist.
     */
    public static final int PACKAGE_DOES_NOT_EXIST = 4;

    private int mState;
    private int mAppTargetSdk;
    private int mChangeIdTargetSdk;

    private OverrideAllowedState() {
    }

    public OverrideAllowedState(int state, int appTargetSdk, int changeIdTargetSdk) {
        mState = state;
        mAppTargetSdk = appTargetSdk;
        mChangeIdTargetSdk = changeIdTargetSdk;
    }

    public int getAllowedState() {
        return mState;
    }

    public int getChangeIdTargetSdk() {
        return mChangeIdTargetSdk;
    }

    public int getAppTargetSdk() {
        return mAppTargetSdk;
    }

    private void initFromParcel(Parcel parcel) {
        mState = parcel.readInt();
        mAppTargetSdk = parcel.readInt();
        mChangeIdTargetSdk = parcel.readInt();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeInt(mState);
        out.writeInt(mAppTargetSdk);
        out.writeInt(mChangeIdTargetSdk);
    }

    public static final @NonNull Parcelable.Creator<OverrideAllowedState> CREATOR =
            new Parcelable.Creator<OverrideAllowedState>() {
        public OverrideAllowedState createFromParcel(Parcel parcel) {
            OverrideAllowedState info = new OverrideAllowedState();
            info.initFromParcel(parcel);
            return info;
        }
        public OverrideAllowedState[] newArray(int size) {
            return new OverrideAllowedState[size];
        }
    };

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        OverrideAllowedState other = (OverrideAllowedState) obj;
        return this.mState == other.mState;
    }
}
