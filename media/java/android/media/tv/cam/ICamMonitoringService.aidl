package android.media.tv.cam;


import android.media.tv.cam.ICamInfoListener;
import android.os.Bundle;


/**
 * @hide
 */
interface ICamMonitoringService {
    // Register a listener for slot/CAM info updates.
    void addCamInfoListener(in ICamInfoListener listener);
    // Unregister a listener for slot/CAM info updates.
    void removeCamInfoListener(in ICamInfoListener listener);
    // Get CAM information for the specified slot.
    Bundle getCamInfo(int slotId);
    // Get slot information.
    Bundle getSlotInfo(int slotId);
    // Returns list of slot Ids.
    int[] getSlotIds();
    // Check if the country supports CAM.
    boolean isCamSupported();
}