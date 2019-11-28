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

package com.android.server.compat;

import static com.android.internal.compat.OverrideAllowedState.ALLOWED;
import static com.android.internal.compat.OverrideAllowedState.DISABLED_NON_TARGET_SDK;
import static com.android.internal.compat.OverrideAllowedState.DISABLED_NOT_DEBUGGABLE;
import static com.android.internal.compat.OverrideAllowedState.DISABLED_TARGET_SDK_TOO_HIGH;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.content.pm.PackageManager;

import androidx.test.runner.AndroidJUnit4;

import com.android.internal.compat.AndroidBuildClassifier;
import com.android.internal.compat.OverrideAllowedState;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

@RunWith(AndroidJUnit4.class)
public class OverrideValidatorImplTest {
    private static final String PACKAGE_NAME = "my.package";
    private static final int TARGET_SDK = 10;
    private static final int TARGET_SDK_BEFORE = 9;
    private static final int TARGET_SDK_AFTER = 11;

    @Mock
    private PackageManager mPackageManager;
    @Mock
    CompatChange.ChangeListener mListener1, mListener2;
    @Mock
    AndroidBuildClassifier mBuildClassifier;
    @Mock
    Context mContext;
    OverrideValidatorImpl mOverrideValidator;
    CompatConfig mCompatConfig;

    private void setDebuggableBuild() throws Exception {
        when(mBuildClassifier.isDebuggableBuild()).thenReturn(true);
    }

    private void setBetaBuild() throws Exception {
        when(mBuildClassifier.isDebuggableBuild()).thenReturn(false);
        when(mBuildClassifier.isFinalBuild()).thenReturn(false);
    }

