package android.media.tv.rating;


/**
 * @hide
 */
oneway interface IVbiRatingListener {
    void onVbiRatingChanged(String sessionToken, String newTvContentRating);
}