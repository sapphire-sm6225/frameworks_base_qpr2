package android.media.tv.cam;


import android.media.tv.cam.ICamDrmInfoListener;
import android.os.Bundle;


/**
 * @hide
 */
interface IContentControlService {
    // Register the listener to notify the DRM info changed by the CICAM.
    void addCamDrmInfoListener(in ICamDrmInfoListener listener);
    // Unregister listener to stop monitor DRM Info.
    void removeCamDrmInfoListener(in ICamDrmInfoListener listener);
    // Get the DRM Info of current watching channel.
    int getCamDrmInfo(int slotId, out Bundle camDrmInfo);
}