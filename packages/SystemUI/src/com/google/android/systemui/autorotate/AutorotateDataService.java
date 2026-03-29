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

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.provider.DeviceConfig;

import androidx.annotation.NonNull;

import com.android.internal.util.LatencyTracker;
import com.android.systemui.broadcast.BroadcastDispatcher;
import com.android.systemui.dagger.SysUISingleton;
import com.android.systemui.dagger.qualifiers.Main;
import com.android.systemui.util.DeviceConfigProxy;
import com.android.systemui.util.concurrency.DelayableExecutor;

import java.util.Set;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

/** Service that captures sensor data for autorotate logging. */
@SysUISingleton
public final class AutorotateDataService {
    private static final int SENSOR_CAPACITY = 600;
    private static final int SENSOR_TYPE_ROTATION = 27;
    private static final int SENSOR_TYPE_DEBUG = 65548;
    private static final int SENSOR_TYPE_PREINDICATION = 65553;
    private static final long SENSOR_READY_DELAY_MILLIS = 2300L;
    private static final String WINDOW_MANAGER_NAMESPACE = "window_manager";
    private static final String LOG_RAW_SENSOR_DATA = "log_raw_sensor_data";
    private static final String LOG_ROTATION_PREINDICATION = "log_rotation_preindication";

    private final BroadcastDispatcher mBroadcastDispatcher;
    private final DeviceConfigProxy mDeviceConfig;
    private final DeviceConfig.OnPropertiesChangedListener mDeviceConfigListener;
    private Sensor mDebugSensor;
    private int mLastPreIndication = -1;
    private final LatencyTracker mLatencyTracker;
    private final DelayableExecutor mMainExecutor;
    private Sensor mPreindicationSensor;
    private boolean mRawSensorLoggingEnabled;
    private boolean mRotationPreindicationEnabled;
    private final BroadcastReceiver mScreenEventBroadcastReceiver;
    private SensorData[] mSensorData = new SensorData[SENSOR_CAPACITY];
    private int mSensorDataIndex;
    private final DataLogger mSensorDataLogger;
    private final SensorListener mSensorListener;
    private final SensorManager mSensorManager;
    private boolean mStarted;
    private boolean mServiceRunning;

