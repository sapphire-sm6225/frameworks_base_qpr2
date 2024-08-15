package android.media.tv.cam;


import android.media.tv.cam.ICamAppInfoListener;
import android.os.Bundle;


/**
 * @hide
 */
interface ICamAppInfoService {
    // Register ICamAppInfoListener to get CICAM Application Information updates.
    void addCamAppInfoListener(ICamAppInfoListener listener);
    // Unregister ICamAppInfoListener and stop get Application Information notify.
    void removeCamAppInfoListener(ICamAppInfoListener listener);
    // Get the Application Information of the CICAM.
    int getCamAppInfo(in int slotId, out Bundle appInfo);
}