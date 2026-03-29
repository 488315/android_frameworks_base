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

import com.android.systemui.navigationbar.NavigationBarControllerImpl;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

/** Touches the navigation bar auto-dim timer while the gesture is active. */
public final class NavUndimEffect implements FeedbackEffect {

    public NavigationBarControllerImpl mNavBarController;

    @Override
    public void onProgress(float progress, int stage) {
        mNavBarController.touchAutoDim(0);
    }

    @Override
    public void onRelease() {
        mNavBarController.touchAutoDim(0);
    }

    @Override
    public void onResolve(DetectionProperties detectionProperties) {
        mNavBarController.touchAutoDim(0);
    }
}
