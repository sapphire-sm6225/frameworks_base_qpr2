/**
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
 * limitations under the License.
 */

package android.bluetooth;

import android.annotation.NonNull;
import android.annotation.Nullable;
import android.annotation.SystemApi;
import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;

import java.lang.IllegalArgumentException;

/**
 * Out Of Band Data for Bluetooth device pairing.
 *
 * <p>This object represents optional data obtained from a remote device through
 * an out-of-band channel (eg. NFC, QR).
 *
 * <p> References:
 * NFCForum-AD-BluetoothSSP_1_1-Final
 * CSS V9
 *
 * <p>There are several BR/EDR Examples
 *
 * <p>Negotiated Handover:
 *   Bluetooth Carrier Configuration Record:
 *    - OOB Data Length
 *    - Device Address
 *    - Class of Device
 *    - Simple Pairing Hash C
 *    - Simple Pairing Randomizer R
 *    - Service Class UUID
 *    - Bluetooth Local Name
 *
 * <p>Static Handover:
 *   Bluetooth Carrier Configuration Record:
 *    - OOB Data Length
 *    - Device Address
 *    - Class of Device
 *    - Service Class UUID
 *    - Bluetooth Local Name
 *
 * <p>Simplified Tag Format for Single BT Carrier:
 *   Bluetooth OOB Data Record:
 *    - OOB Data Length
 *    - Device Address
 *    - Class of Device
 *    - Service Class UUID
 *    - Bluetooth Local Name
 *
 * @hide
 */
@SystemApi
public final class OobData implements Parcelable {

    private static final String TAG = "OobData";
    /** The minimum {@link OobData#mOobDataLength} may be. (AD 3.1.1) (CSS 1.6.2) @hide */
    public static final int OOB_LENGTH_OCTETS = 2;
    /** The length for the {@link OobData#mDeviceAddress}. (AD 3.1.2) (CSS 1.6.2) @hide */
    public static final int DEVICE_ADDRESS_OCTETS = 6;
    /** The Class of Device is 3 octets. (AD 3.1.3) (CSS 1.6.2) @hide */
    public static final int CLASS_OF_DEVICE_OCTETS = 3;
    /** The Confirmation data must be 16 octets. (AD 3.2.2) (CSS 1.6.2) @hide */
    public static final int CONFIRMATION_OCTETS = 16;
    /** The Randomizer data must be 16 octets. (AD 3.2.3) (CSS 1.6.2) @hide */
    public static final int RANDOMIZER_OCTETS = 16;
    /** The LE Device Address plus Address Type length. (3.3.1) @hide */
    public static final int LE_DEVICE_ADDRESS_OCTETS = 7;
    /** The LE Device Role length is 1 octet. (AD 3.3.2) (CSS 1.17) @hide */
    public static final int LE_DEVICE_ROLE_OCTETS = 1;
    /** The {@link OobData#mLeTemporaryKey} length. (3.4.1) @hide */
    public static final int LE_TK_OCTETS = 16;
    /** The {@link OobData#mLeAppearance} length. (3.4.1) @hide */
    public static final int LE_APPEARANCE_OCTETS = 2;
    /** The {@link OobData#mLeFlags} length. (3.4.1) @hide */
    public static final int LE_FLAGS_OCTETS = 1; // 1 octet to hold the 0-4 value.

    /**
     * Builds an {@link OobData} object and validates that the required combination
     * of values are present to create the desired OobData type.
     *
     * @hide
     */
    @SystemApi
    public static class Builder {

        /**
         * Main creation method for creating a Classic version of {@link OobData}.
         *
         * <p>This object will allow the caller to call {@link ClassicBuilder#build()}
         * to build the data object or add any option information to the builder.
         *
         * @param confirmation byte array consisting of {@link OobData#CONFIRMATION_OCTETS} octets
         * of data. Data is derived from controller/host stack and is required for pairing OOB.
         * @param randomizer byte array consisting of {@link OobData#RANDOMIZER_OCTETS} octets
         * of data. Data is derived from controller/host stack and is required for pairing OOB.
         * Also, randomizer may be all 0s or null in which case it becomes all 0s.
         * @param oobDataLength byte array representing the length of data from 8-65535 across 2
         * octets (0xXXXX).
         * @param deviceAddress byte array representing the Bluetooth Address of the device
         * that owns the OOB data. (i.e. the originator) [6 octets]
         *
         * @return a Classic Builder instance with all the given data set.
         *
         * @throws IllegalArgumentException if any of the values fail to be set.
         *
         * @hide
         */
        @SystemApi
        @Nullable
        public static ClassicBuilder createClassicBuilder(@NonNull byte[] confirmation,
                @Nullable byte[] randomizer, @NonNull byte[] oobDataLength,
                @NonNull byte[] deviceAddress) {
            return new ClassicBuilder()
                    .setConfirmation(confirmation)
                    .setRandomizer((randomizer == null) ? new byte[RANDOMIZER_OCTETS] : randomizer)
                    .setOobDataLength(oobDataLength)
                    .setDeviceAddress(deviceAddress);
        }

