package android.media.tv.cam;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface ICamPinStatusListener {
    void onCamPinValidationReply(in int slotId, in Bundle bundle);
}