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

package com.google.android.systemui.elmyra.sensors;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Resources;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.util.TypedValue;

import com.android.internal.util.ConcurrentUtils;
import com.android.systemui.Dumpable;
import com.google.android.systemui.elmyra.SnapshotConfiguration;
import com.google.android.systemui.elmyra.SnapshotController;
import com.google.android.systemui.elmyra.SnapshotLogger;
import com.google.android.systemui.elmyra.WestworldLogger;
import com.google.android.systemui.elmyra.proto.nano.ChassisProtos;
import com.google.android.systemui.elmyra.proto.nano.SnapshotProtos;
import com.google.android.systemui.elmyra.sensors.config.GestureConfiguration;
import com.google.protobuf.nano.MessageNano;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Orchestrates Elmyra gesture progress, snapshots, and stats logging. */
public final class AssistGestureController implements Dumpable {

    public ChassisProtos.Chassis mChassis;
    public final SnapshotLogger mCompleteGestures;
    public final long mFalsePrimeWindow;
    public final GestureConfiguration mGestureConfiguration;
    public final long mGestureCooldownTime;
    public GestureSensor.Listener mGestureListener;
    public float mGestureProgress;
    public final GestureSensor mGestureSensor;
    public final SnapshotLogger mIncompleteGestures;
    public boolean mIsFalsePrimed;
    public long mLastDetectionTime;
    public final float mProgressAlpha;
    public final float mProgressReportThreshold;
    public final SnapshotController mSnapshotController;
    public final WestworldLogger mWestworldLogger;

