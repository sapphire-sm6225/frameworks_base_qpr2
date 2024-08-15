package android.media.tv.video;


import android.media.tv.video.IVideoSignalInfoListener;
import android.os.Bundle;


/**
 * @hide
 */
interface IVideoSignalInfo {
    void addVideoSignalInfoListener(in String clientToken, in IVideoSignalInfoListener listener);
    void removeVideoSignalInfoListener(in IVideoSignalInfoListener listener);
    Bundle getVideoSignalInfo(in String sessionToken);
}