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

package com.android.wm.shell;

import static android.app.WindowConfiguration.ACTIVITY_TYPE_DREAM;
import static android.app.WindowConfiguration.ACTIVITY_TYPE_HOME;
import static android.app.WindowConfiguration.ACTIVITY_TYPE_RECENTS;

import android.app.ActivityManager.RunningTaskInfo;
import android.annotation.NonNull;
import android.util.ArraySet;
import android.util.IntArray;
import android.util.Slog;
import android.util.SparseArray;

import com.android.wm.shell.common.ShellExecutor;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Arrays;

/** Maintains WMShell's stable view of visible leaf application tasks. */
final class ForegroundTaskRepository {
    private static final String TAG = "WMShellForegroundTaskCount";
    private static final long RECOMPUTE_DEBOUNCE_MS = 750;

    interface Listener {
        void onForegroundTasksChanged(int displayId, @NonNull int[] taskIds);
    }

    private final ShellExecutor mMainExecutor;
    private final SparseArray<RunningTaskInfo> mTasks = new SparseArray<>();
    private final SparseArray<int[]> mLastTaskIdsByDisplay = new SparseArray<>();
    private final ArrayList<Listener> mListeners = new ArrayList<>();

    private boolean mRecomputeScheduled;
    private String mLastReason = "initial";
    private int mRecomputeCount;
    private int mDispatchCount;
    private final Runnable mRecomputeRunnable = () -> {
        mRecomputeScheduled = false;
        recomputeAndDispatch();
    };

    ForegroundTaskRepository(ShellExecutor mainExecutor) {
        mMainExecutor = mainExecutor;
    }

    void registerListener(@NonNull Listener listener) {
        mMainExecutor.execute(() -> {
            if (!mListeners.contains(listener)) {
                mListeners.add(listener);
            }
            dispatchSnapshot(listener, copySnapshot(mLastTaskIdsByDisplay));
            scheduleRecompute("listenerRegistered");
        });
    }

    void unregisterListener(@NonNull Listener listener) {
        mMainExecutor.execute(() -> mListeners.remove(listener));
    }

    void onTaskAppeared(@NonNull RunningTaskInfo taskInfo) {
        mTasks.put(taskInfo.taskId, taskInfo);
        scheduleRecompute("taskAppeared");
    }

    void onTaskInfoChanged(@NonNull RunningTaskInfo taskInfo) {
        mTasks.put(taskInfo.taskId, taskInfo);
        scheduleRecompute("taskInfoChanged");
    }

    void onTaskVanished(int taskId) {
        mTasks.remove(taskId);
        scheduleRecompute("taskVanished");
    }

    private void scheduleRecompute(String reason) {
        mLastReason = reason;
        if (mRecomputeScheduled) {
            mMainExecutor.removeCallbacks(mRecomputeRunnable);
        }
        mRecomputeScheduled = true;
        mMainExecutor.executeDelayed(mRecomputeRunnable, RECOMPUTE_DEBOUNCE_MS);
    }

    private void recomputeAndDispatch() {
        final SparseArray<IntArray> taskIdsByDisplay = new SparseArray<>();
        final ArraySet<Integer> parentTaskIds = new ArraySet<>();
        for (int i = 0; i < mTasks.size(); i++) {
            final RunningTaskInfo taskInfo = mTasks.valueAt(i);
            if (taskIdsByDisplay.indexOfKey(taskInfo.displayId) < 0) {
                taskIdsByDisplay.put(taskInfo.displayId, new IntArray());
            }
            if (taskInfo.hasParentTask()) {
                parentTaskIds.add(taskInfo.parentTaskId);
            }
        }

        for (int i = 0; i < mTasks.size(); i++) {
            final RunningTaskInfo taskInfo = mTasks.valueAt(i);
            final int activityType = taskInfo.getActivityType();
            if (!taskInfo.isRunning || !taskInfo.isVisible || taskInfo.topActivity == null
                    || parentTaskIds.contains(taskInfo.taskId)
                    || activityType == ACTIVITY_TYPE_HOME
                    || activityType == ACTIVITY_TYPE_RECENTS
                    || activityType == ACTIVITY_TYPE_DREAM) {
                continue;
            }
            taskIdsByDisplay.get(taskInfo.displayId).add(taskInfo.taskId);
        }

        final SparseArray<int[]> newSnapshot = new SparseArray<>(taskIdsByDisplay.size());
        for (int i = 0; i < taskIdsByDisplay.size(); i++) {
            final int[] taskIds = taskIdsByDisplay.valueAt(i).toArray();
            Arrays.sort(taskIds);
            newSnapshot.put(taskIdsByDisplay.keyAt(i), taskIds);
        }

        mRecomputeCount++;
        if (snapshotsEqual(mLastTaskIdsByDisplay, newSnapshot)) return;

        final SparseArray<int[]> oldSnapshot = copySnapshot(mLastTaskIdsByDisplay);
        replaceSnapshot(mLastTaskIdsByDisplay, newSnapshot);
        mDispatchCount++;
        Slog.i(TAG, "changed reason=" + mLastReason + " old=" + snapshotToString(oldSnapshot)
                + " new=" + snapshotToString(newSnapshot));
        for (int i = 0; i < mListeners.size(); i++) {
            dispatchDiff(mListeners.get(i), oldSnapshot, newSnapshot);
        }
    }

