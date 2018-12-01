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

package android.telephony.ims;

import android.Manifest;
import android.annotation.RequiresPermission;
import android.annotation.SystemApi;
import android.telephony.ims.feature.RcsFeature;

/**
 * Manager for interfacing with the framework RCS User Capability Exchange (UCE) service.
 * @hide
 */
@SystemApi
public class RcsManager {

    /**
     * Query the IMS RCS capability. This does not necessarily mean that we are registered for IMS
     * and the capability is available, but rather the subscription is capable of this service over
     * IMS.
     *
     * @param capability The RCS capability to query.
     * @return true if the RCS capability is capable for this subscription, false otherwise.
     * @see #isAvailable(int)
     */
    @RequiresPermission(Manifest.permission.READ_PRIVILEGED_PHONE_STATE)
    public boolean isCapable(@RcsFeature.RcsImsCapabilities.RcsImsCapabilityFlag int capability) {
        throw new UnsupportedOperationException("isCapable is not supported.");
    }
    /**
     * Query the availability of an IMS RCS capability. If the capability is available, IMS is
     * registered and the service is currently available over IMS.
     *
     * @param capability the RCS capability to query.
     * @return true if the RCS capability is currently available for the
     * associated subscription.
     * @see #isCapable(int)
     */
    @RequiresPermission(Manifest.permission.READ_PRIVILEGED_PHONE_STATE)
    public boolean isAvailable(@RcsFeature.RcsImsCapabilities.RcsImsCapabilityFlag int capability) {
        throw new UnsupportedOperationException("isAvailable is not supported.");
    }
    /**
     * The user’s setting for whether or not Presence and User Capability Exchange (UCE) is enabled
     * for the associated subscription.
     *
     * @return true if the user’s setting for UCE is enabled.
     * @see #setUceSettingEnabled(boolean)
     */
    @RequiresPermission(Manifest.permission.READ_PRIVILEGED_PHONE_STATE)
    public boolean isUceSettingEnabled() {
        // TODO: add SubscriptionController column for this property.
        throw new UnsupportedOperationException("isUceSettingEnabled is not supported.");
    }
    /**
     * Change the user’s setting for whether or not UCE is enabled for the associated subscription.
     * @param isEnabled the user's setting for whether or not they wish for Presence and User
     *         Capability Exchange to be enabled.
     * @see #isUceSettingEnabled()
     */
    @RequiresPermission(Manifest.permission.MODIFY_PHONE_STATE)
    public void setUceSettingEnabled(boolean isEnabled) {
        // TODO: add SubscriptionController column for this property.
        throw new UnsupportedOperationException("setUceSettingEnabled is not supported.");
    }

}
