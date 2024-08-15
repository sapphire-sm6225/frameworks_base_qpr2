package android.media.tv.cam;


/**
 * @hide
 */
interface IMmiSession {
    // Send user answers to CAM on the MMI Menu screen.
    void setMenuListAnswer(in int response);
    // Send user answers to CAM on the MMI Enq screen.
    void setEnquiryAnswer(in int answerId, in String answer);
    // Send CloseMmi APDU to Cam.
    void closeMmi();
    // Release MMI session.
    void close();
}