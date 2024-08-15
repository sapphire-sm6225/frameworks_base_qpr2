package android.media.tv.rating;


import android.media.tv.rating.IProgramRatingInfoListener;
import android.os.Bundle;


/**
 * @hide
 */
interface IProgramRatingInfo {
    // Register a listener to receive notifications when ProgramRatingInfo is updated.
    void addProgramRatingInfoListener(in String clientToken, in IProgramRatingInfoListener listener);
    // Remove a listener for ProgramRatingInfo update notifications.
    void removeProgramRatingInfoListener(in IProgramRatingInfoListener listener);
    // Get ProgramRatingInfo that may only be obtained when viewing.
    Bundle getProgramRatingInfo(in String sessionToken);
}