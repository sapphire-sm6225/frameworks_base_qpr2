package android.media.tv.cam;


import android.os.Bundle;


/**
 * @hide
 */
oneway interface IMmiStatusCallback {
    void onMmiEnq(in Bundle request);
    void onMmiListMenu(in Bundle request);
    void onMmiClose();
}