package android.media.tv.cam;


import android.media.tv.cam.ICamHostControlAskReleaseReplyCallback;
import android.media.tv.cam.ICamHostControlInfoListener;


/**
 * @hide
 */
interface ICamHostControlService {
    // Register the listener to monitor host control session updates.
    void addCamHostcontrolInfoListener(ICamHostControlInfoListener listener);
    // Unregister ICamHostControlInfoListener and stop monitoring.
    void removeCamHostcontrolInfoListener(ICamHostControlInfoListener listener);
    // Request CICAM to release the resource.
    int sendCamHostControlAskRelease(String clientToken, ICamHostControlAskReleaseReplyCallback callback);
    // Enable/disable the host control mode.
    void setHostControlMode(String clientToken, boolean enable);
}