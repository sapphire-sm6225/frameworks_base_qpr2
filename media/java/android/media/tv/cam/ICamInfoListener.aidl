package android.media.tv.cam;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface ICamInfoListener {
    void onCamInfoChanged(int slotId, in Bundle updatedCamInfo);
    void onSlotInfoChanged(int slotId, in Bundle updatedSlotInfo);
    void onNewTypeCamInsert(int slotId, in Bundle newCamType);
}