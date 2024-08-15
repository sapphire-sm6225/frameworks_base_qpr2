package android.media.tv.event;


import android.media.tv.event.IEventMonitorListener;
import android.net.Uri;
import android.os.Bundle;


/**
 * @hide
 */
interface IEventMonitor {
    // Get present event information.
    Bundle getPresentEventInfo(long channelDbId);
    // Add present event information listener.
    void addPresentEventInfoListener(IEventMonitorListener listener);
    // Remove present event information listener.
    void removePresentEventInfoListener(IEventMonitorListener listener);
    // Get following event information.
    Bundle getFollowingEventInfo(long channelDbId);
    // Add following event information listener.
    void addFollowingEventInfoListener(IEventMonitorListener listener);
    // Remove following event information listener.
    void removeFollowingEventInfoListener(IEventMonitorListener listener);
    // Get SDT guidance information.
    Bundle getSdtGuidanceInfo(long channelDbId);
    // Set Event Background channel list info.
    void setBgmTuneChannelInfo(in Uri[] tuneChannelInfos);
}