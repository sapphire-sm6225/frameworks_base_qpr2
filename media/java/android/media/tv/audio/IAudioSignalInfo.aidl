package android.media.tv.audio;


import android.media.tv.audio.IAudioSignalInfoListener;
import android.os.Bundle;


/**
 * @hide
 */
interface IAudioSignalInfo {
    // Get audio signal information.
    Bundle getAudioSignalInfo(in String sessionToken);
    // Notify TIS whether user selects audio track via mts button on the remote control.
    void notifyMtsSelectTrackFlag(boolean mtsFlag);
    // Get the audio track id selected via mts.
    String getMtsSelectedTrackId();
    // Register a listener to receive the updated audio signal information.
    void addAudioSignalInfoListener(in String clientToken, in IAudioSignalInfoListener listener);
    // Remove a listener for audio signal information update notifications.
    void removeAudioSignalInfoListener(in IAudioSignalInfoListener listener);
}