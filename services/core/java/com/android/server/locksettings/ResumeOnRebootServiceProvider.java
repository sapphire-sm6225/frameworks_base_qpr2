/*
 * Copyright (C) 2020 The Android Open Source Project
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

package com.android.server.locksettings;

import android.Manifest;
import android.annotation.NonNull;
import android.annotation.Nullable;
import android.app.AppGlobals;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.IPackageManager;
import android.content.pm.PackageManager;
import android.content.pm.ParceledListSlice;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.os.Bundle;
import android.os.IBinder;
import android.os.ParcelableException;
import android.os.RemoteCallback;
import android.os.RemoteException;
import android.os.UserHandle;
import android.provider.DeviceConfig;
import android.service.resumeonreboot.IResumeOnRebootService;
import android.service.resumeonreboot.ResumeOnRebootService;
import android.util.Slog;

import com.android.internal.annotations.VisibleForTesting;
import com.android.internal.os.BackgroundThread;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** @hide */
public class ResumeOnRebootServiceProvider {

    private static final String PROVIDER_PACKAGE = DeviceConfig.getString(
            DeviceConfig.NAMESPACE_OTA, "resume_on_reboot_service_package",
            "com.google.android.gms");
    private static final String PROVIDER_REQUIRED_PERMISSION =
            Manifest.permission.BIND_RESUME_ON_REBOOT_SERVICE;
    private static final String TAG = "ResumeOnRebootServiceProvider";

    private final Context mContext;
    private final IPackageManager mPackageManager;

    public ResumeOnRebootServiceProvider(Context context) {
        this(context, AppGlobals.getPackageManager());
    }

    @VisibleForTesting
    public ResumeOnRebootServiceProvider(Context context, IPackageManager iPackageManager) {
        this.mContext = context;
        this.mPackageManager = iPackageManager;
    }

    @Nullable
    private ServiceInfo resolveService() {
        Intent intent = new Intent();
        intent.setAction(ResumeOnRebootService.SERVICE_INTERFACE);
        intent.setPackage(PROVIDER_PACKAGE);

        int permissionCheckResult;
        try {
            permissionCheckResult = mPackageManager.checkPermission(
                    PROVIDER_REQUIRED_PERMISSION,
                    PROVIDER_PACKAGE, mContext.getUserId());
        } catch (RemoteException e) {
            Slog.i(TAG, "Unable to verify package permission.");
            return null;
        }
        if (permissionCheckResult != PackageManager.PERMISSION_GRANTED) {
            Slog.i(TAG, "Package doesn't have required permission");
            return null;
        }
        ParceledListSlice<ResolveInfo> resolvedIntent = null;
        try {
            resolvedIntent =
                    mPackageManager.queryIntentServices(intent,
                            null, 0, mContext.getUserId());
        } catch (RemoteException e) {
            Slog.e(TAG, "Unable to query service.", e);
        }
        if (resolvedIntent == null || resolvedIntent.getList().isEmpty()) {
            Slog.i(TAG, "Resolved service list is empty.");
            return null;
        }
        for (ResolveInfo resolvedInfo : resolvedIntent.getList()) {
            if (resolvedInfo.serviceInfo != null &&
                    PROVIDER_REQUIRED_PERMISSION.equals(resolvedInfo.serviceInfo.permission)) {
                return resolvedInfo.serviceInfo;
            }
        }
        return null;
    }

    @Nullable
    public ResumeOnRebootServiceConnection getServiceConnection() {
        ServiceInfo serviceInfo = resolveService();
        if (serviceInfo == null) {
            return null;
        }
        return new ResumeOnRebootServiceConnection(mContext, serviceInfo.getComponentName());
    }

    public static class ResumeOnRebootServiceConnection {

        private static final String TAG = "ResumeOnRebootServiceConnection";
        private final Context mContext;
        private final ComponentName mComponentName;
        private IResumeOnRebootService binder;

        private ResumeOnRebootServiceConnection(Context context,
                @NonNull ComponentName componentName) {
            mContext = context;
            mComponentName = componentName;
        }

