package android.media.tv.hdmisignal;


import android.media.tv.hdmisignal.IHdmiSignalInfoListener;
import android.os.Bundle;


/**
 * @hide
 */
interface IHdmiSignalInterface {
    // Register a listener for Hdmi Signal Info updates.
    void addHdmiSignalInfoListener(String inputId, IHdmiSignalInfoListener listener);
    // Remove a listener for Hdmi Signal Info update notifications.
    void removeHdmiSignalInfoListener(String inputId, IHdmiSignalInfoListener listener);
    // Obtain HdmiSignalInfo based on the inputId and sessionToken.
    Bundle getHdmiSignalInfo( String sessionToken);
    // Enable/disable low-latency decoding mode.
    void setLowLatency(String sessionToken, int mode);
    // Enable/disable force-VRR mode.
    void setForceVrr(String sessionToken, int mode);
}