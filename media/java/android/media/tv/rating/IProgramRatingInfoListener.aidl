package android.media.tv.rating;


import android.os.Bundle;


/**
 * @hide
 */
interface IProgramRatingInfoListener {
    void onProgramInfoChanged(in String sessionToken,in Bundle changedProgramInfo);
}