        /**
         * Main creation method for creating a LE version of {@link OobData}.
         *
         * <p>This object will allow the caller to call {@link LeBuilder#build()}
         * to build the data object or add any option information to the builder.
         *
         * @param confirmation byte array consisting of {@link OobData#CONFIRMATION_OCTETS} octets
         * of data. Data is derived from controller/host stack and is required for pairing OOB.
         * @param randomizer byte array consisting of {@link OobData#RANDOMIZER_OCTETS} octets
         * of data. Data is derived from controller/host stack and is required for pairing OOB.
         * Also, randomizer may be all 0s or null in which case it becomes all 0s.
         * @param leDeviceAddress the LE device address plus the address type (7 octets); not null.
         * @param leDeviceRole whether the device supports Peripheral, Central,
         *        Both including preference; not null. (1 octet)
         *
         * @return a LeBuilder instance with all the given data set.
         *
         * @throws IllegalArgumentException if any of the values fail to be set.
         *
         * @hide
         */
        public static LeBuilder createLeBuilder(@NonNull byte[] confirmation,
                @Nullable byte[] randomizer, @Nullable byte[] leDeviceAddress,
                @Nullable byte[] leDeviceRole) {
            return new LeBuilder()
                    .setConfirmation(confirmation)
                    .setRandomizer((randomizer == null) ? new byte[RANDOMIZER_OCTETS] : randomizer)
                    .setLeDeviceAddress(leDeviceAddress)
                    .setLeDeviceRole(leDeviceRole);
        }

        // Used by both Classic and LE
        /**
         * Confirmation HASH C.
         *
         * <p>It is recommended that the Hash C is generated anew for each
         * pairing.
         *
         * <p>It should be noted that on passive NFC this isn't possible as the data is static
         * and immutable.
         *
         * @hide
         */
        private byte[] mConfirmation = null;

        /**
         * Randomizer HASH R.
         *
         * <p>Optional, but adds more validity to the pairing.
         *
         * <p>If not present a value of 0 is assumed.
         *
         * @hide
         */
        private byte[] mRandomizer = new byte[RANDOMIZER_OCTETS] {
            0x0, 0x0, 0x0, 0x0, 0x0, 0x0, 0x0, 0x0,
            0x0, 0x0, 0x0, 0x0, 0x0, 0x0, 0x0, 0x0,
        };

        /**
         * @hide
         */
        @SystemApi
        public Builder() {}

