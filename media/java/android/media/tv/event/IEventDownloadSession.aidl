package android.media.tv.event;


import android.net.Uri;
import android.os.Bundle;


/**
 * @hide
 */
interface IEventDownloadSession {
    //determine whether to execute barker channel or silent tune flow.
    int isBarkerOrSequentialDownloadExecute(in Bundle eventDownloadParams);
    // Determine whether to start barker channel or silent tune flow.
    int isBarkerOrSequentialDownloadStart(in Bundle eventDownloadParams);
    // Start event download.
    void startTuningMultiplex(in Uri channelUri);
    // Set active window channels.
    void setActiveWindowChannelInfo(in Uri[] activeWinChannelInfos);
    // Cancel barker channel or silent tune flow.
    void cancel();
    // Release barker channel or silent tune flow.
    void release();
}