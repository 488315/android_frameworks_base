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

package com.google.android.systemui.elmyra.sensors.config;

import android.content.Context;
import android.net.Uri;
import android.provider.Settings;
import android.util.Range;

import com.android.systemui.DejankUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Configuration wrapper for the Elmyra gesture sensitivity. */
public final class GestureConfiguration {

    public static final Range<Float> SENSITIVITY_RANGE = Range.create(0.0f, 1.0f);

    public final Consumer<ScreenStateAdjustment> mAdjustmentCallback;
    public final List<ScreenStateAdjustment> mAdjustments;
    public final Context mContext;
    public Listener mListener;
    public float mSensitivity;

    /** Listener for configuration updates. */
    public interface Listener {
        void onGestureConfigurationChanged(GestureConfiguration gestureConfiguration);
    }

    public GestureConfiguration(Context context, Set<ScreenStateAdjustment> adjustments) {
        mContext = context;
        mAdjustments = new ArrayList<>(adjustments);
        mAdjustmentCallback =
                adjustment -> {
                    if (adjustment != null) {
                        notifyListener();
                    }
                };
        for (ScreenStateAdjustment adjustment : mAdjustments) {
            adjustment.mCallback = mAdjustmentCallback;
        }

        Uri sensitivityUri = Settings.Secure.getUriFor("assist_gesture_sensitivity");
        new com.google.android.systemui.elmyra.UserContentObserver(
                context,
                sensitivityUri,
                ignored -> {
                    mSensitivity = getUserSensitivity();
                    notifyListener();
                },
                true);
        mSensitivity = getUserSensitivity();
    }

    public float getSensitivity() {
        float sensitivity = mSensitivity;
        for (ScreenStateAdjustment adjustment : mAdjustments) {
            if (!adjustment.mPowerManager.isInteractive()) {
                sensitivity += adjustment.mScreenOffAdjustment;
            }
            sensitivity = SENSITIVITY_RANGE.clamp(sensitivity);
        }
        return sensitivity;
    }

    public float getUserSensitivity() {
        Supplier<Float> supplier =
                () ->
                        Settings.Secure.getFloatForUser(
                                mContext.getContentResolver(),
                                "assist_gesture_sensitivity",
                                0.5f,
                                -2);
        float sensitivity = DejankUtils.whitelistIpcs(supplier);
        return SENSITIVITY_RANGE.contains(sensitivity) ? sensitivity : 0.5f;
    }

    private void notifyListener() {
        Listener listener = mListener;
        if (listener != null) {
            listener.onGestureConfigurationChanged(this);
        }
    }
}