        /**
         * Sets the confirmation code given out of band.
         *
         * @param confirmation byte array consisting of {@link OobData#CONFIRMATION_OCTETS} octets
         * of data. Data is derived from controller/host stack and is required for pairing OOB.
         *
         * @return {@link OobData#Builder}
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public Builder setConfirmation(@NonNull byte[] confirmation) {
            if (confirmation.length != OobData.CONFIRMATION_OCTETS) {
                throw new IllegalArgumentException("confirmation must be " +
                        OobData.CONFIRMATION_OCTETS + " octets in length.");
            }
            this.mConfirmation = confirmation;
            return this;
        }

        /**
         * Sets the randomizer value given out of band.
         *
         * @param randomizer byte array
         *
         * @return {@link OobData#Builder}
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public Builder setRandomizer(@NonNull byte[] randomizer) {
            if (randomizer.length != OobData.RANDOMIZER_OCTETS) {
                throw new IllegalArgumentException("randomizer must be " +
                        OobData.RANDOMIZER_OCTETS + " octets in length.");
            }
            this.mRandomizer = randomizer;
            return this;
        }

        /**
         * Instantiates a new Classic version of OobData.
         *
         * @param oobDataLength byte array length of all data plus length octets; required.
         * @param deviceAddress byte array representing the classic bluetooth address; required.
         *        (i.e. no address type bits)
         * @param deviceName byte array representing the UI displayable name; may be null.
         * @param classOfDevice byte array representing the UI displayable name; may be null.
         *
         * @return {@link OobData} ensuring it has all of the required fields
         *         for Classic Security or null.
         *
         * @hide
         */
        @SystemApi
        @Nullable
        protected OobData buildForClassic(@NonNull byte[] oobDataLength,
                @NonNull byte[] deviceAddress, @Nullable byte[] deviceName,
                @Nullable byte[] classOfDevice) {
            /*
             * The Supplimental Spec states that the C and R can be optional values.
             * I have yet to find a case where you can successfully pair without these values.
             * Thus, we will require them here.
             */
            if (this.mConfirmation == null) {
                Log.e(TAG, "Failed to build for classic due to missing confirmation.");
                return null;
            }
            final OobData oob =
                    new OobData(oobDataLength, deviceAddress, this.mConfirmation, this.mRandomizer);

            // If we have values, set them, otherwise use default
            oob.mDeviceName = (deviceName != null) ? deviceName : oob.mDeviceName;
            oob.mClassOfDevice = (classOfDevice != null) ? classOfDevice : oob.mClassOfDevice;
            return oob;
        }

        /**
         * Instantiates a new LE version of OObData.
         *
         * @param leDeviceAddress the LE device address plus the address type (7 octets); not null.
         * @param leDeviceRole whether the device supports Peripheral, Central,
         *        Both including preference; not null. (1 octet)
         * @param leTemporaryKey optional temporary key from Security Manager; nullable. (16 octets)
         * @param leAppearance the appearance type for displaying icons and text in the UI
         *        See Appearance Values specification for entire list.
         * @param leFlags contain information on which discoverable mode to be used.
         * @param leLocalName user friendly name for the device to display in UI.
         *
         * @return {@link OobData} ensuring it has all of the required fields for LE Security.
         *
         * @hide
         */
        @SystemApi
        @Nullable
        protected OobData buildForLe(@NonNull byte[] leDeviceAddress, @NonNull byte[] leDeviceRole,
                @Nullable byte[] leTemporaryKey, @Nullable leAppearance, @Nullable leFlags,
                @Nullable leLocalName) {
            /*
             * The Supplimental Spec states that the C and R can be optional values.
             * I have yet to find a case where you can successfully pair without these values.
             * Thus, we will require them here.
             */
            if (this.mConfirmation == null) {
                Log.e(TAG, "Failed to build for classic due to missing confirmation.");
                return null;
            }
            final OobData oob =
                    new OobData(leDeviceAddress, leDeviceRole, this.mConfirmation, this.mRandomizer);

            // If we have values, set them, otherwise use default
            oob.mLeTemporaryKey =
                    (leTemporaryKey != null) ? leTemporaryKey : oob.mLeTemporaryKey;
            oob.mLeAppearance = (leAppearance != null) ? leAppearance : oob.mLeAppearance;
            oob.mLeFlags = (leFlags != null) ? leFlags : oob.mLeFlags;
            oob.mDeviceName = (leLocalName != null) ? leLocalName : oob.mDeviceName;
            return oob;
        }
    }

    /**
     * Builds an {@link OobData} object and validates that the required combination
     * of values are present to create the desired OobData type.
     *
     * @hide
     */
    @SystemApi
    public static final class LeBuilder extends Builder {
        // LE Only
        /* Required */

        /**
         * Identify the LE Device.
         *
         * <p>Consists of 7 octets. The least significant octets contain the 48 bit address that is
         * used for Bluetooth pairing over the LE transport and will identify thepeer device to
         * establish a connection with.
         *
         * <p> Address is encoded in Little Endian order.
         *
         * <p>e.g. 00:01:02:03:04:05 would be x05x04x03x02x01x00
         *
         * @hide
         */
        private byte[] mLeDeviceAddress = null;

        /**
         * During an LE connection establishment, one must be in the Peripheral mode and the other
         * in the Central role.
         *
         * @hide
         */
        private byte mLeDeviceRole = null;

