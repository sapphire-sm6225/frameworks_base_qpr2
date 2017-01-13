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
import android.os.Binder;
import android.os.INetworkManagementService;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import android.system.ErrnoException;
import android.util.AndroidException;
import android.util.Log;
import java.io.IOException;
import java.net.DatagramSocket;
import java.net.Socket;
import java.net.SocketException;

/** This class contains methods for managing IPSec sessions. */
public final class IpSecManager {
    private static final String TAG = "IpSecManager";

    /**
     * Indicates that the combination of source IP, destination IP, and SPI was non-unique for a
     * given request. If encountered, selection of a new SPI is recommended.
     */
    public final class TransformCollisionException extends AndroidException {
        private final int mSpi;

        TransformCollisionException(String msg, int spi) {
            super(msg);
            mSpi = spi;
        }

        public int getSpi() {
            return mSpi;
        }
    }

    private final Context mContext;
    private final INetworkManagementService mService;

    /**
     * Request creation of a security association and security policy to perform transport-mode
     * IPsec encapsulation of the traffic on a given socket bound for a specific destination. The
     * socket must be bound to a port prior to requesting an IPsec transform.
     *
     * @param transform an {@link IpSecTransform}, which is either a tunnel or transport mode
     *     specifider for an IPSec session.
     * @throws TransformCollisionException if the SPI collides with an existing transform
     *     (unlikely).
     */
    public void applyTransportModeTransform(Socket s, IpSecTransform transform)
            throws TransformCollisionException, IOException {
        applyTransportModeTransform(ParcelFileDescriptor.fromSocket(s), transform);
    }

    /**
     * Request creation of a security association and security policy to perform transport-mode
     * IPsec encapsulation of the traffic on a given socket bound for a specific destination. The
     * socket must be bound to a port prior to requesting an IPsec transform.
     *
     * @param transform an {@link IpSecTransform}, which is either a tunnel or transport mode
     *     specifider for an IPSec session.
     * @throws TransformCollisionException if the SPI collides with an existing transform
     *     (unlikely).
     */
    public void applyTransportModeTransform(DatagramSocket socket, IpSecTransform transform)
            throws TransformCollisionException, IOException {
        applyTransportModeTransform(ParcelFileDescriptor.fromDatagramSocket(socket), transform);
    }

    /** TODO: Docstring */
    private void applyTransportModeTransform(ParcelFileDescriptor pfd, IpSecTransform transform) {}

    /** TODO: Docstring */
    public void applyTunnelModeTransform(Network net, IpSecTransform transform) {}

    /** TODO: Docstring */
    public void removeTransportModeTransform(Socket s, IpSecTransform transform) {}

    /** TODO: Docstring */
    public void removeTransportModeTransform(DatagramSocket s, IpSecTransform transform) {}

    /** TODO: Docstring */
    public void removeTunnelModeTransform(Network net, IpSecTransform transform) {}

    /**
     * Activate a transform, which will reserve and allocate all necessary resources for this
     * transform to be applied to sockets or Networks.
     *
     * @param transform a transport mode IpSecTransform object
     */
    public void activateTransform(IpSecTransform transform) throws IOException {
        int transformId;
        synchronized (transform) {
            try {
                transformId = mService.addTransform(transform.getConfig(), new Binder());
            } catch (RemoteException e) {
                throw e.rethrowFromSystemServer();
            }

            if (transformId < 0) {
                throw new ErrnoException("addTransform", -transformId).rethrowAsIOException();
            }

            transform.startKeepalive(mContext); // Will silently fail if not required
            transform.setTransformId(transformId);
            Log.d(TAG, "Added Transform with Id " + transformId);
        }
    }

    /**
     * This method will silently succeed if the specified transform has already been removed.
     *
     * @param transform a transport mode IpSecTransform object
     */
    public void deactiveTransform(IpSecTransform transform) {
        final int transformId;
        synchronized (transform) {
            transformId = transform.getTransformId();
            Log.d(TAG, "Removing Transform with Id " + transformId);

            // Always safe to attempt cleanup
            if (transformId == IpSecTransform.INVALID_TRANSFORM_ID) {
                return;
            }
            try {
                transform.stopKeepalive();
                mService.removeTransform(transformId);
            } catch (RemoteException e) {
                transform.setTransformId(transformId);
                throw e.rethrowFromSystemServer();
            } finally {
                transform.setTransformId(IpSecTransform.INVALID_TRANSFORM_ID);
            }
        }
    }

    /** TODO: Docstring */
    public ParcelFileDescriptor openUdpEncapsulationSocket(int port) throws SocketException {
        return ParcelFileDescriptor.fromDatagramSocket(new DatagramSocket());
    }

    /** TODO: Docstring */
    public void closeUdpEncapsulationSocket(ParcelFileDescriptor fd) {}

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
