package android.media.tv.event;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface IEventDownloadListener {
    void onCompleted(in Bundle status);
}