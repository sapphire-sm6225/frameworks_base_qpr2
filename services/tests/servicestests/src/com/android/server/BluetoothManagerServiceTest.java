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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.IBluetooth;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Resources;
import android.os.IBinder;
import android.os.UserHandle;
import android.test.AndroidTestCase;

import java.util.NoSuchElementException;

import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

public class BluetoothManagerServiceTest extends AndroidTestCase {

    @Mock private IBluetooth mBluetooth;
    @Mock private Intent mIntent;
    @Mock private Context mContext;
    @Mock private Resources mResources;
    @Mock private PackageManager mPackageManager;

    private ContentResolver mContentResolver;
    private BluetoothManagerService mManagerService;
    private BluetoothManagerService.ProfileServiceConnections mProfileServiceConnections;

    @Override
    public void setUp() {
        MockitoAnnotations.initMocks(this);
        mContentResolver = getContext().getContentResolver();
        when(mContext.getResources()).thenReturn(mResources);
        when(mContext.getContentResolver()).thenReturn(mContentResolver);
        when(mContext.getPackageManager()).thenReturn(mPackageManager);
        mManagerService = new BluetoothManagerService(mContext);
    }

    @Test
    public void testBindServiceShouldNotDoBindWhenBleOn() throws Exception {
        mManagerService.mBluetooth = mBluetooth;
        mManagerService.mEnable = true;
        when(mBluetooth.getState()).thenReturn(BluetoothAdapter.STATE_BLE_ON);
        BluetoothManagerService spy = spy(mManagerService);
        mProfileServiceConnections = spy.new ProfileServiceConnections(mIntent);
        mProfileServiceConnections.bindService();

        verify(spy, never()).doBind(mIntent, mProfileServiceConnections,
                0, UserHandle.CURRENT_OR_SELF);
    }

    @Test
    public void testBindServiceShouldDoBindWhenBtOn() throws Exception {
        mManagerService.mBluetooth = mBluetooth;
        mManagerService.mEnable = true;
        when(mBluetooth.getState()).thenReturn(BluetoothAdapter.STATE_ON);
        BluetoothManagerService spy = spy(mManagerService);
        mProfileServiceConnections = spy.new ProfileServiceConnections(mIntent);
        mProfileServiceConnections.bindService();

        verify(spy, times(1)).doBind(mIntent, mProfileServiceConnections,
                0, UserHandle.CURRENT_OR_SELF);
    }

    @Test
    public void testCatchNoSuchElementExceptionWhenUnlinkToDeath() {
        final ComponentName name = new ComponentName("com.android.foo", ".BarActivity");
        IBinder mockBinder = mock(IBinder.class);
        BluetoothManagerService spy = spy(mManagerService);
        mProfileServiceConnections = spy.new ProfileServiceConnections(mIntent);
        mProfileServiceConnections.mService = mockBinder;
        when(mockBinder.unlinkToDeath(any(), anyInt())).thenThrow(new NoSuchElementException());
        mProfileServiceConnections.onServiceDisconnected(name);
    }

}
