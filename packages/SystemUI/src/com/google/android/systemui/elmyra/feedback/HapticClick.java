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

package com.google.android.systemui.elmyra.feedback;

import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;

import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.Optional;
import java.util.concurrent.Executor;

import javax.inject.Inject;

/** Sends haptic feedback for the squeeze gesture. */
public final class HapticClick implements FeedbackEffect {

    private final Executor mBgExecutor;

    public static final VibrationAttributes TOUCH_VIBRATION_ATTRIBUTES =
            new VibrationAttributes.Builder().setUsage(34).build();

    public int mLastGestureStage;
    public VibrationEffect mProgressVibrationEffect;
    public VibrationEffect mResolveVibrationEffect;
    public Optional<Vibrator> mVibratorOptional;

    @Inject
    public HapticClick(Executor bgExecutor) {
        mBgExecutor = bgExecutor;
    }

    @Override
    public void onProgress(float progress, int stage) {
        Optional<Vibrator> vibratorOptional = mVibratorOptional;
        if (vibratorOptional != null && mLastGestureStage != 2 && stage == 2) {
            vibratorOptional.ifPresent(
                    vibrator ->
                            mBgExecutor.execute(
                                    () ->
                                            vibrator.vibrate(
                                                    mProgressVibrationEffect,
                                                    TOUCH_VIBRATION_ATTRIBUTES)));
        }
        mLastGestureStage = stage;
    }

    @Override
    public void onRelease() {}

    @Override
    public void onResolve(DetectionProperties detectionProperties) {
        if (detectionProperties == null || !detectionProperties.mHapticConsumed) {
            Optional<Vibrator> vibratorOptional = mVibratorOptional;
            if (vibratorOptional != null) {
                vibratorOptional.ifPresent(
                        vibrator ->
                                mBgExecutor.execute(
                                        () ->
                                                vibrator.vibrate(
                                                        mResolveVibrationEffect,
                                                        TOUCH_VIBRATION_ATTRIBUTES)));
            }
        }
    }
}
