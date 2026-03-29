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

import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;

import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

/** Placeholder OPA feedback effect for the lockscreen state. */
public final class OpaLockscreen implements FeedbackEffect {

    static {
        new DecelerateInterpolator();
        new AccelerateInterpolator();
    }

    @Override
    public void onProgress(float progress, int stage) {}

    @Override
    public void onRelease() {}

    @Override
    public void onResolve(DetectionProperties detectionProperties) {}
}