        public void unbindService() {
            mContext.unbindService(new ServiceConnection() {
                @Override
                public void onServiceConnected(ComponentName name, IBinder service) {
                }

                @Override
                public void onServiceDisconnected(ComponentName name) {
                    binder = null;

                }
            });
        }

        public void bindToService(long timeOut) throws TimeoutException {
            if (binder == null || !binder.asBinder().isBinderAlive()) {
                CountDownLatch connectionLatch = new CountDownLatch(1);
                Intent intent = new Intent();
                intent.setComponent(mComponentName);
                final boolean success = mContext.bindServiceAsUser(intent, new ServiceConnection() {
                            @Override
                            public void onServiceConnected(ComponentName name, IBinder service) {
                                binder = IResumeOnRebootService.Stub.asInterface(service);
                                connectionLatch.countDown();
                            }

                            @Override
                            public void onServiceDisconnected(ComponentName name) {
                            }
                        },
                        Context.BIND_AUTO_CREATE | Context.BIND_FOREGROUND_SERVICE,
                        BackgroundThread.getHandler(), UserHandle.of(mContext.getUserId()));

                if (!success) {
                    Slog.e(TAG, "Binding: " + mComponentName + " u" + mContext.getUserId()
                            + " failed.");
                }
                waitForLatch(connectionLatch, "serviceConnection", timeOut);
            }
        }

        public byte[] wrapSecret(byte[] secret, long lifeTimeInMillis,
                long timeOut)
                throws RemoteException, TimeoutException, IOException {
            if (binder == null || !binder.asBinder().isBinderAlive()) {
                throw new RemoteException("Service not bound");
            }
            CountDownLatch binderLatch = new CountDownLatch(1);
            ResumeOnRebootServiceCallback
                    resultCallback =
                    new ResumeOnRebootServiceCallback(
                            binderLatch);
            binder.wrapSecret(secret, lifeTimeInMillis, new RemoteCallback(resultCallback));
            waitForLatch(binderLatch, "wrapSecret", timeOut);
            if (resultCallback.getResult().containsKey(ResumeOnRebootService.EXCEPTION_KEY)) {
                ParcelableException exception = resultCallback.getResult().getParcelable(
                        ResumeOnRebootService.EXCEPTION_KEY);
                exception.maybeRethrow(IOException.class);
            }
            return resultCallback.result.getByteArray(ResumeOnRebootService.WRAPPED_BLOB_KEY);
        }

        public byte[] unwrap(byte[] cipherText, long timeOut)
                throws RemoteException, TimeoutException, IOException {
            if (binder == null || !binder.asBinder().isBinderAlive()) {
                throw new RemoteException("Service not bound");
            }
            CountDownLatch binderLatch = new CountDownLatch(1);
            ResumeOnRebootServiceCallback
                    resultCallback =
                    new ResumeOnRebootServiceCallback(
                            binderLatch);
            binder.unwrap(cipherText, new RemoteCallback(resultCallback));
            waitForLatch(binderLatch, "unWrapSecret", timeOut);
            if (resultCallback.getResult().containsKey(ResumeOnRebootService.EXCEPTION_KEY)) {
                ParcelableException exception = resultCallback.getResult().getParcelable(
                        ResumeOnRebootService.EXCEPTION_KEY);
                exception.maybeRethrow(IOException.class);
            }
            return resultCallback.getResult().getByteArray(
                    ResumeOnRebootService.UNWRAPPED_BLOB_KEY);
        }

        private void waitForLatch(CountDownLatch latch, String reason, long timeOut)
                throws TimeoutException {
            try {
                if (!latch.await(timeOut, TimeUnit.SECONDS)) {
                    throw new TimeoutException("Latch wait for " + reason + " elapsed");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Latch wait for " + reason + " interrupted");
            }
        }
    }

    private static class ResumeOnRebootServiceCallback implements
            RemoteCallback.OnResultListener {

        private final CountDownLatch mResultLatch;
        private Bundle result;

        private ResumeOnRebootServiceCallback(CountDownLatch resultLatch) {
            this.mResultLatch = resultLatch;
        }

        @Override
        public void onResult(@Nullable Bundle result) {
            this.result = result;
            mResultLatch.countDown();
        }

        private Bundle getResult() {
            return result;
        }
    }
}
