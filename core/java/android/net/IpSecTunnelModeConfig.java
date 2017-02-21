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

import android.os.Parcel;
import android.os.Parcelable;
import android.util.Log;
import java.net.InetAddress;
import java.net.UnknownHostException;

public class IpSecTunnelModeConfig implements Parcelable {
    private static final String TAG = "IpSecTunnelModeConfig";

    /** Specifies IpSec traffic will be encapsulated in IP. */
    public static final int ENCAP_ESPINIP = 0;

    /**
     * IpSec traffic will be encapsulated within UDP using the standard IKE implementation. These
     * packets will have a UDP header applied encapsulating the ESP header.
     */
    public static final int ENCAP_ESPINUDP = 1;

    /**
     * IpSec traffic will be encapsulated within a UDP header with an additional 8-byte header pad
     * that prevents traffic from being interpreted as IKE or as ESP over UDP.
     */
    public static final int ENCAP_ESPINUDP_NONIKE = 2;

    public static class IpSecFlowConfig {
        // Minimum requirements for identifying a transform
        // SPI identifying the IPSec flow in packet processing
        // and a remote IP address
        int spi;

        // Encryption Algorithm
        IpSecAlgorithm encryption;

        // Authentication Algorithm
        IpSecAlgorithm authentication;
    };

    public IpSecFlowConfig in;
    public IpSecFlowConfig out;

    // For tunnel mode IPv4 UDP Encapsulation
    // IpSecTransform#ENCAP_ESP_*, such as ENCAP_ESPINUDP_IKE
    public int encapsulationType;
    public int encapsulationLocalPort;
    public int encapsulationRemotePort;

    // An interval, in seconds between the NattKeepalive packets
    int nattKeepaliveInterval;

    InetAddress local;
    InetAddress remote;

    // Parcelable Methods

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel p, int flags) {
        p.writeInt(in.spi);
        p.writeParcelable(in.encryption, flags);
        p.writeParcelable(in.authentication, flags);
        p.writeInt(out.spi);
        p.writeParcelable(out.encryption, flags);
        p.writeParcelable(out.authentication, flags);
        p.writeInt(encapsulationType);
        p.writeInt(encapsulationLocalPort);
        p.writeInt(encapsulationRemotePort);
        p.writeInt(nattKeepaliveInterval);
        //if these are null, this will fail. Since they must not be null, this is fine.
        p.writeString(local.getHostAddress());
        p.writeString(remote.getHostAddress());
    }

    public IpSecTunnelModeConfig() {
        in = new IpSecFlowConfig();
        out = new IpSecFlowConfig();
    }

    private static InetAddress readInetAddressFromParcel(Parcel in) {
        String addrString = in.readString();
        if (addrString == null) {
            return null;
        }
        try {
            return InetAddress.getByName(addrString);
        } catch (UnknownHostException e) {
            Log.wtf(TAG, "Invalid IpAddress " + addrString);
            return null;
        }
    }

    private IpSecTunnelModeConfig(Parcel p) {
        in.spi = p.readInt();
        in.encryption = (IpSecAlgorithm) p.readParcelable(IpSecAlgorithm.class.getClassLoader());
        in.authentication =
                (IpSecAlgorithm) p.readParcelable(IpSecAlgorithm.class.getClassLoader());
        out.spi = p.readInt();
        out.encryption = (IpSecAlgorithm) p.readParcelable(IpSecAlgorithm.class.getClassLoader());
        out.authentication =
                (IpSecAlgorithm) p.readParcelable(IpSecAlgorithm.class.getClassLoader());
        encapsulationType = p.readInt();
        encapsulationLocalPort = p.readInt();
        encapsulationRemotePort = p.readInt();
        local = readInetAddressFromParcel(p);
        remote = readInetAddressFromParcel(p);
    }

    public static final Parcelable.Creator<IpSecTunnelModeConfig> CREATOR =
            new Parcelable.Creator<IpSecTunnelModeConfig>() {
                public IpSecTunnelModeConfig createFromParcel(Parcel in) {
                    return new IpSecTunnelModeConfig(in);
                }

                public IpSecTunnelModeConfig[] newArray(int size) {
                    return new IpSecTunnelModeConfig[size];
                }
            };
}