        /* Optional */
        /**
         * Temporary key value from the Security Manager.
         *
         * <p> Must be {@link LE_DEVICE_ADDRESS_OCTETS
         *
         * @hide
         */
        private byte[] mLeTemporaryKey = null;

        /**
         * Defines the representation of the external appearance of the device.
         *
         * <p>For example, a mouse, remote control, or keyboard.
         *
         * <p>Used for visual on discovering device to represent icon/string/etc...
         *
         * @hide
         */
        private byte[] mLeAppearance = null;

        /**
         * Contains which discoverable mode to use, BR/EDR support and capability.
         *
         * <p>
         *
         * @hide
         */
        private byte[] mLeFlags = null;

        /**
         * Sets the LE Bluetooth Device Address value to be used during LE pairing.
         *
         * @param leDeviceAddress byte array that shall be 7 bytes. Please see Bluetooth CSSv9,
         * Part A 1.16 for a detailed description.
         *
         * @return {@link OobData#Builder}
         *
         * @throws IllegalArgumentException if leDeviceAddress is not
         *                                  {@link LE_DEVICE_ADDRESS_OCTETS} octets
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public LeBuilder setLeDeviceAddress(@NonNull byte[] leDeviceAddress) {
            if (leDeviceAddress.length != LE_DEVICE_ADDRESS_OCTETS) {
                throw new IllegalArgumentException("leDeviceAddress must be "
                        + LE_DEVICE_ADDRESS_OCTETS + " octets in length.");
            }
            this.mLeDeviceAddress = leDeviceAddress;
            return this;
        }

        /**
         * Sets the LE Device Role for use during LE pairing.
         *
         * <p>Roles:
         * 0x00 Only Peripheral supported
         * 0x01 Only Central supported
         * 0x02 Central & Peripheral supported; Peripheral Preferred
         * 0x03 Only peripheral supported; Central Preferred
         * 0x04 - 0x0FF Reserved
         *
         * @param leDeviceRole byte array indicating device's role (Central or Peripheral)
         *
         * @return {@link OobData#Builder}
         *
         * @throws IllegalArgumentException if leDeviceRole is not
         *                                  {@link LE_DEVICE_ROLE_OCTETS} octets
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public LeBuilder setLeDeviceRole(@NonNull byte[] leDeviceRole) {
            if (leDeviceRole.length != LE_DEVICE_ROLE_OCTETS) {
                throw new IllegalArgumentException("leDeviceRole must be "
                        + LE_DEVICE_ROLE_OCTETS + " octets in length.");
            }
            return this;
        }

        /**
         * Sets the Temporary Key value to be used by the LE Security Manager during
         * LE pairing.
         *
         * @param leTemporaryKey byte array that shall be 16 bytes. Please see Bluetooth CSSv6,
         * Part A 1.8 for a detailed description.
         *
         * @return {@link OobData#Builder}
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public LeBuilder setLeTemporaryKey(@NonNull byte[] leTemporaryKey) {
            if (leTemporaryKey.length != LE_TK_OCTETS) {
            }
            this.mLeTemporaryKey = leTemporaryKey;
            return this;
        }

        /**
         * Sets the LE Flags necessary for the pairing scenario.
         *
         * <p>Flags:
         * 0x00 LE Limited Discoverable Mode.
         * 0x01 LE General Discoverable Mode.
         * 0x02 BR/EDR Not Supported. Bit 37 of LMP Feature Mask Definitions.
         * 0x03 Simulatneous LE and BR/EDR to Same Device Capable (Controller).
         *      Bit 49 of LMP Feature Mask Definitions.
         * 0x04 Simulatneous LE and BR/EDR to Same Device Capable (Host).
         *      Bit 55 of LMP Feature Mask Definitions.
         * 0x05- 0x07 Reserved
         *
         * @param leFlags byte array of 1 octet

         */


        /**
         * Validates and builds the {@link OobData} object for LE Security.
         *
         * @return {@link OobData} with given builder values
         *
         * @hide
         */
        @SystemApi
        @Nullable
        public OobData build() {
            // Check required fields
            if (this.mLeDeviceAddress == null) {
                Log.e(TAG,
                        "No mLeDeviceAddress was set using setLeDeviceAddress(leDeviceAddress)");
                return null;
            }
            if (this.mLeDeviceRole == null) {
                Log.e(TAG, "No mLeDeviceRole was set using setLeDeviceRole(leDeviceRole)");
                return null;
            }
            return super.buildForLe(this.mLeDeviceAddress, this.mLeDeviceRole,
                    this.mLeTemporaryKey, this.mLeAppearance, this.mLeFlags, this.mLeLocalName);
        }
    }

