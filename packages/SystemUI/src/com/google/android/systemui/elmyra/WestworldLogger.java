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

package com.google.android.systemui.elmyra;

import android.app.StatsManager;
import android.util.Log;
import android.util.StatsEvent;

import com.google.android.systemui.elmyra.proto.nano.ChassisProtos;
import com.google.android.systemui.elmyra.proto.nano.ElmyraAtoms;
import com.google.android.systemui.elmyra.proto.nano.SnapshotProtos;
import com.google.android.systemui.elmyra.sensors.GestureSensor;
import com.google.android.systemui.elmyra.sensors.config.GestureConfiguration;
import com.google.protobuf.nano.MessageNano;
import com.android.systemui.shared.system.SysUiStatsLog;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Westworld stats logger for gesture snapshot pulls. */
public final class WestworldLogger implements GestureSensor.Listener {

    public ChassisProtos.Chassis mChassis;
    public CountDownLatch mCountDownLatch;
    public GestureConfiguration mGestureConfiguration;
    public final Object mMutex = new Object();
    public SnapshotProtos.Snapshot mSnapshot;
    public SnapshotController mSnapshotController;
    public final StatsManager.StatsPullAtomCallback mWestworldCallback = this::onPullAtom;

    @Override
    public void onGestureDetected(GestureSensor.DetectionProperties detectionProperties) {
        SysUiStatsLog.write(174, 3);
    }

    @Override
    public void onGestureProgress(float progress, int stage) {
        SysUiStatsLog.write(176, (int) (progress * 100.0f));
        SysUiStatsLog.write(174, stage);
    }

    private int onPullAtom(int atomTag, List<StatsEvent> data) {
        Log.d("Elmyra/Logger", "Receiving pull request from statsd.");
        if (mSnapshotController == null) {
            Log.d("Elmyra/Logger", "Snapshot Controller is null, returning.");
            return 1;
        }
        synchronized (mMutex) {
            if (mCountDownLatch != null) {
                return 1;
            }
            mCountDownLatch = new CountDownLatch(1);
            SnapshotProtos.SnapshotHeader snapshotHeader = new SnapshotProtos.SnapshotHeader();
            snapshotHeader.gestureType = 4;
            snapshotHeader.identifier = 0L;
            mSnapshotController.mHandler.sendMessage(
                    mSnapshotController.mHandler.obtainMessage(1, snapshotHeader));
            try {
                long start = System.currentTimeMillis();
                mCountDownLatch.await(50L, TimeUnit.MILLISECONDS);
                Log.d(
                        "Elmyra/Logger",
                        "Snapshot took "
                                + (System.currentTimeMillis() - start)
                                + " milliseconds.");
            } catch (InterruptedException e) {
                Log.d("Elmyra/Logger", e.getMessage());
            }
            synchronized (mMutex) {
                if (mSnapshot != null && mChassis != null) {
                    ElmyraAtoms.ElmyraSnapshot atom = new ElmyraAtoms.ElmyraSnapshot();
                    mSnapshot.sensitivitySetting = mGestureConfiguration.getSensitivity();
                    atom.snapshot = mSnapshot;
                    atom.chassis = mChassis;
                    data.add(
                            StatsEvent.newBuilder()
                                    .setAtomId(atomTag)
                                    .writeByteArray(MessageNano.toByteArray(atom.snapshot))
                                    .writeByteArray(MessageNano.toByteArray(atom.chassis))
                                    .build());
                    mSnapshot = null;
                    mCountDownLatch = null;
                    return 0;
                }
                mCountDownLatch = null;
                return 1;
            }
        }
    }
}
