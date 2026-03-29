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

package com.google.android.systemui.autorotate;

import android.app.StatsManager;
import android.util.Log;
import android.util.Pair;
import android.util.StatsEvent;

import androidx.annotation.Nullable;

import com.android.internal.util.ConcurrentUtils;
import com.android.internal.util.FrameworkStatsLog;
import com.android.systemui.dagger.SysUISingleton;
import com.google.android.systemui.autorotate.proto.nano.AutorotateProto;
import com.google.protobuf.nano.MessageNano;

import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

import javax.inject.Inject;

/** Stats logger for autorotate sensor snapshots. */
@SysUISingleton
public final class DataLogger {
    private static final String TAG = "Autorotate-DataLogger";
    private static final long SENSOR_DATA_STALE_TIMEOUT_NANOS = 5_000_000_000L;
    private static final int STATS_ATOM_ID = 10097;
    private final Queue<Pair<SensorData[], Integer>> mDataQueue = new LinkedList<>();
    private final StatsManager.StatsPullAtomCallback mStatsPullAtomCallback =
            new StatsPullAtomCallbackImpl();
    @Nullable private final StatsManager mStatsManager;
    private long mLastPullTimeNanos;

    @Inject
    public DataLogger(@Nullable StatsManager statsManager) {
        mStatsManager = statsManager;
    }

    public void clearQueuedSensorData() {
        mDataQueue.clear();
    }

    public void enqueueSensorData(SensorData[] sensorData, int rotation) {
        if (sensorData == null || sensorData.length == 0 || sensorData[0] == null) {
            return;
        }
        if (android.os.SystemClock.elapsedRealtimeNanos() - mLastPullTimeNanos
                > SENSOR_DATA_STALE_TIMEOUT_NANOS) {
            mDataQueue.clear();
        }
        mDataQueue.add(Pair.create(sensorData, Integer.valueOf(rotation)));
    }

    public void logRotationEvent(long timestampMillis, int rotation, int source) {
        FrameworkStatsLog.write(STATS_ATOM_ID, timestampMillis, toStatsRotation(rotation), source);
    }

    public void registerPullAtomCallback() {
        if (mStatsManager == null) {
            return;
        }
        mStatsManager.setPullAtomCallback(
                STATS_ATOM_ID,
                null,
                ConcurrentUtils.DIRECT_EXECUTOR,
                mStatsPullAtomCallback);
        Log.d(TAG, "Registered to statsd for pull");
    }

    public void unregisterPullAtomCallback() {
        if (mStatsManager == null) {
            return;
        }
        mStatsManager.clearPullAtomCallback(STATS_ATOM_ID);
    }

    private static int toStatsRotation(int rotation) {
        if (rotation == 0) {
            return 1;
        } else if (rotation == 1) {
            return 2;
        } else if (rotation == 2) {
            return 3;
        } else if (rotation == 3) {
            return 4;
        }
        return 0;
    }

    private final class StatsPullAtomCallbackImpl implements StatsManager.StatsPullAtomCallback {
        @Override
        public int onPullAtom(int atomTag, List<StatsEvent> data) {
            if (atomTag != STATS_ATOM_ID) {
                Log.d(TAG, "Unknown tagId: " + atomTag);
                return StatsManager.PULL_SKIP;
            }

            Log.d(TAG, "Received pull request from statsd.");
            mLastPullTimeNanos = android.os.SystemClock.elapsedRealtimeNanos();

            Pair<SensorData[], Integer> pair = mDataQueue.poll();
            if (pair == null) {
                return StatsManager.PULL_SKIP;
            }

            SensorData[] sensorDataArray = pair.first;
            int rotation = pair.second.intValue();
            if (sensorDataArray == null || sensorDataArray.length == 0 || sensorDataArray[0] == null) {
                return StatsManager.PULL_SKIP;
            }

            int sampleCount = 0;
            while (sampleCount < sensorDataArray.length && sensorDataArray[sampleCount] != null) {
                sampleCount++;
            }
            if (sampleCount == 0) {
                return StatsManager.PULL_SKIP;
            }

            AutorotateProto.DeviceRotatedSensorData autorotateProto =
                    new AutorotateProto.DeviceRotatedSensorData();
            AutorotateProto.DeviceRotatedSensorHeader header =
                    new AutorotateProto.DeviceRotatedSensorHeader();
            header.timestampBase = sensorDataArray[0].mTimestampMillis;
            autorotateProto.header = header;

            AutorotateProto.DeviceRotatedSensorSample[] samples =
                    new AutorotateProto.DeviceRotatedSensorSample[sampleCount];
            for (int i = 0; i < sampleCount; i++) {
                SensorData sensorData = sensorDataArray[i];
                AutorotateProto.DeviceRotatedSensorSample sample =
                        new AutorotateProto.DeviceRotatedSensorSample();
                sample.timestampOffset = (int) (sensorData.mTimestampMillis - header.timestampBase);
                int sensorType = sensorData.mSensorIdentifier;
                if (sensorType == 4) {
                    sensorType = 2;
                }
                sample.sensorType = sensorType;
                sample.xValue = sensorData.mValueX;
                sample.yValue = sensorData.mValueY;
                sample.zValue = sensorData.mValueZ;
                samples[i] = sample;
            }

            autorotateProto.sample = samples;
            byte[] byteArray = MessageNano.toByteArray(autorotateProto);
            data.add(
                    FrameworkStatsLog.buildStatsEvent(
                            STATS_ATOM_ID, byteArray, toStatsRotation(rotation)));
            return StatsManager.PULL_SUCCESS;
        }
    }
}
