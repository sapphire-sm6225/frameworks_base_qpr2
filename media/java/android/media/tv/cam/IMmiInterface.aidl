package android.media.tv.cam;


import android.media.tv.cam.IEnterMenuErrorCallback;
import android.media.tv.cam.IMmiSession;
import android.media.tv.cam.IMmiStatusCallback;


/**
 * @hide
 */
interface IMmiInterface {
    // Open a session for MMI.
    IMmiSession openSession(int slotId, IMmiStatusCallback callback);
    // Request to display CI Module setup screen.
    void appInfoEnterMenu(int slotId, IEnterMenuErrorCallback callback);
}