    @Inject
    public AutorotateDataService(
            @NonNull BroadcastDispatcher broadcastDispatcher,
            @NonNull DeviceConfigProxy deviceConfig,
            @Main @NonNull DelayableExecutor mainExecutor,
            @NonNull LatencyTracker latencyTracker,
            @NonNull SensorManager sensorManager,
            @NonNull DataLogger sensorDataLogger) {
        mBroadcastDispatcher = broadcastDispatcher;
        mDeviceConfig = deviceConfig;
        mMainExecutor = mainExecutor;
        mLatencyTracker = latencyTracker;
        mSensorManager = sensorManager;
        mSensorDataLogger = sensorDataLogger;

        mScreenEventBroadcastReceiver =
                new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context context, Intent intent) {
                        String action = intent.getAction();
                        if (Intent.ACTION_SCREEN_ON.equals(action)) {
                            registerRequiredSensors();
                        } else if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                            mSensorManager.unregisterListener(mSensorListener);
                            mSensorDataLogger.clearQueuedSensorData();
                            mLastPreIndication = -1;
                        }
                    }
                };
        mDeviceConfigListener =
                new DeviceConfig.OnPropertiesChangedListener() {
                    @Override
                    public void onPropertiesChanged(DeviceConfig.Properties properties) {
                        Set<String> keyset = properties.getKeyset();
                        if (keyset.contains(LOG_RAW_SENSOR_DATA)
                                || keyset.contains(LOG_ROTATION_PREINDICATION)) {
                            readFlagsToControlSensorLogging();
                        }
                    }
                };
        mSensorListener = new SensorListener();
    }

    public void start() {
        if (mStarted) {
            return;
        }
        mStarted = true;
        readFlagsToControlSensorLogging();
        mDeviceConfig.addOnPropertiesChangedListener(
                WINDOW_MANAGER_NAMESPACE, mMainExecutor, mDeviceConfigListener);
    }

    public void readFlagsToControlSensorLogging() {
        mRawSensorLoggingEnabled =
                mDeviceConfig.getBoolean(WINDOW_MANAGER_NAMESPACE, LOG_RAW_SENSOR_DATA, false);
        mRotationPreindicationEnabled =
                mDeviceConfig.getBoolean(
                        WINDOW_MANAGER_NAMESPACE, LOG_ROTATION_PREINDICATION, false);

        if (!mRawSensorLoggingEnabled && !mRotationPreindicationEnabled) {
            if (mServiceRunning) {
                mSensorDataLogger.unregisterPullAtomCallback();
                mBroadcastDispatcher.unregisterReceiver(mScreenEventBroadcastReceiver);
                mSensorManager.unregisterListener(mSensorListener);
                mSensorDataLogger.clearQueuedSensorData();
                mServiceRunning = false;
            }
            mSensorManager.unregisterListener(mSensorListener);
            mSensorDataLogger.clearQueuedSensorData();
            return;
        }

        if (!mServiceRunning) {
            mSensorDataLogger.registerPullAtomCallback();
            IntentFilter intentFilter = new IntentFilter(Intent.ACTION_SCREEN_ON);
            intentFilter.addAction(Intent.ACTION_SCREEN_OFF);
            mBroadcastDispatcher.registerReceiver(mScreenEventBroadcastReceiver, intentFilter);
            mServiceRunning = true;
        }
        registerRequiredSensors();

        if (!mRawSensorLoggingEnabled && mDebugSensor != null) {
            mSensorManager.unregisterListener(mSensorListener, mDebugSensor);
        }
        if (!mRotationPreindicationEnabled && mPreindicationSensor != null) {
            mSensorManager.unregisterListener(mSensorListener, mPreindicationSensor);
        }
    }

    public void registerRequiredSensors() {
        Sensor rotationSensor = mSensorManager.getDefaultSensor(SENSOR_TYPE_ROTATION);
        mSensorManager.registerListener(mSensorListener, rotationSensor, SensorManager.SENSOR_DELAY_GAME);

        if (mRawSensorLoggingEnabled) {
            mDebugSensor = mSensorManager.getDefaultSensor(SENSOR_TYPE_DEBUG);
            mSensorManager.registerListener(mSensorListener, mDebugSensor, SensorManager.SENSOR_DELAY_GAME);
        }

        if (mRotationPreindicationEnabled) {
            mPreindicationSensor =
                    mSensorManager.getDefaultSensor(SENSOR_TYPE_PREINDICATION);
            mSensorManager.registerListener(
                    mSensorListener, mPreindicationSensor, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    private final class SensorDataReadyRunnable implements Runnable {
        private final int mRotation;
        private final long mRotationTimestampMillis;

        SensorDataReadyRunnable(int rotation, long rotationTimestampMillis) {
            mRotation = rotation;
            mRotationTimestampMillis = rotationTimestampMillis;
        }

        @Override
        public void run() {
            mSensorDataLogger.enqueueSensorData(mSensorData, mRotation);
            mSensorDataLogger.logRotationEvent(
                    mRotationTimestampMillis, mRotation, 3 /* source */);
        }
    }

    private final class SensorListener implements SensorEventListener {
        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
        }

        @Override
        public void onSensorChanged(SensorEvent sensorEvent) {
            if (sensorEvent.sensor.getType() == SENSOR_TYPE_ROTATION) {
                int rotation = (int) sensorEvent.values[0];
                if (rotation < 0 || rotation > 3) {
                    return;
                }
                mSensorData = new SensorData[SENSOR_CAPACITY];
                mSensorDataIndex = 0;
                long rotationTimestampMillis = sensorEvent.timestamp / 1_000_000L;
                mMainExecutor.executeDelayed(
                        new SensorDataReadyRunnable(rotation, rotationTimestampMillis),
                        SENSOR_READY_DELAY_MILLIS,
                        TimeUnit.MILLISECONDS);
                if (mPreindicationSensor != null && rotation == mLastPreIndication) {
                    mLatencyTracker.onActionEnd(10);
                }
                return;
            }

            if (sensorEvent.sensor.getType() == SENSOR_TYPE_PREINDICATION) {
                if (mPreindicationSensor == null) {
                    return;
                }
                int preIndicationRotation = (int) sensorEvent.values[0];
                mLatencyTracker.onActionStart(10);
                mLastPreIndication = preIndicationRotation;
                long timestampMillis = sensorEvent.timestamp / 1_000_000L;
                mSensorDataLogger.logRotationEvent(
                        timestampMillis, preIndicationRotation, 1 /* source */);
                return;
            }

            if (sensorEvent.sensor.getType() != SENSOR_TYPE_DEBUG) {
                return;
            }

            int index = mSensorDataIndex;
            if (index >= SENSOR_CAPACITY) {
                mSensorDataIndex = 0;
                return;
            }

            SensorData sensorData = new SensorData();
            sensorData.mValueX = sensorEvent.values[0];
            sensorData.mValueY = sensorEvent.values[1];
            sensorData.mValueZ = sensorEvent.values[2];
            sensorData.mSensorIdentifier = (int) sensorEvent.values[3];
            sensorData.mTimestampMillis = sensorEvent.timestamp / 1_000_000L;
            mSensorData[index] = sensorData;
            mSensorDataIndex = index + 1;
        }
    }
}
