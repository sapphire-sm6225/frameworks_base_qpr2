package android.media.tv.cam;


/**
 * @hide
 */
oneway interface ICamHostControlAskReleaseReplyCallback {
    void onAskReleaseReply(in String clientToken, in int replyStatus);
}