/*
 * Copyright (C) 2019 The Android Open Source Project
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

package com.android.server;

import static org.junit.Assert.fail;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.IDnsResolver;
import android.net.INetd;
import android.net.INetworkPolicyManager;
import android.net.INetworkStatsService;
import android.net.Network;
import android.net.metrics.IpConnectivityLog;
import android.net.util.MultinetworkPolicyTracker;
import android.os.Handler;
import android.os.INetworkManagementService;
import android.os.Message;
import android.os.SystemClock;

import androidx.test.InstrumentationRegistry;

import com.android.internal.util.WakeupMessage;
import com.android.server.connectivity.MockableSystemProperties;
import com.android.server.connectivity.Nat464Xlat;
import com.android.server.connectivity.ProxyTracker;
import com.android.server.connectivity.Tethering;
import com.android.testutils.HandlerUtilsKt;

public class WrappedConnectivityService extends ConnectivityService {
    private MockableSystemProperties mSystemProperties;

    public WrappedConnectivityService(Context context, INetworkManagementService netManager,
            INetworkStatsService statsService, INetworkPolicyManager policyManager,
            IpConnectivityLog log, INetd netd, IDnsResolver dnsResolver) {
        super(context, netManager, statsService, policyManager, dnsResolver, log, netd);
    }

    @Override
    protected MockableSystemProperties getSystemProperties() {
        // Minimal approach to overriding system properties: let most calls fall through to real
        // device values, and only override ones values that are important to this test.
        mSystemProperties = spy(new MockableSystemProperties());
        when(mSystemProperties.getInt("net.tcp.default_init_rwnd", 0)).thenReturn(0);
        when(mSystemProperties.getBoolean("ro.radio.noril", false)).thenReturn(false);
        return mSystemProperties;
    }

    @Override
    protected Tethering makeTethering() {
        return mock(Tethering.class);
    }

    @Override
    protected ProxyTracker makeProxyTracker() {
        return mock(ProxyTracker.class);
    }

    @Override
    protected int reserveNetId() {
        while (true) {
            final int netId = super.reserveNetId();

            // Don't overlap test NetIDs with real NetIDs as binding sockets to real networks
            // can have odd side-effects, like network validations succeeding.
            Context context = InstrumentationRegistry.getContext();
            final Network[] networks = ConnectivityManager.from(context).getAllNetworks();
            boolean overlaps = false;
            for (Network network : networks) {
                if (netId == network.netId) {
                    overlaps = true;
                    break;
                }
            }
            if (overlaps) continue;

            return netId;
        }
    }

    @Override
    protected boolean queryUserAccess(int uid, int netId) {
        return true;
    }

    public Nat464Xlat getNat464Xlat(WrappedNetworkAgent mna) {
        return getNetworkAgentInfoForNetwork(mna.getNetwork()).clatd;
    }

    @Override
    public MultinetworkPolicyTracker createMultinetworkPolicyTracker(
            Context c, Handler h, Runnable r) {
        final WrappedMultinetworkPolicyTracker
                tracker = new WrappedMultinetworkPolicyTracker(c, h, r);
        return tracker;
    }

    public WrappedMultinetworkPolicyTracker getMultinetworkPolicyTracker() {
        return (WrappedMultinetworkPolicyTracker) mMultinetworkPolicyTracker;
    }

    @Override
    public WakeupMessage makeWakeupMessage(
            Context context, Handler handler, String cmdName, int cmd, Object obj) {
        return new FakeWakeupMessage(context, handler, cmdName, cmd, 0, 0, obj);
    }

    @Override
    public boolean hasService(String name) {
        // Currenty, the only relevant service that ConnectivityService checks for is
        // ETHERNET_SERVICE.
        return Context.ETHERNET_SERVICE.equals(name);
    }

    @Override
    protected void registerNetdEventCallback() {
    }

    public void waitForIdle(int timeoutMs) {
        HandlerUtilsKt.waitForIdle(mHandlerThread, timeoutMs);
    }

    // Make systemReady public from the wrapper
    @Override
    public void systemReady() {
        super.systemReady();
    }

    public static class WrappedMultinetworkPolicyTracker extends MultinetworkPolicyTracker {
        volatile boolean mConfigRestrictsAvoidBadWifi;
        volatile int mConfigMeteredMultipathPreference;

        WrappedMultinetworkPolicyTracker(Context c, Handler h, Runnable r) {
            super(c, h, r);
        }

        @Override
        public boolean configRestrictsAvoidBadWifi() {
            return mConfigRestrictsAvoidBadWifi;
        }

        @Override
        public int configMeteredMultipathPreference() {
            return mConfigMeteredMultipathPreference;
        }
    }

    private static class FakeWakeupMessage extends WakeupMessage {
        private static final int UNREASONABLY_LONG_WAIT = 1000;

        FakeWakeupMessage(Context context, Handler handler, String cmdName, int cmd,
                int arg1, int arg2, Object obj) {
            super(context, handler, cmdName, cmd, arg1, arg2, obj);
        }

        @Override
        public void schedule(long when) {
            long delayMs = when - SystemClock.elapsedRealtime();
            if (delayMs < 0) delayMs = 0;
            if (delayMs > UNREASONABLY_LONG_WAIT) {
                fail("Attempting to send msg more than " + UNREASONABLY_LONG_WAIT
                        + "ms into the future: " + delayMs);
            }
            Message msg = mHandler.obtainMessage(mCmd, mArg1, mArg2, mObj);
            mHandler.sendMessageDelayed(msg, delayMs);
        }

        @Override
        public void cancel() {
            mHandler.removeMessages(mCmd, mObj);
        }

        @Override
        public void onAlarm() {
            throw new AssertionError("Should never happen. Update this fake.");
        }
    }
}

