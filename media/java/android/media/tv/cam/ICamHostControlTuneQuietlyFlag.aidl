package android.media.tv.cam;


import android.media.tv.cam.ICamHostControlTuneQuietlyFlagListener;
import android.os.Bundle;


/**
 * @hide
 */
interface ICamHostControlTuneQuietlyFlag {
    // Register listener to notify host control tune_quietly_flag.
    void addHcTuneQuietlyFlagListener(ICamHostControlTuneQuietlyFlagListener listener);
    // Remove listener and stop monitor host control tune_quietly_flag.
    void removeHcTuneQuietlyFlagListener(ICamHostControlTuneQuietlyFlagListener listener);
    // Returns host control tune_quietly_flag value.
    Bundle getHcTuneQuietlyFlag(String clientToken);
}