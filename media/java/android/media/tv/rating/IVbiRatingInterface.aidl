package android.media.tv.rating;


import android.media.tv.rating.IVbiRatingListener;


/**
 * @hide
 */
interface IVbiRatingInterface {
    // Get Vbi rating.
    String getVbiRating(String sessionToken);
    // Register a listener for Vbi rating updates.
    void addVbiRatingListener(String clientToken, IVbiRatingListener listener);
    // Remove the previously added VbiRatingListener.
    void removeVbiRatingListener(IVbiRatingListener listener);
}