    private void setFinalBuild() throws Exception {
        when(mBuildClassifier.isDebuggableBuild()).thenReturn(false);
        when(mBuildClassifier.isFinalBuild()).thenReturn(true);
    }

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
        mCompatConfig = new CompatConfig();
        when(mContext.getPackageManager()).thenReturn(mPackageManager);
        mOverrideValidator = new OverrideValidatorImpl(mBuildClassifier, mContext, mCompatConfig);
    }

    @Test
    public void testAllowAnyOverrideForDebuggableBuild() throws Exception {
        setDebuggableBuild();
        when(mPackageManager.getApplicationInfo(eq(PACKAGE_NAME), anyInt()))
                .thenReturn(ApplicationInfoBuilder.create()
                        .withPackageName(PACKAGE_NAME)
                        .withTargetSdk(TARGET_SDK)
                        .debuggable()
                        .build());
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(TARGET_SDK_BEFORE, 1)
                .addTargetSdkChangeWithId(TARGET_SDK, 2)
                .addTargetSdkChangeWithId(TARGET_SDK_AFTER, 3)
                .addEnabledChangeWithId(4)
                .addDisabledChangeWithId(5)
                .addAll(mCompatConfig);

        assertThat(mOverrideValidator.getOverrideAllowedState(1, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(ALLOWED, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(2, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(ALLOWED, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(3, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(ALLOWED, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(4, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(ALLOWED, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(5, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(ALLOWED, -1, -1));
    }

    @Test
    public void testAllowAnyTargetSdkForDebuggableAppBetaBuild() throws Exception {
        setBetaBuild();
        when(mPackageManager.getApplicationInfo(eq(PACKAGE_NAME), anyInt()))
                .thenReturn(ApplicationInfoBuilder.create()
                        .withPackageName(PACKAGE_NAME)
                        .withTargetSdk(TARGET_SDK)
                        .debuggable()
                        .build());
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(TARGET_SDK_BEFORE, 1)
                .addTargetSdkChangeWithId(TARGET_SDK, 2)
                .addTargetSdkChangeWithId(TARGET_SDK_AFTER, 3)
                .addAll(mCompatConfig);

        assertThat(mOverrideValidator.getOverrideAllowedState(1, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(ALLOWED, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(2, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(ALLOWED, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(3, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(ALLOWED, -1, -1));
    }

    @Test
    public void testRejectAnyNonTargetSdkForDebuggableAppBetaBuild() throws Exception {
        setBetaBuild();
        when(mPackageManager.getApplicationInfo(eq(PACKAGE_NAME), anyInt()))
                .thenReturn(ApplicationInfoBuilder.create()
                        .withPackageName(PACKAGE_NAME)
                        .withTargetSdk(TARGET_SDK)
                        .debuggable()
                        .build());
        ChangeConfigBuilder.create()
                .addEnabledChangeWithId(1)
                .addDisabledChangeWithId(2)
                .addAll(mCompatConfig);

        assertThat(mOverrideValidator.getOverrideAllowedState(1, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NON_TARGET_SDK, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(2, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NON_TARGET_SDK, -1, -1));
    }

    @Test
    public void testRejectAnyOverrideForNonDebuggableAppBetaBuild() throws Exception {
        setBetaBuild();
        when(mPackageManager.getApplicationInfo(eq(PACKAGE_NAME), anyInt()))
                .thenReturn(ApplicationInfoBuilder.create()
                        .withPackageName(PACKAGE_NAME)
                        .withTargetSdk(10)
                        .build());
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(TARGET_SDK_BEFORE, 1)
                .addTargetSdkChangeWithId(TARGET_SDK, 2)
                .addTargetSdkChangeWithId(TARGET_SDK_AFTER, 3)
                .addEnabledChangeWithId(4)
                .addDisabledChangeWithId(5)
                .addAll(mCompatConfig);

        assertThat(mOverrideValidator.getOverrideAllowedState(1, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(2, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(3, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(4, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(5, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
    }

    @Test
    public void testAllowTargetSdkOptinForDebuggableAppFinalBuild() throws Exception {
        setFinalBuild();
        when(mPackageManager.getApplicationInfo(eq(PACKAGE_NAME), anyInt()))
                .thenReturn(ApplicationInfoBuilder.create()
                        .withPackageName(PACKAGE_NAME)
                        .withTargetSdk(TARGET_SDK)
                        .debuggable()
                        .build());
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(TARGET_SDK_AFTER, 1)
                .addAll(mCompatConfig);

        assertThat(mOverrideValidator.getOverrideAllowedState(1, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(ALLOWED, -1, -1));
    }

    @Test
    public void testRejectTargetSdkOptoutForDebuggableAppFinalBuild() throws Exception {
        setFinalBuild();
        when(mPackageManager.getApplicationInfo(eq(PACKAGE_NAME), anyInt()))
                .thenReturn(ApplicationInfoBuilder.create()
                        .withPackageName(PACKAGE_NAME)
                        .withTargetSdk(TARGET_SDK)
                        .debuggable()
                        .build());
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(TARGET_SDK_BEFORE, 1)
                .addTargetSdkChangeWithId(TARGET_SDK, 2)
                .addAll(mCompatConfig);

        assertThat(mOverrideValidator.getOverrideAllowedState(1, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_TARGET_SDK_TOO_HIGH, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(2, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_TARGET_SDK_TOO_HIGH, -1, -1));
    }

    @Test
    public void testRejectAnyNonTargetSdkForDebuggableAppFinalBuild() throws Exception {
        setFinalBuild();
        when(mPackageManager.getApplicationInfo(eq(PACKAGE_NAME), anyInt()))
                .thenReturn(ApplicationInfoBuilder.create()
                        .withPackageName(PACKAGE_NAME)
                        .withTargetSdk(TARGET_SDK)
                        .debuggable()
                        .build());
        ChangeConfigBuilder.create()
                .addEnabledChangeWithId(1)
                .addDisabledChangeWithId(2)
                .addAll(mCompatConfig);

        assertThat(mOverrideValidator.getOverrideAllowedState(1, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NON_TARGET_SDK, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(2, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NON_TARGET_SDK, -1, -1));
    }

    @Test
    public void testRejectAnyOverrideForNonDebuggableAppFinalBuild() throws Exception {
        setFinalBuild();
        when(mPackageManager.getApplicationInfo(eq(PACKAGE_NAME), anyInt()))
                .thenReturn(ApplicationInfoBuilder.create()
                        .withPackageName(PACKAGE_NAME)
                        .withTargetSdk(10)
                        .build());
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(TARGET_SDK_BEFORE, 1)
                .addTargetSdkChangeWithId(TARGET_SDK, 2)
                .addTargetSdkChangeWithId(TARGET_SDK_AFTER, 3)
                .addEnabledChangeWithId(4)
                .addDisabledChangeWithId(5)
                .addAll(mCompatConfig);

        assertThat(mOverrideValidator.getOverrideAllowedState(1, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(2, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(3, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(4, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
        assertThat(mOverrideValidator.getOverrideAllowedState(5, PACKAGE_NAME))
                .isEqualTo(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
    }
}