    /**
     * Builds an {@link OobData} object and validates that the required combination
     * of values are present to create the desired OobData type.
     *
     * @hide
     */
    @SystemApi
    public static final class ClassicBuilder extends Builder {
        // Classic Only
        /* Required */

        /**
         * This length value provides the absolute length of total OOB data block used for
         * Bluetooth BR/EDR
         *
         * <p>OOB communication, which includes the length field itself and the Bluetooth
         * Device Address.
         *
         * <p>The minimum length that may be represented in this field is 8.
         *
         * @hide
         */
        private byte[] mOobDataLength = null;

        /**
         * The Bluetooth Device Address is the address to which the OOB data belongs.
         *
         * <p>The length MUST be {@link OobData#DEVICE_ADDRESS_OCTETS} octets.
         *
         * <p> Address is encoded in Little Endian order.
         *
         * <p>e.g. 00:01:02:03:04:05 would be x05x04x03x02x01x00
         *
         * @hide
         */
        private byte[] mDeviceAddress = null;

        /* Optional */

        /**
         * The Bluetooth Device user-friendly name presented over Bluetooth Technology.
         *
         * <p>This is the name that may be displayed to the device user as part of the UI.
         *
         * @hide
         */
        private byte[] mDeviceName = null;

        /**
         * Class of Device information is to be used to provide a graphical representation
         * to the user as part of UI involving operations.
         *
         * <p>This is not to be used to determine a particlar service can be used.
         *
         * <p>The length MUST be {@link OobData#CLASS_OF_DEVICE_OCTETS} octets.
         *
         * @hide
         */
        private byte[] mClassOfDevice = null;

        /**
         * Sets the OOB data length.
         *
         * <p>Required attribute.
         *
         * <p>This field contains the lenght of the entire OOB data block including the length
         * field itself.
         *
         * @param oobDataLength byte array representing the length of data from 8-65535 across 2
         * octets (0xXXXX).
         *
         * @return {@link OobData#ClassicBuilder}
         *
         * @throws IllegalArgumentException
         *         if length is not equal to {@link OobData#OOB_LENGTH_OCTETS} octets.
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public ClassicBuilder setOobDataLength(@NonNull byte[] oobDataLength) {
            if (oobDataLength.length != OobData.OOB_LENGTH_OCTETS){
                throw new IllegalArgumentException("oobDataLength must be "
                        + OobData.OOB_LENGTH_OCTETS + " octets in length.");
            }
            this.mOobDataLength = oobDataLength;
            return this;
        }

        /**
         * Sets the Bluetooth Device Address value to be used during pairing.
         *
         * <p>Required attribute.
         *
         * @param deviceAddress byte array representing the Bluetooth Address of the device
         * that owns the OOB data. (i.e. the originator)
         *
         * @return {@link OobData#ClassicBuilder}
         *
         * @throws IllegalArgumentException
         *         if length is not equal to {@link OobData#DEVICE_ADDRESS_OCTETS} octets.
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public ClassicBuilder setDeviceAddress(@NonNull byte[] deviceAddress) {
            if (deviceAddress.length != OobData.DEVICE_ADDRESS_OCTETS) {
                throw new IllegalArgumentException("deviceAddress must be "
                        + OobData.DEVICE_ADDRESS_OCTETS + " octets in length.");
            }
            this.mDeviceAddress = deviceAddress;
            return this;
        }

        /**
         * Sets the Bluetooth Device name to be used for UI purposes.
         *
         * <p>Optional attribute.
         *
         * @param deviceName byte array representing the name, may be 0 in length, not null.
         *
         * @return {@link OobData#ClassicBuilder}
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public ClassicBuilder setDeviceName(@NonNull byte[] deviceName) {
            this.mDeviceName = deviceName;
            return this;
        }

        /**
         * Sets the Bluetooth Class of Device; used for UI purposes only.
         *
         * <p>Not an indicator of available services!
         *
         * <p>Optional attribute.
         *
         * @param address byte array of {@link OobData#CLASS_OF_DEVICE_OCTETS} octets.
         *
         * @return {@link OobData#ClassicBuilder}
         *
         * @throws IllegalArgumentException
         *         if length is not equal to {@link OobData#OOB_LENGTH_OCTETS} octets.
         *
         * @hide
         */
        @SystemApi
        @NonNull
        public ClassicBuilder setClassOfDevice(@NonNull byte[] classOfDevice) {
            if (classOfDevice.length != OobData.CLASS_OF_DEVICE_OCTETS) {
                throw new IllegalArgumentException("classOfDevice must be "
                        + OobData.CLASS_OF_DEVICE_OCTETS + " octets in length."
            }
            this.mClassOfDevice = classOfDevice;
            return this;
        }

        /**
         * Validates and builds the {@link OobData} object for Classic Security.
         *
         * @return {@link OobData} with previously given builder values.
         *
         * @hide
         */
        @SystemApi
        @Nullable
        public OobData build() {
            // Check required fields
            if (this.mOobDataLength == null) {
                Log.e(TAG, "No mOobDataLength was set using setOobDataLength(oobDataLength)");
                return null;
            }
            if (this.mDeviceAddress == null) {
                Log.e(TAG, "No mDeviceAddress was set using setDeviceAddress(deviceAddress)");
                return null;
            }
            return super.buildForClassic(this.mOobDataLength, this.mDeviceAddress,
                    this.mDeviceName, this.mClassOfDevice);
        }
    }

