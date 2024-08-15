package android.media.tv.rating;

import android.os.Bundle;


/**
 * @hide
 */
interface IRRTRatingInterface {
    // Get RRT Rating Info List.
    Bundle[] getTable();
    // Get RRT Rating information.
    Bundle getRRTRatingInfo();
    // Set RRT Rating information when user select.
    boolean setRRTRatingInfo(in Bundle param);
    // Reset RRT5,will clear rrt5 information.
    boolean setResetRrt5();
}