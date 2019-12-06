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
import static com.android.internal.compat.OverrideAllowedState.DISABLED_NOT_DEBUGGABLE;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertThrows;

import android.content.pm.ApplicationInfo;

import androidx.test.runner.AndroidJUnit4;

import com.android.internal.compat.IOverrideValidator;
import com.android.internal.compat.OverrideAllowedState;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.File;
import java.util.UUID;

@RunWith(AndroidJUnit4.class)
public class CompatConfigTest {

    @Mock
    private IOverrideValidator mAlwaysValid;
    @Mock
    private IOverrideValidator mAlwaysInvalid;
    private CompatConfig mCompatConfig;

    private File createTempDir() {
        String base = System.getProperty("java.io.tmpdir");
        File dir = new File(base, UUID.randomUUID().toString());
        assertThat(dir.mkdirs()).isTrue();
        return dir;
    }

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
        when(mAlwaysValid.getOverrideAllowedState(anyLong(), anyString()))
            .thenReturn(new OverrideAllowedState(ALLOWED, -1, -1));
        when(mAlwaysInvalid.getOverrideAllowedState(anyLong(), anyString()))
            .thenReturn(new OverrideAllowedState(DISABLED_NOT_DEBUGGABLE, -1, -1));
        mCompatConfig = new CompatConfig();
    }

    @Test
    public void testUnknownChangeEnabled() throws Exception {
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .build();
        assertThat(mCompatConfig.isChangeEnabled(1234L, app)).isTrue();
    }

    @Test
    public void testDisabledChangeDisabled() throws Exception {
        final long changeId = 1234L;
        ChangeConfigBuilder.create()
                .addDisabledChangeWithId(changeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .build();

        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isFalse();
    }

    @Test
    public void testTargetSdkChangeDisabled() throws Exception {
        final long changeId = 1234L;
        final int targetSdk = 2;
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(targetSdk, changeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(targetSdk)
                .build();

        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isFalse();
    }

    @Test
    public void testTargetSdkChangeEnabled() throws Exception {
        final long changeId = 1234L;
        final int targetSdk = 2;
        final int targetSdkHigher = 3;
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(targetSdk, changeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(targetSdkHigher)
                .build();

        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isTrue();
    }

    @Test
    public void testDisabledOverrideTargetSdkChange() throws Exception {
        final long changeId = 1234L;
        final int targetSdk = 2;
        final int targetSdkHigher = 3;
        ChangeConfigBuilder.create()
                .addTargetSdkDisabledChangeWithId(targetSdk, changeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(targetSdkHigher)
                .build();

        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isFalse();
    }

    @Test
    public void testGetDisabledChanges() throws Exception {
        final long disabledChangeId = 1234L;
        final long otherChangeId = 2345L;
        ChangeConfigBuilder.create()
                .addDisabledChangeWithId(disabledChangeId)
                .addEnabledChangeWithId(otherChangeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(2)
                .build();

        assertThat(mCompatConfig.getDisabledChanges(app)).asList().containsExactly(
                disabledChangeId);
    }

    @Test
    public void testGetDisabledChangesSorted() throws Exception {
        final long highestChangeId = 1234L;
        final long middleChangeId = 123L;
        final long lowestChangeId = 12L;
        ChangeConfigBuilder.create()
                .addDisabledChangeWithId(highestChangeId)
                .addDisabledChangeWithId(middleChangeId)
                .addDisabledChangeWithId(lowestChangeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(2)
                .build();

        assertThat(mCompatConfig.getDisabledChanges(app)).asList()
                .containsExactly(lowestChangeId, middleChangeId, highestChangeId);
    }

    @Test
    public void testPackageOverrideEnabled() throws Exception {
        final long changeId = 1234L;
        final String appPackage = "com.some.package";
        final String otherAppPackage = "com.other.package";
        ChangeConfigBuilder.create()
                .addDisabledChangeWithId(changeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName(appPackage)
                .withTargetSdk(2)
                .build();
        ApplicationInfo otherApp = ApplicationInfoBuilder.create()
                .withPackageName(otherAppPackage)
                .withTargetSdk(2)
                .build();
        OverridesBuilder.create()
                .enable(changeId)
                .toPackage(appPackage)
                .override(mCompatConfig, mAlwaysValid);

        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isTrue();
        assertThat(mCompatConfig.isChangeEnabled(changeId, otherApp)).isFalse();
    }

    @Test
    public void testPackageOverrideDisabled() throws Exception {
        final long changeId = 1234L;
        final String appPackage = "com.some.package";
        final String otherAppPackage = "com.other.package";
        ChangeConfigBuilder.create()
                .addEnabledChangeWithId(changeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName(appPackage)
                .build();
        ApplicationInfo otherApp = ApplicationInfoBuilder.create()
                .withPackageName(otherAppPackage)
                .build();
        OverridesBuilder.create()
                .disable(changeId)
                .toPackage(appPackage)
                .override(mCompatConfig, mAlwaysValid);
        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(changeId, otherApp)).isTrue();
    }

    @Test
    public void testPackageOverrideUnknownPackage() throws Exception {
        final long changeId = 1234L;
        final String appPackage = "com.some.package";
        final String otherAppPackage = "com.other.package";
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName(appPackage)
                .withTargetSdk(2)
                .build();
        ApplicationInfo otherApp = ApplicationInfoBuilder.create()
                .withPackageName(otherAppPackage)
                .withTargetSdk(2)
                .build();
        OverridesBuilder.create()
                .disable(changeId)
                .toPackage(appPackage)
                .override(mCompatConfig, mAlwaysValid);

        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(changeId, otherApp)).isTrue();
    }

    @Test
    public void testPreventAddOverride() throws Exception {
        final long changeId = 1234L;
        ChangeConfigBuilder.create()
                .addDisabledChangeWithId(changeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .build();

        assertThrows(SecurityException.class,
                () -> OverridesBuilder.create()
                    .enable(changeId)
                    .toPackage("com.some.package")
                    .override(mCompatConfig, mAlwaysInvalid)
        );

        assertThat(mCompatConfig.isChangeEnabled(1234L, app)).isFalse();
    }

    @Test
    public void testPreventRemoveOverride() throws Exception {
        final long changeId = 1234L;
        final String packageName = "com.some.package";
        ChangeConfigBuilder.create()
                .addDisabledChangeWithId(changeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName(packageName)
                .build();
        // Assume the override was allowed to be added.
        OverridesBuilder.create()
                .enable(changeId)
                .toPackage(packageName)
                .override(mCompatConfig, mAlwaysValid);
        // Validator allows turning on the change.
        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isTrue();
        // Try to turn off change, but validator prevents it.
        assertThrows(SecurityException.class,
                () -> mCompatConfig.removeOverride(changeId, packageName, mAlwaysInvalid));
        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isTrue();
    }

    @Test
    public void testPackageOverrideUnknownChange() throws Exception {
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(1)
                .build();
        assertThat(mCompatConfig.isChangeEnabled(1234L, app)).isTrue();
    }

    @Test
    public void testRemovePackageOverride() throws Exception {
        final long changeId = 1234L;
        final String packageName = "com.some.package";
        ChangeConfigBuilder.create()
                .addEnabledChangeWithId(changeId)
                .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationInfoBuilder.create()
                .withPackageName(packageName)
                .build();

        assertThat(mCompatConfig.addOverride(changeId, packageName, false, mAlwaysValid))
                .isTrue();
        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isFalse();

        mCompatConfig.removeOverride(changeId, packageName, mAlwaysValid);
        assertThat(mCompatConfig.isChangeEnabled(changeId, app)).isTrue();
    }

    @Test
    public void testLookupChangeId() throws Exception {
        final long changeId = 1234L;
        final String changeName = "MY_CHANGE";
        final long otherChangeId = 2345L;
        final String otherChangeName = "MY_CHANGE";
        ChangeConfigBuilder.create()
                .addEnabledChangeWithIdAndName(changeId, changeName)
                .addEnabledChangeWithIdAndName(otherChangeId, otherChangeName)
                .addAll(mCompatConfig);

        assertThat(mCompatConfig.lookupChangeId(changeName)).isEqualTo(changeId);
    }

    @Test
    public void testLookupChangeIdNotPresent() throws Exception {
        assertThat(mCompatConfig.lookupChangeId("MY_CHANGE")).isEqualTo(-1L);
    }

    @Test
    public void testReadConfig() throws Exception {
        File dir = createTempDir();
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(2, 1234L)
                .addDisabledChangeWithId(1235L)
                .addEnabledChangeWithId(1236)
                .saveToFile(dir, "/platform_compat_config.xml");
        mCompatConfig.initConfigFromLib(dir);

        ApplicationInfo appTargetSdk1 = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(1)
                .build();
        ApplicationInfo appTargetSdk3 = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(3)
                .build();
        ApplicationInfo appTargetSdk5 = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(5)
                .build();

        assertThat(mCompatConfig.isChangeEnabled(1234L, appTargetSdk1)).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(1234L, appTargetSdk3)).isTrue();
        assertThat(mCompatConfig.isChangeEnabled(1235L, appTargetSdk5)).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(1236L, appTargetSdk1)).isTrue();
    }

    @Test
    public void testReadConfigMultipleFiles() throws Exception {
        File dir = createTempDir();
        ChangeConfigBuilder.create()
                .addTargetSdkChangeWithId(2, 1234L)
                .saveToFile(dir, "/libcore_platform_compat_config.xml");
        ChangeConfigBuilder.create()
                .addDisabledChangeWithId(1235L)
                .saveToFile(dir, "/frameworks_platform_compat_config.xml");
        mCompatConfig.initConfigFromLib(dir);

        ApplicationInfo appTargetSdk1 = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(1)
                .build();
        ApplicationInfo appTargetSdk3 = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(3)
                .build();
        ApplicationInfo appTargetSdk5 = ApplicationInfoBuilder.create()
                .withPackageName("com.some.package")
                .withTargetSdk(5)
                .build();

        assertThat(mCompatConfig.isChangeEnabled(1234L, appTargetSdk1)).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(1234L, appTargetSdk3)).isTrue();
        assertThat(mCompatConfig.isChangeEnabled(1235L, appTargetSdk5)).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(1236L, appTargetSdk1)).isTrue();
    }
}
