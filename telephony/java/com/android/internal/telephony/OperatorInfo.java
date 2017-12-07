/*
 * Copyright (C) 2006 The Android Open Source Project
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

import android.os.Parcel;
import android.os.Parcelable;
import android.telephony.ServiceState;
import android.util.SparseArray;

/**
 * {@hide}
 */
public class OperatorInfo implements Parcelable {
    public enum State {
        UNKNOWN,
        AVAILABLE,
        CURRENT,
        FORBIDDEN;
    }

    public enum Rat {
        TYPE_2G,
        TYPE_3G,
        TYPE_LTE,
        UNDEFINED,
    }

    private String mOperatorAlphaLong;
    private String mOperatorAlphaShort;
    private String mOperatorNumeric;

    private State mState = State.UNKNOWN;
    private boolean mIsHome;
    private int mRilRat = ServiceState.RIL_RADIO_TECHNOLOGY_UNKNOWN;

    // Stores the mapping of {@code ServiceState#RIL_RADIO_TECHNOLOGY_*}
    // to {@code Rat#*}
    private static final SparseArray<Rat> RADIO_TECH_RAT_MAP = new SparseArray<Rat>(19);
    static{
        // 2G
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_GSM, Rat.TYPE_2G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_GPRS, Rat.TYPE_2G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_EDGE, Rat.TYPE_2G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_1xRTT, Rat.TYPE_2G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_IS95A, Rat.TYPE_2G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_IS95B, Rat.TYPE_2G);

        // 3G
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_UMTS, Rat.TYPE_3G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_EVDO_0, Rat.TYPE_3G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_EVDO_A, Rat.TYPE_3G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_HSDPA, Rat.TYPE_3G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_HSUPA, Rat.TYPE_3G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_HSPA, Rat.TYPE_3G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_EVDO_B, Rat.TYPE_3G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_EHRPD, Rat.TYPE_3G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_HSPAP, Rat.TYPE_3G);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_TD_SCDMA, Rat.TYPE_3G);

        // LTE
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_LTE, Rat.TYPE_LTE);
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_LTE_CA, Rat.TYPE_LTE);

        // UNDEFINED
        RADIO_TECH_RAT_MAP.put(ServiceState.RIL_RADIO_TECHNOLOGY_UNKNOWN, Rat.UNDEFINED);
    }

    public String
    getOperatorAlphaLong() {
        return mOperatorAlphaLong;
    }

    public String
    getOperatorAlphaShort() {
        return mOperatorAlphaShort;
    }

    public String
    getOperatorNumeric() {
        return mOperatorNumeric;
    }

    /**
     * Get current rilRat
     * @see {@code ServiceState#RIL_RADIO_TECHNOLOGY_*}
     *
     * @return rilRat
     */
    public int
    getRilRat() {
        return mRilRat;
    }

    public State
    getState() {
        return mState;
    }

    /**
     * Returns true if the operator is the current network.
     */
    public boolean
    isCurrent() {
        return mState == State.CURRENT;
    }

    /**
     * Returns true if the operator is forbidden.
     */
    public boolean
    isForbidden() {
        return mState == State.FORBIDDEN;
    }

    /**
     * Returns true if the operator is in home network.
     */
    public boolean
    isHome() {
        return mIsHome;
    }

    public OperatorInfo(String operatorAlphaLong,
                String operatorAlphaShort,
                String operatorNumeric,
                State state,
                int rat,
                boolean home) {
        mOperatorAlphaLong = operatorAlphaLong;
        mOperatorAlphaShort = operatorAlphaShort;
        mOperatorNumeric = operatorNumeric;
        mState = state;
        mRilRat = rat;
        mIsHome = home;
    }

    public OperatorInfo(String operatorAlphaLong,
                String operatorAlphaShort,
                String operatorNumeric,
                String stateString,
                int rat,
                boolean isHome) {
        this (operatorAlphaLong, operatorAlphaShort,
                operatorNumeric, rilStateToState(stateString), rat, isHome);
    }

    public OperatorInfo(String operatorAlphaLong,
                        String operatorAlphaShort,
                        String operatorNumeric,
                        String stateString) {
        this (operatorAlphaLong, operatorAlphaShort,
                operatorNumeric, rilStateToState(stateString),
                ServiceState.RIL_RADIO_TECHNOLOGY_UNKNOWN, false);
    }

    public OperatorInfo(String operatorAlphaLong,
            String operatorAlphaShort,
            String operatorNumeric) {
        this(operatorAlphaLong, operatorAlphaShort, operatorNumeric, State.UNKNOWN,
                ServiceState.RIL_RADIO_TECHNOLOGY_UNKNOWN, false);
    }

    public OperatorInfo(String operatorAlphaLong,
                        String operatorAlphaShort,
                        String operatorNumeric,
                        int rilRat) {
        this(operatorAlphaLong, operatorAlphaShort, operatorNumeric, State.UNKNOWN, rilRat, false);
    }

    /**
     * See state strings defined in ril.h RIL_REQUEST_QUERY_AVAILABLE_NETWORKS
     */
    private static State rilStateToState(String s) {
        if (s.equals("unknown")) {
            return State.UNKNOWN;
        } else if (s.equals("available")) {
            return State.AVAILABLE;
        } else if (s.equals("current")) {
            return State.CURRENT;
        } else if (s.equals("forbidden")) {
            return State.FORBIDDEN;
        } else {
            throw new RuntimeException(
                "RIL impl error: Invalid network state '" + s + "'");
        }
    }

    /**
     * Convert rilRat to Rat.
     * @param rilRat the rat information of operator, valid values as defined by
     *        {@code ServiceState#RIL_RADIO_TECHNOLOGY_*}
     *
     * @return {@code Rat}
     */
    public static Rat rilRatToRat(int rilRat) {
        return RADIO_TECH_RAT_MAP.get(rilRat, Rat.UNDEFINED);
    }

    @Override
    public String toString() {
        return "OperatorInfo " + mOperatorAlphaLong
                + "/" + mOperatorAlphaShort
                + "/" + mOperatorNumeric
                + "/" + mState
                + "/" + mRilRat
                + "/" + mIsHome;
    }

    /**
     * Parcelable interface implemented below.
     * This is a simple effort to make OperatorInfo parcelable rather than
     * trying to make the conventional containing object (AsyncResult),
     * implement parcelable.  This functionality is needed for the
     * NetworkQueryService to fix 1128695.
     */

    @Override
    public int describeContents() {
        return 0;
    }

    /**
     * Implement the Parcelable interface.
     * Method to serialize a OperatorInfo object.
     */
    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(mOperatorAlphaLong);
        dest.writeString(mOperatorAlphaShort);
        dest.writeString(mOperatorNumeric);
        dest.writeSerializable(mState);
        dest.writeInt(mRilRat);
        dest.writeBoolean(mIsHome);
    }

    /**
     * Implement the Parcelable interface
     * Method to deserialize a OperatorInfo object, or an array thereof.
     */
    public static final Creator<OperatorInfo> CREATOR =
        new Creator<OperatorInfo>() {
            @Override
            public OperatorInfo createFromParcel(Parcel in) {
                OperatorInfo opInfo = new OperatorInfo(
                        in.readString(), /*operatorAlphaLong*/
                        in.readString(), /*operatorAlphaShort*/
                        in.readString(), /*operatorNumeric*/
                        (State) in.readSerializable(), /*state*/
                        in.readInt(),    /*rat*/
                        in.readBoolean());  /*isHome*/
                return opInfo;
            }

            @Override
            public OperatorInfo[] newArray(int size) {
                return new OperatorInfo[size];
            }
        };
}
