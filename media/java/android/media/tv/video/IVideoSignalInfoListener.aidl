package android.media.tv.video;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface IVideoSignalInfoListener {
    void onVideoSignalInfoChanged(String sessionToken, in Bundle changedSignalInfo);
}