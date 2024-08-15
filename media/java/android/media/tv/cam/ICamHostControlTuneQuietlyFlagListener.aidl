package android.media.tv.cam;


/**
 * @hide
 */
oneway interface ICamHostControlTuneQuietlyFlagListener {
    void onHcTuneQuietlyFlagChanged(String clientToken, int tuneQuietlyFlag);
}