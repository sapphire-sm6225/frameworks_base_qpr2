package android.media.tv.hdmisignal;


/**
 * @hide
 */
oneway interface IHdmiSignalInfoListener {
    void onSignalInfoChanged(String sessionToken);
    void onLowLatencyModeChanged(int enable);
}