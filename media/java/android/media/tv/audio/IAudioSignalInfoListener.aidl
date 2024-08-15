package android.media.tv.audio;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface IAudioSignalInfoListener {
    void onAudioSignalInfoChanged(in String sessionToken, in Bundle changedSignalInfo);
}