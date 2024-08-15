package android.media.tv.cam;


/**
 * @hide
 */
oneway interface ICamHostControlInfoListener {
    void onCamHostControlInfoChanged(in String clientToken, in int sessionStatus);
}