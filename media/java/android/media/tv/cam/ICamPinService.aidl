package android.media.tv.cam;


import android.media.tv.cam.ICamPinCapabilityListener;
import android.media.tv.cam.ICamPinStatusListener;
import android.os.Bundle;


/**
 * @hide
 */
interface ICamPinService {
    // Register ICamPinCapabilityListener to get CICAM updates.
    void addCamPinCapabilityListener(in ICamPinCapabilityListener listener);
    // Unregister ICamPinCapabilityListener and stop monitor PIN status and PIN capability.
    void removeCamPinCapabilityListener(in ICamPinCapabilityListener listener);
    // Send the PinCode that needs to be validated by CICAM.
    int requestCamPinValidation(in int slotId, in int[] pinCode, in ICamPinStatusListener listener);
    // Get the PIN capabilities of the CICAM.
    int getCamPinCapability(int slotId, out Bundle camPinCapability);

}