    // Members (Defaults for Optionals must be set or Parceling fails on NPE)
    // Both
    private final byte[] mConfirmation;
    private final byte[] mRandomizer;
    // Default the name to "Bluetooth Device"
    private byte[] mDeviceName = new byte[] {
        // Bluetooth
        0x42, 0x6c, 0x75, 0x65, 0x74, 0x6f, 0x6f, 0x74, 0x68
        // <space>Device
        0x20, 0x44, 0x65, 0x76, 0x69, 0x63, 0x65 };

    // Classic
    private byte[] mOobDataLength = null;
    private byte[] mDeviceAddress = null;
    private byte[] mClassOfDevice = new byte[CLASS_OF_DEVICE_OCTETS];

    // LE
    private byte[] mLeDeviceAddress = null;
    private byte[] mLeDeviceRole = null;
    private byte[] mLeTemporaryKey = new byte[LE_TK_OCTETS];
    private byte[] mLeAppearance = new byte[LE_APPEARANCE_OCTETS];
    private byte[] mLeFlags = new byte[LE_FLAGS_OCTETS];

    /**
     * @return byte array representing the confirmation value
     * which is used to confirm the identity to the controller.
     *
     * @hide
     */
    @SystemApi
    @NonNull
    public byte[] getConfirmation() {
        return mConfirmation;
    }

    /**
     * @return byte array representing the randomizer value
     * which is used to verify the identity of the controller.
     *
     * @hide
     */
    @SystemApi
    @NonNull
    public byte[] getRandom() {
        return mRandomizer;
    }

    /**
     * @return Device Name used for displaying name in UI.
     *
     * <p>Also, this will be populated with the LE Local Name if the data is for LE.
     *
     * @hide
     */
    @SystemApi
    @Nullable
    public byte[] getDeviceName() {
        return mDeviceName;
    }

    /**
     *
     * @hide
     */
    @SystemApi
    @NonNull
    public byte[] getOobDataLength() {
        return mOobDataLength;
    }

    /**
     * @return byte array representing the MAC address of a bluetooth device
     *
     * @hide
     */
    @SystemApi
    @NonNull
    public byte[] getDeviceAddress() {
        return mDeviceAddress;
    }

    /**
     * @return byte array representing the class of device for UI display.
     *
     * <p>Does not indicate services available; for display only.
     *
     * @hide
     */
    @SystemApi
    @NonNull
    public byte[] getClassOfDevice() {
        return mClassOfDevice;
    }

    /**
     * @return the LE device address derived from the LE pairing process.
     *
     * @hide
     */
    @SystemApi
    @Nullable
    public byte[] getLeDeviceAddress() {
        return mLeDeviceAddress;
    }

    /**
     * @return Temporary Key used for LE pairing.
     *
     * @hide
     */
    @SystemApi
    @Nullable
    public byte[] getLeTemporaryKey() {
        return mLeTemporaryKey;
    }

