/*
 * Copyright (C) 2018 The Android Open Source Project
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
package com.android.tests.gating;

import static com.google.common.truth.Truth.assertThat;

import android.platformcompat.DummyApi;
import android.support.test.runner.AndroidJUnit4;

import libcore.junit.util.ToggleCompatChangeRule;
import libcore.junit.util.ToggleCompatChangeRule.ToggleCompatChange;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;


@RunWith(AndroidJUnit4.class)
public class GatingTest {
    @Rule
    public TestRule disableCompatChangeRule = new ToggleCompatChangeRule();

    @Test
    @ToggleCompatChange(disabled = { 666013L })
    public void testDummyGatingNegative() {
        assertThat(DummyApi.dummyFunc()).isEqualTo("B");
    }
    @Test
    @ToggleCompatChange(enabled = { 666013L })
    public void testDummyGatingPositive() {
        assertThat(DummyApi.dummyFunc()).isEqualTo("A");
    }
}
