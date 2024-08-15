package android.media.tv.event;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface IEventMonitorListener {
    void onInfoChanged(long channelDbId, in Bundle eventinfo);
}