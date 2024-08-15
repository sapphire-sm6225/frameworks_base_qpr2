package android.media.tv.cam;


import android.os.Bundle;


/**
 * @hide
 */
interface ICamProfileInterface {
    // Get CAM service update information for special slot.
    Bundle getCamServiceUpdateInfo(int slotNumber);
    // Request CAM TIS resend cam info update broadcast message when APK boot up.
    void requestResendProfileInfoBroadcastACON();
}