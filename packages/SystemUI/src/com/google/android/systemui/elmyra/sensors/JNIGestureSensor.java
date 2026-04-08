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

import android.content.Context;
import android.provider.Settings;
import android.util.Log;

import com.android.keyguard.KeyguardUpdateMonitor;
import com.android.keyguard.KeyguardUpdateMonitorCallback;
import com.android.systemui.res.R;
import com.google.android.systemui.elmyra.SnapshotConfiguration;
import com.google.android.systemui.elmyra.sensors.config.GestureConfiguration;
import com.google.android.systemui.elmyra.sensors.config.SensorCalibration;
import com.google.android.systemui.elmyra.proto.nano.ChassisProtos;
import com.google.protobuf.nano.MessageNano;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

/** JNI-backed gesture sensor implementation. */
public class JNIGestureSensor implements GestureSensor {

    private static final String DISABLE_SETTING = "com.google.android.systemui.elmyra.disable_jni";
    private static final int SENSOR_RATE = 20000;
    private static final String TAG = "Elmyra/JNIGestureSensor";
    private static boolean sLibraryLoaded;

    private final Context mContext;
    private final AssistGestureController mController;
    private final GestureConfiguration mGestureConfiguration;
    private boolean mIsListening;
    private final KeyguardUpdateMonitorCallback mKeyguardUpdateMonitorCallback;
    private long mNativeService;
    private int mSensorCount;
    private final String mSensorStringType;

    private final class KeyguardCallback extends KeyguardUpdateMonitorCallback {
        private boolean mWasListening;

        @Override
        public void onFinishedGoingToSleep(int why) {
            mController.onGestureProgress(0.0f);
            mWasListening = isListening();
            stopListening();
        }

        @Override
        public void onStartedWakingUp() {
            mController.onGestureProgress(0.0f);
            if (mWasListening) {
                startListening();
            }
        }
    }

    static {
        try {
            System.loadLibrary("elmyra");
            sLibraryLoaded = true;
        } catch (Throwable th) {
            Log.w(TAG, "Could not load JNI component: " + th);
            sLibraryLoaded = false;
        }
    }

    public JNIGestureSensor(
            Context context,
            GestureConfiguration gestureConfiguration,
            KeyguardUpdateMonitor keyguardUpdateMonitor) {
        mContext = context;
        mController = new AssistGestureController(context, this, gestureConfiguration, null);
        mSensorStringType = context.getResources().getString(
                R.string.elmyra_raw_sensor_string_type);
        mGestureConfiguration = gestureConfiguration;
        mKeyguardUpdateMonitorCallback = new KeyguardCallback();
        gestureConfiguration.mListener = configuration -> updateConfiguration();
        keyguardUpdateMonitor.registerCallback(mKeyguardUpdateMonitorCallback);

        byte[] chassisAsset = getChassisAsset(context);
        if (chassisAsset == null || chassisAsset.length == 0) {
            return;
        }
        try {
            ChassisProtos.Chassis chassis = new ChassisProtos.Chassis();
            MessageNano.mergeFrom(chassis, chassisAsset);
            mSensorCount = chassis.sensors.length;
            for (int i = 0; i < mSensorCount; i++) {
                SensorCalibration sensorCalibration;
                try {
                    sensorCalibration =
                            new SensorCalibration(
                                    new FileInputStream(String.format("/persist/sensors/elmyra/calibration.%d", i)));
                } catch (IOException | SecurityException e) {
                    Log.e("Elmyra/SensorCalibration", "Could not open calibration file", e);
                    sensorCalibration = null;
                }
                if (sensorCalibration == null
                        || !sensorCalibration.mProperties.containsKey("touch_2_sensitivity")) {
                    Log.w(TAG, "Error reading calibration for sensor " + i);
                } else {
                    chassis.sensors[i].sensitivity =
                            1.0f / sensorCalibration.mProperties.get("touch_2_sensitivity");
                }
            }
            createNativeService(chassisAsset);
        } catch (Exception e) {
            Log.e(TAG, "Error reading chassis file", e);
            mSensorCount = 0;
        }
    }

    private native boolean createNativeService(byte[] chassisAsset);

    private native void destroyNativeService();

    private static byte[] getChassisAsset(Context context) {
        try {
            return readAllBytes(context.getResources().openRawResource(
                    R.raw.elmyra_chassis));
        } catch (android.content.res.Resources.NotFoundException | IOException e) {
            Log.e(TAG, "Could not load chassis resource", e);
            return null;
        }
    }

    public static boolean isAvailable(Context context) {
        byte[] chassisAsset;
        return !(Settings.Secure.getInt(context.getContentResolver(), DISABLE_SETTING, 0) == 1
                || !sLibraryLoaded
                || (chassisAsset = getChassisAsset(context)) == null
                || chassisAsset.length == 0);
    }

    private void onGestureDetected() {
        mController.onGestureDetected(null);
    }

    private void onGestureProgress(float progress) {
        mController.onGestureProgress(progress);
    }

    private static byte[] readAllBytes(InputStream inputStream) throws IOException {
        int capacity = 1024;
        byte[] buffer = new byte[capacity];
        int size = 0;
        while (true) {
            int read = inputStream.read(buffer, size, capacity - size);
            if (read > 0) {
                size += read;
            } else if (read < 0) {
                break;
            } else {
                capacity <<= 1;
                buffer = Arrays.copyOf(buffer, capacity);
            }
        }
        return capacity == size ? buffer : Arrays.copyOf(buffer, size);
    }

    private native boolean setGestureDetector(byte[] chassisAsset);

    private native boolean startListeningNative(String sensorStringType, int sensorRate);

    private native void stopListeningNative();

    private void updateConfiguration() {}

    @Override
    protected void finalize() throws Throwable {
        super.finalize();
        destroyNativeService();
    }

    @Override
    public boolean isListening() {
        return mIsListening;
    }

    @Override
    public void setGestureListener(GestureSensor.Listener listener) {
        mController.mGestureListener = listener;
    }

    @Override
    public void startListening() {
        if (mIsListening || !startListeningNative(mSensorStringType, SENSOR_RATE)) {
            return;
        }
        updateConfiguration();
        mIsListening = true;
    }

    @Override
    public void stopListening() {
        if (!mIsListening) {
            return;
        }
        stopListeningNative();
        mIsListening = false;
    }
}