    /**
     * @return Appearance used for LE pairing. For use in UI situations
     * when determining what sort of icons or text to display regarding
     * the device.
     *
     * @hide
     */
    @SystemApi
    @Nullable
    public byte[] getLeAppearance() {
        return mLeTemporaryKey;
    }

    /**
     * @return Flags used to determing discoverable mode to use, BR/EDR Support, and Capability.
     *
     * @hide
     */
    @SystemApi
    @Nullable
    public byte[] getLeFlags() {
        return mLeTemporaryKey;
    }

    /**
     * Classic Security Constructor
     *
     * @hide
     */
    private OobData(@NonNull byte[] oobDataLength, @NonNull byte[] deviceAddress,
            @NonNull byte[] confirmation, @NonNull byte[] randomizer) {
        mOobDataLength = oobDataLength;
        mDeviceAddress = deviceAddress;
        mConfirmation = confirmation;
        mRandomizer = randomizer;
    }

    /**
     * LE Security Constructor
     *
     * @hide
     */
    private OobData(@NonNull byte[] leDeviceAddress, @NonNull byte[] leDeviceRole,
            @NonNull byte[] confirmation, @NonNull byte[] randomizer) {
        mLeDeviceAddress = leDeviceAddress;
        mLeDeviceRole = leDeviceRole;
        mConfirmation = confirmation;
        mRandomizer = randomizer;
    }

    private OobData(Parcel in) {
        // Both
        mConfirmation = in.createByteArray();
        mRandomizer = in.createByteArray();
        mDeviceName = in.readString();

        // Classic
        mOobDataLength = in.createByteArray();
        mDeviceAddress = in.createByteArray();
        mClassOfDevice = in.createByteArray();

        // LE
        mLeDeviceAddress = in.createByteArray();
        mLeDeviceRole = in.createByteArray();
        mLeTemporaryKey = in.createByteArray();
        mLeAppearance = in.createByteArray();
        mLeFlags = in.createByteArray();
    }

    /**
     * @hide
     */
    @Override
    public int describeContents() {
        return 0;
    }

    /**
     * @hide
     */
    @Override
    public void writeToParcel(@NonNull Parcel out, int flags) {
        // Both
        out.writeByteArray(mConfirmation);
        out.writeByteArray(mRandomizer);
        out.writeString(mDeviceName);

        // Classic
        out.writeByteArray(mOobDataLength);
        out.writeByteArray(mDeviceAddress);
        out.writeByteArray(mClassOfDevice);

        // LE
        out.writeByteArray(mLeDeviceAddress);
        out.writeByteArray(mLeDeviceRole);
        out.writeByteArray(mLeTemporaryKey);
        out.writeByteArray(mLeAppearance);
        out.writeByteArray(mLeFlags);
    }

    public static final @android.annotation.NonNull Parcelable.Creator<OobData> CREATOR =
            new Parcelable.Creator<OobData>() {
        public OobData createFromParcel(Parcel in) {
            return new OobData(in);
        }

        public OobData[] newArray(int size) {
            return new OobData[size];
        }
    };

    /**
     * @return a {@link String} representation of the OobData object.
     *
     * @hide
     */
    @Override
    @NonNull
    public String toString() {
        return "OobData: \n\t"
            // Both
            + "Confirmation: " + toHexString(mConfirmation) + "\n\t"
            + "Randomizer: " + toHexString(mRandomizer) + "\n\t"
            + "Device Name: " + toHexString(mDeviceName) + "\n\t"
            // Classic
            + "OobData Length: " +  toHexString(mOobDataLength) + "\n\t"
            + "Device Address: " +  toHexString(mDeviceAddress) + "\n\t"
            + "Class of Device: " +  toHexString(mClassOfDevice) + "\n\t"
            // LE
            + "LE Device Address: " + toHexString(mLeDeviceAddress) + "\n\t"
            + "LE Device Role: " + toHexString(mLeDeviceRole) + "\n\t"
            + "LE Temporary Key: " + toHexString(mLeTemporaryKey) + "\n\t"
            + "LE Appearance: " + toHexString(mLeAppearance) + "\n\t"
            + "LE Flags: " + toHexString(mLeFlags) + "\n\t"
    }

    @NonNull
    private String toHexString(@NonNull byte[] array) {
        StringBuilder builder = new StringBuilder(array.length * 2);
        for (byte b: array) {
            builder.append(String.format("%02x", b));
        }
        return builder.toString();
    }
}
