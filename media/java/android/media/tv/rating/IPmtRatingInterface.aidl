package android.media.tv.rating;


import android.media.tv.rating.IPmtRatingListener;


/**
 * @hide
 */
interface IPmtRatingInterface {
    // Get Pmt rating information.
    String getPmtRating(String sessionToken);
    // Register a listener for pmt rating updates.
    void addPmtRatingListener(String clientToken, IPmtRatingListener listener);
    // Remove the previously added IPmtRatingListener.
    void removePmtRatingListener(IPmtRatingListener listener);
}