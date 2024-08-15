package android.media.tv.event;


import android.os.Bundle;
import android.os.IBinder;
import android.media.tv.event.IEventDownloadListener;


/**
 * @hide
 */
interface IEventDownload {
    IBinder createSession(in Bundle eventDownloadParams, in IEventDownloadListener listener);
}