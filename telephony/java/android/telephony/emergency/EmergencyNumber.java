/*
 * Copyright (C) 2018 The Android Open Source Project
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

package android.telephony.emergency;

import android.annotation.IntDef;
import android.hardware.radio.V1_3.EmergencyServiceCategory;
import android.os.Parcel;
import android.os.Parcelable;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A parcelable class that wraps and retrieves the information of number, service category(s) and
 * country code for a specific emergency number.
 */
public final class EmergencyNumber implements Parcelable {

    private static final String LOG_TAG = "EmergencyNumber";

    /**
     * Defining Emergency Service Category as follows:
     *  - General emergency call, all categories;
     *  - Police;
     *  - Ambulance;
     *  - Fire Brigade;
     *  - Marine Guard;
     *  - Mountain Rescue;
     *  - Manually Initiated eCall (MIeC);
     *  - Automatically Initiated eCall (AIeC);
     *
     * If the emergency number is not in a general emergency service category
     * {@link #EMERGENCY_SERVICE_CATEGORY_GENERIC}, it may have multiple other defined emergency
     * service categories.
     *
     *  Reference: 3GPP TS 22.101 version 9.1.0 Release 9
     */
    @IntDef(flag = true, prefix = { "EMERGENCY_SERVICE_CATEGORY_" }, value = {
            EMERGENCY_SERVICE_CATEGORY_GENERIC,
            EMERGENCY_SERVICE_CATEGORY_POLICE,
            EMERGENCY_SERVICE_CATEGORY_AMBULANCE,
            EMERGENCY_SERVICE_CATEGORY_BRIGADE,
            EMERGENCY_SERVICE_CATEGORY_MARINE_GUARD,
            EMERGENCY_SERVICE_CATEGORY_MOUNTAIN_RESCUE,
            EMERGENCY_SERVICE_CATEGORY_MIEC,
            EMERGENCY_SERVICE_CATEGORY_AIEC
    })
    @Retention(RetentionPolicy.SOURCE)
    public @interface EmergencyServiceCategories {}

    /** Emergency Service Category for general emergency call, all categories. */
    public static final int EMERGENCY_SERVICE_CATEGORY_GENERIC = EmergencyServiceCategory.GENERIC;
    /** Emergency Service Category for Police. */
    public static final int EMERGENCY_SERVICE_CATEGORY_POLICE = EmergencyServiceCategory.POLICE;
    /** Emergency Service Category for Ambulance. */
    public static final int EMERGENCY_SERVICE_CATEGORY_AMBULANCE =
            EmergencyServiceCategory.AMBULANCE;
    /** Emergency Service Category for Fire Brigade. */
    public static final int EMERGENCY_SERVICE_CATEGORY_BRIGADE =
            EmergencyServiceCategory.FIRE_BRIGADE;
    /** Emergency Service Category for Marine Guard. */
    public static final int EMERGENCY_SERVICE_CATEGORY_MARINE_GUARD =
            EmergencyServiceCategory.MARINE_GUARD;
    /** Emergency Service Category for Mountain Rescue. */
    public static final int EMERGENCY_SERVICE_CATEGORY_MOUNTAIN_RESCUE =
            EmergencyServiceCategory.MOUNTAIN_RESCUE;
    /** Emergency Service Category for Manually Initiated eCall (MIeC) */
    public static final int EMERGENCY_SERVICE_CATEGORY_MIEC = EmergencyServiceCategory.MIEC;
    /** Emergency Service Category for Automatically Initiated eCall (AIeC) */
    public static final int EMERGENCY_SERVICE_CATEGORY_AIEC = EmergencyServiceCategory.AIEC;

    private static final Set<Integer> EMERGENCY_SERVICE_CATEGORY_SET;
    static {
        EMERGENCY_SERVICE_CATEGORY_SET = new HashSet<Integer>();
        EMERGENCY_SERVICE_CATEGORY_SET.add(EMERGENCY_SERVICE_CATEGORY_POLICE);
        EMERGENCY_SERVICE_CATEGORY_SET.add(EMERGENCY_SERVICE_CATEGORY_AMBULANCE);
        EMERGENCY_SERVICE_CATEGORY_SET.add(EMERGENCY_SERVICE_CATEGORY_BRIGADE);
        EMERGENCY_SERVICE_CATEGORY_SET.add(EMERGENCY_SERVICE_CATEGORY_MARINE_GUARD);
        EMERGENCY_SERVICE_CATEGORY_SET.add(EMERGENCY_SERVICE_CATEGORY_MOUNTAIN_RESCUE);
        EMERGENCY_SERVICE_CATEGORY_SET.add(EMERGENCY_SERVICE_CATEGORY_MIEC);
        EMERGENCY_SERVICE_CATEGORY_SET.add(EMERGENCY_SERVICE_CATEGORY_AIEC);
    }

