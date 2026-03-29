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

import android.os.PowerManager;
import android.os.SystemClock;

import com.android.systemui.statusbar.policy.KeyguardStateController;
import com.android.systemui.statusbar.policy.KeyguardStateControllerImpl;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

/** Kicks user activity so the device stays awake while the gesture is active. */
public final class UserActivity implements FeedbackEffect {

    public KeyguardStateController mKeyguardStateController;
    public int mLastStage;
    public PowerManager mPowerManager;
    public int mTriggerCount;

    @Override
    public void onProgress(float progress, int stage) {
        PowerManager powerManager;
        if (stage != mLastStage
                && stage == 2
                && !((KeyguardStateControllerImpl) mKeyguardStateController).mShowing
                && (powerManager = mPowerManager) != null) {
            powerManager.userActivity(SystemClock.uptimeMillis(), 0, 0);
            mTriggerCount++;
        }
        mLastStage = stage;
    }

    @Override
    public void onRelease() {}

    @Override
    public void onResolve(DetectionProperties detectionProperties) {
        mTriggerCount--;
    }

    @Override
    public String toString() {
        return super.toString() + " [mTriggerCount -> " + mTriggerCount + "]";
    }
}
