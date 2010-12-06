/*
 * Copyright (C) 2010 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package android.webkit;

import android.os.SystemClock;
import android.test.ActivityInstrumentationTestCase2;
import android.test.suitebuilder.annotation.MediumTest;
import android.text.BoringLayout.Metrics;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.MotionEvent;
import android.webkit.WebView;

/**
 * Touch test for fling scroll in WebView.
 *
 * To execute this test run:
 * ./development/testrunner/runtest.py frameworks-core -c android.webkit.FlingScroll
 * or
 * adb shell am instrument \
 * -e class 'android.webkit.FlingScroll' \
 * -w com.android.frameworks.coretests/android.test.InstrumentationTestRunner
 */
public class FlingScroll extends  ActivityInstrumentationTestCase2<WebViewStubActivity> {
    private static final long TEST_TIMEOUT = 20000L;
    private static final long TIME_FOR_LAYOUT = 100L;
    private static final String DYNAMIC_LENGTH_HTML = "<html><body><p style=\"height:%dpx;\">" +
            "Long page for fling scrolling</p></body></html>";
    private static final String LOGTAG = FlingScroll.class.getName();

    private WebView mWebView;
    private DisplayMetrics mMetrics;

    public FlingScroll() {
        super("android.webkit", WebViewStubActivity.class);
    }

    @Override
    protected void setUp() throws Exception {
        super.setUp();
        mWebView = getActivity().getWebView();
        mMetrics = mWebView.getContext().getResources().getDisplayMetrics();
    }

    @Override
    protected void tearDown() throws Exception {
        mWebView.clearHistory();
        mWebView.clearCache(true);
        super.tearDown();
    }

    public void testPreconditions() {
        assertNotNull(mWebView);
        assertNotNull(mMetrics);
    }

    /**
     * The test case initiates two fling motions and measures the scroll speed to
     * assure that the scroll speed is accelerated
     */
    @MediumTest
    public void testFlingScroll_noDelay() throws Exception {
        int dimension = 40 * mMetrics.heightPixels;
        mWebView.loadData(String.format(DYNAMIC_LENGTH_HTML, dimension), "text/html", "UTF-8");
        waitForLoadComplete(mWebView, TEST_TIMEOUT);

        final float centerX = mMetrics.widthPixels/2;
        final float dragFromY = 3*mMetrics.heightPixels/4;
        final float dragToY = mMetrics.heightPixels/4;
        final int quickTouchInterval = 5;
        final int slowTouchInterval = 10;
        final int speedDetectionDelay = 100;

        dragWithDelay(centerX, dragFromY, dragToY, 0, quickTouchInterval);
        Thread.sleep(speedDetectionDelay);
        float scrollSpeedSlow = mWebView.getScrollSpeed();

        dragWithDelay(centerX, dragFromY, dragToY, 0, slowTouchInterval);
        Thread.sleep(speedDetectionDelay);
        float scrollSpeedQuick = mWebView.getScrollSpeed();

        assertTrue(scrollSpeedQuick > scrollSpeedSlow);
    }

    /**
     * The test case initiates two fling motions where the second one includes a delay
     * and measures the scroll speed to assure that the scroll speed is NOT accelerated
     */
    @MediumTest
    public void testFlingScroll_withDelay() throws Exception {
        int dimension = 40 * mMetrics.heightPixels;
        mWebView.loadData(String.format(DYNAMIC_LENGTH_HTML, dimension), "text/html", "UTF-8");
        waitForLoadComplete(mWebView, TEST_TIMEOUT);

        final float centerX = mMetrics.widthPixels/2;
        final float dragFromY = 3*mMetrics.heightPixels/4;
        final float dragToY = mMetrics.heightPixels/4;
        final int quickTouchInterval = 5;
        final int slowTouchInterval = 10;
        final int touchDelay = 1000;
        final int speedDetectionDelay = 100;

        dragWithDelay(centerX, dragFromY, dragToY, 0, quickTouchInterval);
        Thread.sleep(speedDetectionDelay);
        float scrollSpeedQuick = mWebView.getScrollSpeed();

        dragWithDelay(centerX, dragFromY, dragToY, touchDelay, slowTouchInterval);
        Thread.sleep(speedDetectionDelay);
        float scrollSpeedSlow = mWebView.getScrollSpeed();

        assertTrue(scrollSpeedQuick > scrollSpeedSlow);
    }

    private void dragWithDelay(float x, float fromY,
            float toY, int delay, int interval) throws Exception {
        int stepCount = 10;

        long downTime = SystemClock.uptimeMillis();
        long eventTime = downTime;

        float y = fromY;
        float yStep = (toY - fromY) / stepCount;

        MotionEvent event = MotionEvent.obtain(downTime, eventTime,
               MotionEvent.ACTION_DOWN, x, y, 0);
        getInstrumentation().sendPointerSync(event);

        Thread.sleep(delay);
        eventTime += delay;

        for (int i = 0; i < stepCount; ++i) {
            y += yStep;
            eventTime += interval;
            event = MotionEvent.obtain(downTime, eventTime, MotionEvent.ACTION_MOVE, x, y, 0);
            getInstrumentation().sendPointerSync(event);
        }

        eventTime += interval;
        event = MotionEvent.obtain(downTime, eventTime, MotionEvent.ACTION_UP, x, y, 0);
        getInstrumentation().sendPointerSync(event);
    }

    private void waitForLoadComplete(final WebView webView, long timeout)
            throws InterruptedException {
        long i = 0L;
        do {
            Thread.sleep(TIME_FOR_LAYOUT);
            i += TIME_FOR_LAYOUT;
        } while (i < timeout && webView.getProgress() < 100);
    }

}