    private static void dispatchDiff(Listener listener, SparseArray<int[]> oldSnapshot,
            SparseArray<int[]> newSnapshot) {
        for (int i = 0; i < oldSnapshot.size(); i++) {
            final int displayId = oldSnapshot.keyAt(i);
            if (newSnapshot.indexOfKey(displayId) < 0) {
                listener.onForegroundTasksChanged(displayId, new int[0]);
            }
        }
        for (int i = 0; i < newSnapshot.size(); i++) {
            final int displayId = newSnapshot.keyAt(i);
            final int[] oldIds = oldSnapshot.get(displayId);
            final int[] newIds = newSnapshot.valueAt(i);
            if (!Arrays.equals(oldIds, newIds)) {
                listener.onForegroundTasksChanged(displayId, Arrays.copyOf(newIds, newIds.length));
            }
        }
    }

    private static void dispatchSnapshot(Listener listener, SparseArray<int[]> snapshot) {
        for (int i = 0; i < snapshot.size(); i++) {
            final int[] ids = snapshot.valueAt(i);
            listener.onForegroundTasksChanged(snapshot.keyAt(i), Arrays.copyOf(ids, ids.length));
        }
    }

    private static boolean snapshotsEqual(SparseArray<int[]> first, SparseArray<int[]> second) {
        if (first.size() != second.size()) return false;
        for (int i = 0; i < first.size(); i++) {
            if (!Arrays.equals(first.valueAt(i), second.get(first.keyAt(i)))) return false;
        }
        return true;
    }

    private static SparseArray<int[]> copySnapshot(SparseArray<int[]> source) {
        final SparseArray<int[]> copy = new SparseArray<>(source.size());
        for (int i = 0; i < source.size(); i++) {
            final int[] ids = source.valueAt(i);
            copy.put(source.keyAt(i), Arrays.copyOf(ids, ids.length));
        }
        return copy;
    }

    private static void replaceSnapshot(SparseArray<int[]> destination,
            SparseArray<int[]> source) {
        destination.clear();
        for (int i = 0; i < source.size(); i++) {
            destination.put(source.keyAt(i), source.valueAt(i));
        }
    }

    private static String snapshotToString(SparseArray<int[]> snapshot) {
        final StringBuilder builder = new StringBuilder("{");
        for (int i = 0; i < snapshot.size(); i++) {
            if (i > 0) builder.append(", ");
            builder.append(snapshot.keyAt(i)).append('=').append(Arrays.toString(
                    snapshot.valueAt(i)));
        }
        return builder.append('}').toString();
    }

    void dump(PrintWriter pw, String prefix) {
        pw.println(prefix + TAG + ':');
        pw.println(prefix + "  trackedTasks=" + mTasks.size()
                + " listeners=" + mListeners.size()
                + " scheduled=" + mRecomputeScheduled
                + " recomputeCount=" + mRecomputeCount
                + " dispatchCount=" + mDispatchCount
                + " lastReason=" + mLastReason);
        pw.println(prefix + "  snapshot=" + snapshotToString(mLastTaskIdsByDisplay));
    }
}
