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

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import android.content.pm.ApplicationInfo;

import androidx.test.runner.AndroidJUnit4;

import com.android.compat.annotation.Change;
import com.android.compat.annotation.XmlWriter;
import com.android.internal.compat.IOverrideValidator;
import com.android.server.compat.ApplicationBuilder;
import com.android.server.compat.ChangeConfigBuilder;
import com.android.server.compat.OverridesBuilder;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.UUID;

@RunWith(AndroidJUnit4.class)
public class CompatConfigTest {

    @Mock
    private IOverrideValidator ALWAYS_VALID;
    @Mock
    private IOverrideValidator ALWAYS_INVALID;
    private CompatConfig mCompatConfig;
    // TODO: Remove usage of this and use ApplicationBuilder instead
    private ApplicationInfo makeAppInfo(String pName, int targetSdkVersion) {
        ApplicationInfo ai = new ApplicationInfo();
        ai.packageName = pName;
        ai.targetSdkVersion = targetSdkVersion;
        return ai;
    }

    //TODO: move both methods below into ChangeConfigBuilder
    private File createTempDir() {
        String base = System.getProperty("java.io.tmpdir");
        File dir = new File(base, UUID.randomUUID().toString());
        assertThat(dir.mkdirs()).isTrue();
        return dir;
    }

    private void writeChangesToFile(Change[] changes, File f) {
        XmlWriter writer = new XmlWriter();
        for (Change change : changes) {
            writer.addChange(change);
        }
        try {
            f.createNewFile();
            writer.write(new FileOutputStream(f));
        } catch (IOException e) {
            throw new RuntimeException(
                    "Encountered an error while writing compat config file", e);
        }
    }

    @Before
    public void setUp() throws Exception {
        MockitoAnnotations.initMocks(this);
        when(ALWAYS_VALID.allowOverride(anyLong(), anyString())).thenReturn(true);
        when(ALWAYS_INVALID.allowOverride(anyLong(), anyString())).thenReturn(false);
        mCompatConfig = new CompatConfig();
    }

    @Test
    public void testUnknownChangeEnabled() {
        assertThat(mCompatConfig.isChangeEnabled(1234L, makeAppInfo("com.some.package", 1))).isTrue();
    }

