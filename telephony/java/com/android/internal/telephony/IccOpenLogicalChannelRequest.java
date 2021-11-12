/*
 * Copyright (C) 2021 The Android Open Source Project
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

package com.android.internal.telephony;

import android.annotation.NonNull;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.Parcelable;
import android.telephony.SubscriptionManager;

import java.util.Objects;

/**
 * A data class that wrap all request info to open a logical channel to the ICC card.
 * @hide
 */
public final class IccOpenLogicalChannelRequest implements Parcelable  {

    /**
     * The subscription id used to open the logical channel
     */
    private final int mSubId;
    /**
     * The physical slot index of the ICC card used to open the logical channel
     */
    private final int mSlotIndex;
    /**
     * The calling package name used to verify the identify of the caller
     */
    private final String mCallingPackage;
    /**
     * The application id
     */
    private final String mAid;
    /**
     * The P2 parameter described in ISO 7816-4
     */
    private final int mP2;
    /**
     * A IBinder object for server side to check if the request client is still living.
     */
    private final IBinder mLiveToken;

    /**
     * Constructor of IccOpenLogicalChannelRequest.
     *
     * @param subId the subscription id
     * @param slotIndex the physical slot index of the ICC card
     * @param callingPackage the name of the calling package
     * @param aid the application id. See ETSI 102.221 and 101.220
     * @param p2 the P2 parameter
     *
     * @throws IllegalArgumentException if both subId and slotIndex are invalid
     */
    public IccOpenLogicalChannelRequest(int subId, int slotIndex, @NonNull String callingPackage,
            @NonNull String aid, int p2) {
        if (subId == SubscriptionManager.INVALID_SUBSCRIPTION_ID
                && slotIndex == SubscriptionManager.INVALID_SIM_SLOT_INDEX) {
            throw new IllegalArgumentException("Both subId and slotIndex are invalid");
        }

        this.mSubId = subId;
        this.mSlotIndex = slotIndex;
        this.mCallingPackage = callingPackage;
        this.mAid = aid;
        this.mP2 = p2;
        this.mLiveToken = new Binder();
    }

    /**
     * @return the subscription id in the request
     */
    public int getSubId() {
        return mSubId;
    }

    /**
     * @return the physical slot index of the ICC card in the request
     */
    public int getSlotIndex() {
        return mSlotIndex;
    }

    /**
     * @return the calling package name in the request
     */
    @NonNull
    public String getCallingPackage() {
        return mCallingPackage;
    }

    /**
     * @return the application id in the request
     */
    @NonNull
    public String getAid() {
        return mAid;
    }

    /**
     * @return the P2 parameter in the request
     */
    public int getP2() {
        return mP2;
    }

    /**
     * @return the binder object in the request
     */
    public IBinder getLiveToken() {
        return mLiveToken;
    }

    private IccOpenLogicalChannelRequest(Parcel in) {
        this.mSubId = in.readInt();
        this.mSlotIndex = in.readInt();
        this.mCallingPackage = in.readString();
        this.mAid = in.readString();
        this.mP2 = in.readInt();
        this.mLiveToken = in.readStrongBinder();
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(@NonNull Parcel dest, int flags) {
        dest.writeInt(mSubId);
        dest.writeInt(mSlotIndex);
        dest.writeString(mCallingPackage);
        dest.writeString(mAid);
        dest.writeInt(mP2);
        dest.writeStrongBinder(mLiveToken);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mSubId, mSlotIndex, mCallingPackage, mAid, mP2);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;

        if (!(other instanceof IccOpenLogicalChannelRequest)) {
            return false;
        }

        IccOpenLogicalChannelRequest request = (IccOpenLogicalChannelRequest) other;
        return mSubId == request.mSubId
                && mSlotIndex == request.mSlotIndex
                && mCallingPackage.equals(request.mCallingPackage)
                && mAid.equals(request.mAid)
                && mP2 == request.mP2;
    }

    @Override
    public String toString() {
        return new StringBuilder("IccOpenLogicalChannelRequest{")
                .append("mSubId=").append(mSubId)
                .append(" mSlotIndex=").append(mSlotIndex)
                .append(" mCallingPackage=").append(mCallingPackage)
                .append(" mAid=").append(mAid)
                .append(" mP2=").append(mP2)
                .append(" mLiveToken=").append(mLiveToken)
                .toString();
    }

    public static final @NonNull Parcelable.Creator<IccOpenLogicalChannelRequest> CREATOR =
            new Parcelable.Creator<IccOpenLogicalChannelRequest>() {
                @Override
                public IccOpenLogicalChannelRequest createFromParcel(Parcel source) {
                    return new IccOpenLogicalChannelRequest(source);
                }

                @Override
                public IccOpenLogicalChannelRequest[] newArray(int size) {
                    return new IccOpenLogicalChannelRequest[size];
                }
            };
}
