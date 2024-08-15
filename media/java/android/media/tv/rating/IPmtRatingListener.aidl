package android.media.tv.rating;


/**
 * @hide
 */
oneway interface IPmtRatingListener {
    void onPmtRatingChanged(String sessionToken, String newTvContentRating);
}