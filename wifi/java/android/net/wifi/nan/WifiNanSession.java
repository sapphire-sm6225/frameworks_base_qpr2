/*
 * Copyright (C) 2016 The Android Open Source Project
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

package android.net.wifi.nan;

import android.annotation.NonNull;
import android.os.Handler;
import android.util.Log;

import dalvik.system.CloseGuard;

import java.lang.ref.WeakReference;

/**
 * This class represents a Wi-Fi NAN session - an attachment to the Wi-Fi NAN service through
 * which the app can execute discovery operations.
 *
 * @hide PROPOSED_NAN_API
 */
public class WifiNanSession {
    private static final String TAG = "WifiNanSession";
    private static final boolean DBG = false;
    private static final boolean VDBG = false; // STOPSHIP if true

    private WeakReference<WifiNanManager> mMgr;
    private final int mClientId;

    private boolean mTerminated = true;
    private final CloseGuard mCloseGuard = CloseGuard.get();

    /** @hide */
    public WifiNanSession(WifiNanManager manager, int clientId) {
        if (VDBG) Log.v(TAG, "New session created: manager=" + manager + ", clientId=" + clientId);

        mMgr = new WeakReference<>(manager);
        mClientId = clientId;
        mTerminated = false;

        mCloseGuard.open("disconnect");
    }

    /**
     * Disconnect from the Wi-Fi NAN service and, if no other applications are connected to NAN,
     * also disconnect from the NAN cluster. This method destroys all outstanding operations -
     * i.e. all publish and subscribes are terminated, and any outstanding data-links are
     * shut-down. However, it is good practice to terminate these discovery sessions and
     * connections explicitly before a disconnect.
     * <p>
     * An application may re-connect after a disconnect using
     * {@link WifiNanManager#connect(Handler, WifiNanEventCallback)} .
     */
    public void disconnect() {
        WifiNanManager mgr = mMgr.get();
        if (mgr == null) {
            Log.w(TAG, "disconnect: called post GC on WifiNanManager");
            return;
        }
        mgr.disconnect(mClientId);
        mTerminated = true;
        mMgr.clear();
        mCloseGuard.close();
    }

    /** @hide */
    @Override
    protected void finalize() throws Throwable {
        try {
            if (!mTerminated) {
                mCloseGuard.warnIfOpen();
                disconnect();
            }
        } finally {
            super.finalize();
        }
    }

    /**
     * Issue a request to the NAN service to create a new NAN publish discovery session, using
     * the specified {@code publishConfig} configuration. The results of the publish operation
     * are routed to the callbacks of {@link WifiNanDiscoverySessionCallback}:
     * <ul>
     *     <li>{@link WifiNanDiscoverySessionCallback#onPublishStarted(WifiNanPublishDiscoverySession)}
     *     is called when the publish session is created and provides a handle to the session.
     *     Further operations on the publish session can be executed on that object.
     *     <li>{@link WifiNanDiscoverySessionCallback#onSessionConfigFail(int)} is called if the
     *     publish operation failed.
     * </ul>
     * <p>
     * Other results of the publish session operations will also be routed to callbacks
     * on the {@code callback} object. The resulting publish session can be modified using
     * {@link WifiNanPublishDiscoverySession#updatePublish(PublishConfig)}.
     * <p>
     *      An application must use the {@link WifiNanDiscoveryBaseSession#terminate()} to
     *      terminate the publish discovery session once it isn't needed. This will free
     *      resources as well terminate any on-air transmissions.
     *
     * @param publishConfig The {@link PublishConfig} specifying the
     *            configuration of the requested publish session.
     * @param callback A {@link WifiNanDiscoverySessionCallback} derived object to be used for
     *                 session event callbacks.
     */
    public void publish(@NonNull PublishConfig publishConfig,
            @NonNull WifiNanDiscoverySessionCallback callback) {
        WifiNanManager mgr = mMgr.get();
        if (mgr == null) {
            Log.e(TAG, "publish: called post GC on WifiNanManager");
            return;
        }
        if (mTerminated) {
            Log.e(TAG, "publish: called after termination");
            return;
        }
        mgr.publish(mClientId, publishConfig, callback);
    }

    /**
     * Issue a request to the NAN service to create a new NAN subscribe discovery session, using
     * the specified {@code subscribeConfig} configuration. The results of the subscribe
     * operation are routed to the callbacks of {@link WifiNanDiscoverySessionCallback}:
     * <ul>
     *     <li>{@link WifiNanDiscoverySessionCallback#onSubscribeStarted(WifiNanSubscribeDiscoverySession)}
     *     is called when the subscribe session is created and provides a handle to the session.
     *     Further operations on the subscribe session can be executed on that object.
     *     <li>{@link WifiNanDiscoverySessionCallback#onSessionConfigFail(int)} is called if the
     *     subscribe operation failed.
     * </ul>
     * <p>
     * Other results of the subscribe session operations will also be routed to callbacks
     * on the {@code callback} object. The resulting subscribe session can be modified using
     * {@link WifiNanSubscribeDiscoverySession#updateSubscribe(SubscribeConfig)}.
     * <p>
     *      An application must use the {@link WifiNanDiscoveryBaseSession#terminate()} to
     *      terminate the subscribe discovery session once it isn't needed. This will free
     *      resources as well terminate any on-air transmissions.
     *
     * @param subscribeConfig The {@link SubscribeConfig} specifying the
     *            configuration of the requested subscribe session.
     * @param callback A {@link WifiNanDiscoverySessionCallback} derived object to be used for
     *                 session event callbacks.
     */
    public void subscribe(@NonNull SubscribeConfig subscribeConfig,
            @NonNull WifiNanDiscoverySessionCallback callback) {
        WifiNanManager mgr = mMgr.get();
        if (mgr == null) {
            Log.e(TAG, "publish: called post GC on WifiNanManager");
            return;
        }
        if (mTerminated) {
            Log.e(TAG, "publish: called after termination");
            return;
        }
        mgr.subscribe(mClientId, subscribeConfig, callback);
    }
}
