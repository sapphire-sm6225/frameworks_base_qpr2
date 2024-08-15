package android.media.tv.cam;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface ICamAppInfoListener {
    void onCamAppInfoChanged(int slotId, in Bundle appInfo);
}