    public final class OPAQueryReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (!"com.google.android.systemui.OPA_ELMYRA_QUERY_SUBMITTED".equals(intent.getAction())) {
                return;
            }
            if (!mCompleteGestures.mSnapshots.isEmpty()) {
                SnapshotLogger.Snapshot snapshot =
                        mCompleteGestures.mSnapshots.get(mCompleteGestures.mSnapshots.size() - 1);
                snapshot.mSnapshot.header.feedback = 1;
            }
            com.android.systemui.shared.system.SysUiStatsLog.write(175, 2);
        }
    }

    public AssistGestureController(
            Context context,
            GestureSensor gestureSensor,
            GestureConfiguration gestureConfiguration,
            SnapshotConfiguration snapshotConfiguration) {
        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction("com.google.android.systemui.OPA_ELMYRA_QUERY_SUBMITTED");
        context.registerReceiver(new OPAQueryReceiver(), intentFilter, Context.RECEIVER_EXPORTED);
        mGestureSensor = gestureSensor;
        mGestureConfiguration = gestureConfiguration;

        Resources resources = context.getResources();
        TypedValue typedValue = new TypedValue();
        mCompleteGestures =
                new SnapshotLogger(snapshotConfiguration != null ? snapshotConfiguration.mCompleteGestures : 0);
        mIncompleteGestures =
                new SnapshotLogger(
                        snapshotConfiguration != null ? snapshotConfiguration.mIncompleteGestures : 0);
        resources.getValue(com.android.wm.shell.R.dimen.elmyra_progress_alpha, typedValue, true);
        mProgressAlpha = typedValue.getFloat();
        resources.getValue(com.android.wm.shell.R.dimen.elmyra_progress_report_threshold, typedValue, true);
        mProgressReportThreshold = typedValue.getFloat();
        long gestureCooldownTime =
                resources.getInteger(com.android.wm.shell.R.integer.elmyra_gesture_cooldown_time);
        mGestureCooldownTime = gestureCooldownTime;
        mFalsePrimeWindow =
                gestureCooldownTime
                        + resources.getInteger(com.android.wm.shell.R.integer.elmyra_false_prime_window);

        if (snapshotConfiguration != null) {
            SnapshotController snapshotController =
                    new SnapshotController(snapshotConfiguration.mSnapshotDelayAfterGesture);
            mSnapshotController = snapshotController;
            if (gestureSensor instanceof CHREGestureSensor) {
                snapshotController.mSnapshotSensor = (CHREGestureSensor) gestureSensor;
            }
        } else {
            mSnapshotController = null;
        }

        WestworldLogger westworldLogger = new WestworldLogger();
        westworldLogger.mGestureConfiguration = gestureConfiguration;
        westworldLogger.mSnapshotController = mSnapshotController;
        mWestworldLogger = westworldLogger;

        android.app.StatsManager statsManager = (android.app.StatsManager) context.getSystemService("stats");
        if (statsManager == null) {
            Log.d("Elmyra/Logger", "Failed to get StatsManager");
        } else {
            try {
                statsManager.setPullAtomCallback(
                        150000, null, ConcurrentUtils.DIRECT_EXECUTOR, westworldLogger.mWestworldCallback);
            } catch (RuntimeException e) {
                Log.d("Elmyra/Logger", "Failed to register callback with StatsManager");
                e.printStackTrace();
            }
        }
    }

    @Override
    public void dump(PrintWriter printWriter, String[] args) {
        if (mChassis != null) {
            for (int i = 0; i < mChassis.sensors.length; i++) {
                printWriter.print("sensors {");
                printWriter.print("  source: " + mChassis.sensors[i].source);
                printWriter.print("  gain: " + mChassis.sensors[i].gain);
                printWriter.print("  sensitivity: " + mChassis.sensors[i].sensitivity);
                printWriter.print("}");
            }
            printWriter.println();
        }

        boolean googleServices = false;
        boolean proto = false;
        for (String arg : args) {
            if ("GoogleServices".equals(arg)) {
                googleServices = true;
            } else if ("proto".equals(arg)) {
                proto = true;
            }
        }

        if (googleServices && proto) {
            List<SnapshotLogger.Snapshot> complete = mCompleteGestures.mSnapshots;
            List<SnapshotLogger.Snapshot> incomplete = mIncompleteGestures.mSnapshots;
            if (!complete.isEmpty() || !incomplete.isEmpty()) {
                SnapshotProtos.Snapshots snapshots = new SnapshotProtos.Snapshots();
                snapshots.snapshots = new SnapshotProtos.Snapshot[complete.size() + incomplete.size()];
                int index = 0;
                for (SnapshotLogger.Snapshot snapshot : incomplete) {
                    snapshots.snapshots[index++] = snapshot.mSnapshot;
                }
                for (SnapshotLogger.Snapshot snapshot : complete) {
                    snapshots.snapshots[index++] = snapshot.mSnapshot;
                }
                long token = Binder.clearCallingIdentity();
                try {
                    printWriter.write(
                            Base64.getEncoder().encodeToString(MessageNano.toByteArray(snapshots)));
                    complete.clear();
                    incomplete.clear();
                } finally {
                    Binder.restoreCallingIdentity(token);
                }
            }
        } else {
            mCompleteGestures.dump(printWriter, args);
            mIncompleteGestures.dump(printWriter, args);
        }

        printWriter.println("user_sensitivity: " + mGestureConfiguration.getSensitivity());
    }

    public void onGestureDetected(GestureSensor.DetectionProperties detectionProperties) {
        long now = SystemClock.uptimeMillis();
        if (now - mLastDetectionTime < mGestureCooldownTime || mIsFalsePrimed) {
            return;
        }
        GestureSensor.Listener listener = mGestureListener;
        if (listener != null) {
            listener.onGestureDetected(detectionProperties);
        }
        if (mSnapshotController != null) {
            mSnapshotController.onGestureDetected(detectionProperties);
        }
        mWestworldLogger.onGestureDetected(detectionProperties);
        mLastDetectionTime = now;
    }

    public void onGestureProgress(float progress) {
        if (progress == 0.0f) {
            mGestureProgress = 0.0f;
            mIsFalsePrimed = false;
        } else {
            mGestureProgress = ((1.0f - mProgressAlpha) * mGestureProgress) + (mProgressAlpha * progress);
        }

        long elapsed = SystemClock.uptimeMillis() - mLastDetectionTime;
        if (elapsed < mGestureCooldownTime || mIsFalsePrimed) {
            return;
        }
        if (elapsed < mFalsePrimeWindow && progress == 1.0f) {
            mIsFalsePrimed = true;
            return;
        }

        GestureSensor.Listener listener = mGestureListener;
        if (mGestureProgress < mProgressReportThreshold) {
            if (listener != null) {
                listener.onGestureProgress(0.0f, 0);
            }
            if (mSnapshotController != null) {
                mSnapshotController.onGestureProgress(0.0f, 0);
            }
            mWestworldLogger.onGestureProgress(0.0f, 0);
            return;
        }

        float reportedProgress =
                (mGestureProgress - mProgressReportThreshold) / (1.0f - mProgressReportThreshold);
        int stage = progress == 1.0f ? 2 : 1;
        if (listener != null) {
            listener.onGestureProgress(reportedProgress, stage);
        }
        if (mSnapshotController != null) {
            mSnapshotController.onGestureProgress(reportedProgress, stage);
        }
        mWestworldLogger.onGestureProgress(reportedProgress, stage);
    }

    public void onSnapshotReceived(SnapshotProtos.Snapshot snapshot) {
        int gestureType = snapshot.header.gestureType;
        if (gestureType == 4) {
            synchronized (mWestworldLogger.mMutex) {
                mWestworldLogger.mSnapshot = snapshot;
                if (mWestworldLogger.mCountDownLatch != null) {
                    mWestworldLogger.mCountDownLatch.countDown();
                }
            }
            return;
        }

        if (gestureType == 1) {
            mCompleteGestures.addSnapshot(snapshot, System.currentTimeMillis());
        } else {
            mIncompleteGestures.addSnapshot(snapshot, System.currentTimeMillis());
        }
    }
}
