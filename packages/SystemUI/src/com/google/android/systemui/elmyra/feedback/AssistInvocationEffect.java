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

import com.android.systemui.shared.system.QuickStepContract;
import com.google.android.systemui.assist.AssistManagerGoogle;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

/** Routes invocation progress to either NGA or the OPA navigation bar effects. */
public final class AssistInvocationEffect implements FeedbackEffect {

    private final AssistManagerGoogle mAssistManager;
    private final OpaHomeButton mOpaHomeButton;
    private final OpaLockscreen mOpaLockscreen;

    public AssistInvocationEffect(
            AssistManagerGoogle assistManagerGoogle,
            OpaHomeButton opaHomeButton,
            OpaLockscreen opaLockscreen) {
        mAssistManager = assistManagerGoogle;
        mOpaHomeButton = opaHomeButton;
        mOpaLockscreen = opaLockscreen;
    }

    @Override
    public void onProgress(float progress, int stage) {
        if (QuickStepContract.isGesturalMode(mAssistManager.getNavigationMode())) {
            mAssistManager.onInvocationProgress(2, progress);
        } else {
            mOpaHomeButton.onProgress(progress, stage);
        }
    }

    @Override
    public void onRelease() {
        if (QuickStepContract.isGesturalMode(mAssistManager.getNavigationMode())) {
            mAssistManager.onInvocationProgress(2, 0.0f);
        } else {
            mOpaHomeButton.onRelease();
        }
    }

    @Override
    public void onResolve(DetectionProperties detectionProperties) {
        if (QuickStepContract.isGesturalMode(mAssistManager.getNavigationMode())) {
            mAssistManager.onInvocationProgress(2, 1.0f);
        } else {
            mOpaHomeButton.onResolve(detectionProperties);
        }
    }
}