    @Test
    public void testDisabledChangeDisabled() {
        final long CHANGE_ID = 1234L;
        ChangeConfigBuilder.create()
            .disabledChangeWithId(CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName("com.some.package")
            .toApplicationInfo();

        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isFalse();
    }

    @Test
    public void testTargetSdkChangeDisabled() {
        final long CHANGE_ID = 1234L;
        final int TARGET_SDK = 2;
        ChangeConfigBuilder.create()
            .targetSdkChangeWithId(TARGET_SDK, CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName("com.some.package")
            .withTargetSdk(TARGET_SDK)
            .toApplicationInfo();

        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isFalse();
    }

    @Test
    public void testTargetSdkChangeEnabled() {
        final long CHANGE_ID = 1234L;
        final int TARGET_SDK = 2;
        final int TARGET_SDK_HIGHER = 3;
        ChangeConfigBuilder.create()
            .targetSdkChangeWithId(TARGET_SDK, CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName("com.some.package")
            .withTargetSdk(TARGET_SDK_HIGHER)
            .toApplicationInfo();

        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isTrue();
    }

    @Test
    public void testDisabledOverrideTargetSdkChange() {
        final long CHANGE_ID = 1234L;
        final int TARGET_SDK = 2;
        final int TARGET_SDK_HIGHER = 3;
        ChangeConfigBuilder.create()
            .targetSdkDisabledChangeWithId(TARGET_SDK, CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName("com.some.package")
            .withTargetSdk(TARGET_SDK_HIGHER)
            .toApplicationInfo();

        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isFalse();
    }

    @Test
    public void testGetDisabledChanges() {
        final long DISABLED_CHANGE_ID = 1234L;
        final long OTHER_CHANGE_ID = 2345L;
        ChangeConfigBuilder.create()
            .disabledChangeWithId(DISABLED_CHANGE_ID)
            .enabledChangeWithId(OTHER_CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName("com.some.package")
            .withTargetSdk(2)
            .toApplicationInfo();

        assertThat(mCompatConfig.getDisabledChanges(app)).asList().containsExactly(DISABLED_CHANGE_ID);
    }

    @Test
    public void testGetDisabledChangesSorted() {
        final long HIGHEST_CHANGE_ID = 1234L;
        final long MIDDLE_CHANGE_ID = 123L;
        final long LOWEST_CHANGE_ID = 12L;
        ChangeConfigBuilder.create()
            .disabledChangeWithId(HIGHEST_CHANGE_ID)
            .disabledChangeWithId(MIDDLE_CHANGE_ID)
            .disabledChangeWithId(LOWEST_CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName("com.some.package")
            .withTargetSdk(2)
            .toApplicationInfo();
        
        assertThat(mCompatConfig.getDisabledChanges(app)).asList()
            .containsExactly(LOWEST_CHANGE_ID, MIDDLE_CHANGE_ID, HIGHEST_CHANGE_ID);
    }

    @Test
    public void testPackageOverrideEnabled() {
        final long CHANGE_ID = 1234L;
        final String APP_PACKAGE = "com.some.package";
        final String OTHER_APP_PACKAGE = "com.other.package";
        ChangeConfigBuilder.create()
            .disabledChangeWithId(CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName(APP_PACKAGE)
            .withTargetSdk(2)
            .toApplicationInfo();
        ApplicationInfo otherApp = ApplicationBuilder.create()
            .withPackageName(OTHER_APP_PACKAGE)
            .withTargetSdk(2)
            .toApplicationInfo();
        OverridesBuilder.create()
            .enable(CHANGE_ID)
            .toPackage(APP_PACKAGE)
            .override(mCompatConfig, ALWAYS_VALID);

        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isTrue();
        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, otherApp)).isFalse();
    }

    @Test
    public void testPackageOverrideDisabled() {
        final long CHANGE_ID = 1234L;
        final String APP_PACKAGE = "com.some.package";
        final String OTHER_APP_PACKAGE = "com.other.package";
        ChangeConfigBuilder.create()
            .enabledChangeWithId(CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName(APP_PACKAGE)
            .toApplicationInfo();
        ApplicationInfo otherApp = ApplicationBuilder.create()
            .withPackageName(OTHER_APP_PACKAGE)
            .toApplicationInfo();
        OverridesBuilder.create()
            .disable(CHANGE_ID)
            .toPackage(APP_PACKAGE)
            .override(mCompatConfig, ALWAYS_VALID);
        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, otherApp)).isTrue();
    }

    @Test
    public void testPackageOverrideUnknownPackage() {
        final long CHANGE_ID = 1234L;
        final String APP_PACKAGE = "com.some.package";
        final String OTHER_APP_PACKAGE = "com.other.package";
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName(APP_PACKAGE)
            .withTargetSdk(2)
            .toApplicationInfo();
        ApplicationInfo otherApp = ApplicationBuilder.create()
            .withPackageName(OTHER_APP_PACKAGE)
            .withTargetSdk(2)
            .toApplicationInfo();
        OverridesBuilder.create()
            .disable(CHANGE_ID)
            .toPackage(APP_PACKAGE)
            .override(mCompatConfig, ALWAYS_VALID);

        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, otherApp)).isTrue();
    }

    @Test
    public void testPreventAddOverride() {
        final long CHANGE_ID = 1234L;
        ChangeConfigBuilder.create()
            .disabledChangeWithId(CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName("com.some.package")
            .toApplicationInfo();
        OverridesBuilder.create()
            .enable(CHANGE_ID)
            .toPackage("com.some.package")
            .override(mCompatConfig, ALWAYS_INVALID);

        assertThat(mCompatConfig.isChangeEnabled(1234L, app)).isFalse();
    }

    @Test
    public void testPreventRemoveOverride() {
        final long CHANGE_ID = 1234L;
        final String PACKAGE_NAME = "com.some.package";
        ChangeConfigBuilder.create()
            .disabledChangeWithId(CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName(PACKAGE_NAME)
            .toApplicationInfo();
        OverridesBuilder.create()
            .enable(CHANGE_ID)
            .toPackage(PACKAGE_NAME)
            .override(mCompatConfig, ALWAYS_VALID);
        // Validator allows turning on the change.
        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isTrue();
        // Try to turn off change, but validator prevents it
        mCompatConfig.removeOverride(CHANGE_ID, PACKAGE_NAME, ALWAYS_INVALID); 
        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isTrue();
    }

    @Test
    public void testPackageOverrideUnknownChange() {
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName("com.some.package")
            .withTargetSdk(1)
            .toApplicationInfo();
        assertThat(mCompatConfig.isChangeEnabled(1234L, app)).isTrue();
    }

    @Test
    public void testRemovePackageOverride() {
        final long CHANGE_ID = 1234L;
        final String PACKAGE_NAME = "com.some.package";
        ChangeConfigBuilder.create()
            .enabledChangeWithId(CHANGE_ID)
            .addAll(mCompatConfig);
        ApplicationInfo app = ApplicationBuilder.create()
            .withPackageName(PACKAGE_NAME)
            .toApplicationInfo();
     
        assertThat(mCompatConfig.addOverride(CHANGE_ID, PACKAGE_NAME, false, ALWAYS_VALID))
            .isTrue();
        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isFalse();

        mCompatConfig.removeOverride(CHANGE_ID, PACKAGE_NAME, ALWAYS_VALID);
        assertThat(mCompatConfig.isChangeEnabled(CHANGE_ID, app)).isTrue();
    }

    @Test
    public void testLookupChangeId() {
        final long CHANGE_ID = 1234L;
        final String CHANGE_NAME = "MY_CHANGE";
        final long OTHER_CHANGE_ID = 2345L;
        final String OTHER_CHANGE_NAME = "MY_CHANGE";
        ChangeConfigBuilder.create()
            .enabledChangeWithIdAndName(CHANGE_ID, CHANGE_NAME)
            .enabledChangeWithIdAndName(OTHER_CHANGE_ID, OTHER_CHANGE_NAME)
            .addAll(mCompatConfig);

        assertThat(mCompatConfig.lookupChangeId(CHANGE_NAME)).isEqualTo(CHANGE_ID);
    }

    @Test
    public void testLookupChangeIdNotPresent() {
        assertThat(mCompatConfig.lookupChangeId("MY_CHANGE")).isEqualTo(-1L);
    }

    @Test
    public void testReadConfig() {
        Change[] changes = {new Change(1234L, "MY_CHANGE1", false, 2), new Change(1235L,
                "MY_CHANGE2", true, null), new Change(1236L, "MY_CHANGE3", false, null)};

        File dir = createTempDir();
        writeChangesToFile(changes, new File(dir.getPath() + "/platform_compat_config.xml"));

        mCompatConfig.initConfigFromLib(dir);

        assertThat(mCompatConfig.isChangeEnabled(1234L, makeAppInfo("com.some.package", 1))).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(1234L, makeAppInfo("com.some.package", 3))).isTrue();
        assertThat(mCompatConfig.isChangeEnabled(1235L, makeAppInfo("com.some.package", 5))).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(1236L, makeAppInfo("com.some.package", 1))).isTrue();
    }

    @Test
    public void testReadConfigMultipleFiles() {
        Change[] changes1 = {new Change(1234L, "MY_CHANGE1", false, 2)};
        Change[] changes2 = {new Change(1235L, "MY_CHANGE2", true, null), new Change(1236L,
                "MY_CHANGE3", false, null)};

        File dir = createTempDir();
        writeChangesToFile(changes1,
                new File(dir.getPath() + "/libcore_platform_compat_config.xml"));
        writeChangesToFile(changes2,
                new File(dir.getPath() + "/frameworks_platform_compat_config.xml"));


        mCompatConfig.initConfigFromLib(dir);

        assertThat(mCompatConfig.isChangeEnabled(1234L, makeAppInfo("com.some.package", 1))).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(1234L, makeAppInfo("com.some.package", 3))).isTrue();
        assertThat(mCompatConfig.isChangeEnabled(1235L, makeAppInfo("com.some.package", 5))).isFalse();
        assertThat(mCompatConfig.isChangeEnabled(1236L, makeAppInfo("com.some.package", 1))).isTrue();
    }
}
