package android.media.tv.cam;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface ICamPinCapabilityListener {
    void onCamPinCapabilityChanged(in int slotId, in Bundle bundle);
}