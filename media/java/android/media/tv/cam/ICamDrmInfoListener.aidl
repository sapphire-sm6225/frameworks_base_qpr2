package android.media.tv.cam;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface ICamDrmInfoListener {
    void onCamDrmInfoChanged(in int slotId, in Bundle camDrmInfo);
}