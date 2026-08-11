/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.server.concurrent;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.os.Binder;
import android.platform.test.annotations.Presubmit;

import androidx.test.filters.SmallTest;
import androidx.test.runner.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Unit tests for {@link SystemServerExecutors}.
 *
 * Build & Run:
 * atest FrameworksServicesTests:SystemServerExecutorsTest
 */
@SmallTest
@Presubmit
@RunWith(AndroidJUnit4.class)
public class SystemServerExecutorsTest {

    private static final long TIMEOUT_MS = 5000;

    @Test
    public void testExecutorsNotNull() {
        assertNotNull(SystemServerExecutors.lightweight());
        assertNotNull(SystemServerExecutors.background());
        assertNotNull(SystemServerExecutors.blocking());
        assertNotNull(SystemServerExecutors.sequential(SystemServerExecutors.lightweight()));
    }

    @Test
    public void testSequentialNullParentThrows() {
        try {
            SystemServerExecutors.sequential(null);
            fail("Expected NullPointerException for null parent pool");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    @Test
    public void testExecuteNullRunnableThrows() {
        try {
            SystemServerExecutors.lightweight().execute(null);
            fail("Expected NullPointerException for null command");
        } catch (NullPointerException expected) {
            // expected
        }
    }

    @Test
    public void testLightweightExecution() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> threadName = new AtomicReference<>();

        SystemServerExecutors.lightweight().execute(() -> {
            threadName.set(Thread.currentThread().getName());
            latch.countDown();
        });

        assertTrue(latch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertNotNull(threadName.get());
        assertTrue(threadName.get().contains("SystemServerExecutors-lightweight"));
    }

    @Test
    public void testBackgroundExecution() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> threadName = new AtomicReference<>();

        SystemServerExecutors.background().execute(() -> {
            threadName.set(Thread.currentThread().getName());
            latch.countDown();
        });

        assertTrue(latch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertNotNull(threadName.get());
        assertTrue(threadName.get().contains("SystemServerExecutors-background"));
    }

    @Test
    public void testBlockingExecution() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> threadName = new AtomicReference<>();

        SystemServerExecutors.blocking().execute(() -> {
            threadName.set(Thread.currentThread().getName());
            latch.countDown();
        });

        assertTrue(latch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertNotNull(threadName.get());
        assertTrue(threadName.get().contains("SystemServerExecutors-blocking"));
    }

    @Test
    public void testSequentialExecutionOrdering() throws Exception {
        Executor sequential = SystemServerExecutors.sequential(SystemServerExecutors.lightweight());
        List<Integer> executionOrder = Collections.synchronizedList(new ArrayList<>());
        int numTasks = 10;
        CountDownLatch latch = new CountDownLatch(numTasks);

        for (int i = 0; i < numTasks; i++) {
            final int index = i;
            sequential.execute(() -> {
                try {
                    Thread.sleep(5);
                } catch (InterruptedException ignored) {
                }
                executionOrder.add(index);
                latch.countDown();
            });
        }

        assertTrue(latch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertEquals(numTasks, executionOrder.size());
        for (int i = 0; i < numTasks; i++) {
            assertEquals(Integer.valueOf(i), executionOrder.get(i));
        }
    }

    @Test
    public void testWorkSourceUidPropagation() throws Exception {
        int testUid = 12345;
        long token = Binder.setCallingWorkSourceUid(testUid);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger capturedUid = new AtomicInteger(-1);

        try {
            SystemServerExecutors.lightweight().execute(() -> {
                capturedUid.set(Binder.getCallingWorkSourceUid());
                latch.countDown();
            });
        } finally {
            Binder.restoreCallingWorkSource(token);
        }

        assertTrue(latch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertEquals(testUid, capturedUid.get());
    }

    @Test
    public void testTaskExceptionDoesNotBreakSequentialExecutor() throws Exception {
        Executor sequential = SystemServerExecutors.sequential(SystemServerExecutors.lightweight());
        CountDownLatch latch = new CountDownLatch(2);
        AtomicInteger successCount = new AtomicInteger(0);

        sequential.execute(() -> {
            latch.countDown();
            throw new RuntimeException("Test exception in task 1");
        });

        sequential.execute(() -> {
            successCount.incrementAndGet();
            latch.countDown();
        });

        assertTrue(latch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertEquals(1, successCount.get());
    }

    @Test
    public void testBinderCallingIdentityPropagation() throws Exception {
        long testIdentity = Binder.clearCallingIdentity();
        Binder.restoreCallingIdentity(testIdentity);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicLong capturedIdentity = new AtomicLong(-1);

        SystemServerExecutors.lightweight().execute(() -> {
            capturedIdentity.set(Binder.clearCallingIdentity());
            Binder.restoreCallingIdentity(capturedIdentity.get());
            latch.countDown();
        });

        assertTrue(latch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertEquals(testIdentity, capturedIdentity.get());
    }

    @Test
    public void testBlockingMultipleConcurrentTasks() throws Exception {
        int count = 5;
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(count);
        AtomicInteger activeThreads = new AtomicInteger(0);
        AtomicInteger maxConcurrent = new AtomicInteger(0);

        for (int i = 0; i < count; i++) {
            SystemServerExecutors.blocking().execute(() -> {
                try {
                    startLatch.await();
                    int current = activeThreads.incrementAndGet();
                    maxConcurrent.updateAndGet(max -> Math.max(max, current));
                    Thread.sleep(10);
                    activeThreads.decrementAndGet();
                } catch (InterruptedException ignored) {
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        assertTrue(doneLatch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertTrue("Expected multiple concurrent threads in blocking pool, got: " + maxConcurrent.get(),
                maxConcurrent.get() > 1);
    }

    @Test
    public void testDispatcherCreationAndExecution() throws Exception {
        SystemServerExecutors.Dispatcher dispatcher =
                SystemServerExecutors.Dispatcher.createBackground("TestLegacyThread");
        assertNotNull(dispatcher);
        assertNotNull(dispatcher.getRegistrationHandler());
        assertNotNull(dispatcher.getRegistrationLooper());

        CountDownLatch latch = new CountDownLatch(1);
        dispatcher.execute(latch::countDown);
        assertTrue(latch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS));
    }
}