    private final String mNumber;
    private final String mMcc;
    private final int mEmergencyServiceCategoryBitmask;
    private final String mCountryIso;

    /** @hide */
    public EmergencyNumber(String number, String mcc, String countryIso,
                           int emergencyServiceCategories) {
        this.mNumber = number;
        this.mMcc = mcc;
        this.mCountryIso = countryIso;
        this.mEmergencyServiceCategoryBitmask = emergencyServiceCategories;
    }

    /** @hide */
    public EmergencyNumber(Parcel source) {
        mNumber = source.readString();
        mMcc = source.readString();
        mCountryIso = source.readString();
        mEmergencyServiceCategoryBitmask = source.readInt();
    }

    /**
     * Get the dialing number of the emergency number.
     *
     * The character in the number string is only the dial pad
     * character('0'-'9', '*', or '#'). For example: 911.
     *
     * @return the dialing number.
     */
    public String getNumber() {
        return mNumber;
    }

    /**
     * Get the country code string (lowercase character) in ISO format of the emergency number.
     *
     * @return the country code string (lowercase character) in ISO format.
     */
    public String getCountryIso() {
        return mCountryIso;
    }

    /**
     * Get the Mobile Country Code (mcc) of the emergency number.
     *
     * @return the Mobile Country Code (mcc) string.
     */
    public String getMcc() {
        return mMcc;
    }

    /**
     * Returns the bitmask of emergency service categories {@link EmergencyServiceCategories} of
     * the emergency number.
     *
     * @return bitmask of the emergency service categories {@link EmergencyServiceCategories}
     */
    public @EmergencyServiceCategories int getEmergencyServiceCategoryBitmask() {
        return mEmergencyServiceCategoryBitmask;
    }

    /**
     * Returns the emergency service categories {@link EmergencyServiceCategories} of the emergency
     * number.
     *
     * @return a list of the emergency service categories {@link EmergencyServiceCategories}
     */
    public @EmergencyServiceCategories List<Integer> getEmergencyServiceCategories() {
        List<Integer> categories = new ArrayList<>();
        if (isGenericService()) {
            categories.add(EMERGENCY_SERVICE_CATEGORY_GENERIC);
            return categories;
        }
        for (Integer category : EMERGENCY_SERVICE_CATEGORY_SET) {
            if ((mEmergencyServiceCategoryBitmask & category) == category) {
                categories.add(category);
            }
        }
        return categories;
    }

    /**
     * Checks if the emergency number is in a general emergency service category
     * {@link #EMERGENCY_SERVICE_CATEGORY_GENERIC}.
     *
     * @return true if the emergency number is in a general emergency service category
     * {@link #EMERGENCY_SERVICE_CATEGORY_GENERIC}; false otherwise.
     */
    public boolean isGenericService() {
        return mEmergencyServiceCategoryBitmask == EMERGENCY_SERVICE_CATEGORY_GENERIC;
    }

    /**
     * Checks if the emergency number is in the specified emergency service category(s)
     * {@link EmergencyServiceCategories}.
     *
     * @return true if the emergency number is in the specified emergency service category(s)
     * {@link EmergencyServiceCategories}; false otherwise.
     *
     * @param categories - emergency service categories {@link EmergencyServiceCategories}
     */
    public boolean inServiceCategory(@EmergencyServiceCategories int categories) {
        if (categories == EMERGENCY_SERVICE_CATEGORY_GENERIC) {
            return isGenericService();
        }
        return (mEmergencyServiceCategoryBitmask & categories) == categories;
    }

    @Override
    /** @hide */
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(mNumber);
        dest.writeString(mMcc);
        dest.writeString(mCountryIso);
        dest.writeInt(mEmergencyServiceCategoryBitmask);
    }

    @Override
    /** @hide */
    public int describeContents() {
        return 0;
    }

    @Override
    public String toString() {
        return "EmergencyNumber = " + "[Number]" + mNumber + " / [Mcc]" + mMcc + " / [CountryIso]"
                + mCountryIso + " / [ServiceCategories]"
                + Integer.toBinaryString(mEmergencyServiceCategoryBitmask);
    }

    @Override
    public boolean equals(Object o) {
        if (!EmergencyNumber.class.isInstance(o)) {
            return false;
        }
        return (o == this || toString().equals(o.toString()));
    }

    public static final Parcelable.Creator<EmergencyNumber> CREATOR =
            new Parcelable.Creator<EmergencyNumber>() {
        @Override
        public EmergencyNumber createFromParcel(Parcel in) {
            return new EmergencyNumber(in);
        }

        @Override
        public EmergencyNumber[] newArray(int size) {
            return new EmergencyNumber[size];
        }
    };
}
