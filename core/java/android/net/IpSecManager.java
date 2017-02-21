/*
 * Copyright (C) 2017 The Android Open Source Project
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
package android.net;

import static com.android.internal.util.Preconditions.checkNotNull;

import android.content.Context;
import android.os.INetworkManagementService;
import java.net.DatagramSocket;
import java.net.Socket;

/** This class contains methods for managing IPSec sessions. */
public class IpSecManager {
    private static final String TAG = "IpSecManager";

    /**
     * Indicates that the combination of source IP, destination IP, and SPI was non-unique for a
     * given request, or that the local UDP port for encapsulation was unavailable. If encountered,
     * selection of a new SPI and local UDP encapsulation port are recommended..
     */
    public class TransformCollisionException extends Exception {}

    private final Context mContext;
    private final INetworkManagementService mService;

    public class ConfigHandle {
        private int mConfigId;
        private ConnectivityManager.PacketKeepalive mKeepalive;
    }

    public class PolicyHandle {
        private int mPolicyId;
    }

    public ConfigHandle activateIpSecConfig(IpSecTransportModeConfig config) {
        return new ConfigHandle();
    }

    public ConfigHandle activateIpSecConfig(IpSecTunnelModeConfig config) {
        return new ConfigHandle();
    }

    public void applyIpSecConfig(DatagramSocket s, ConfigHandle config) {}

    public void applyIpSecConfig(Socket s, ConfigHandle config) {}

    public PolicyHandle applyIpSecConfig(Network n, ConfigHandle config, Network via) {
        return new PolicyHandle();
    }

    public void deactivateConfig(ConfigHandle h) {}

    public void removePolicy(PolicyHandle h) {}

    public void deactivateAllConfigs() {}

    public void removeAllPolicies() {}

    /**
     * Retrieve an instance of an IpSecManager within you application context
     *
     * @param context the application context for this manager
     * @hide
     */
    public IpSecManager(Context context, INetworkManagementService service) {
        mContext = checkNotNull(context, "missing context");
        mService = checkNotNull(service, "missing service");
    }
}
