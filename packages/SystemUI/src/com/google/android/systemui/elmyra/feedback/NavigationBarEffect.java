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

import com.android.systemui.navigationbar.NavigationModeController;
import com.android.systemui.navigationbar.views.NavigationBarView;
import com.android.systemui.shared.system.QuickStepContract;
import com.android.systemui.statusbar.phone.CentralSurfaces;
import com.android.systemui.statusbar.phone.CentralSurfacesImpl;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.ArrayList;
import java.util.List;

/** Base class for feedback effects that mirror navigation bar state. */
public abstract class NavigationBarEffect
        implements FeedbackEffect, NavigationModeController.ModeChangedListener {

    protected final CentralSurfaces mCentralSurfaces;
    protected final List<FeedbackEffect> mFeedbackEffects = new ArrayList<>();
    protected int mNavMode;

    protected NavigationBarEffect(
            CentralSurfaces centralSurfaces, NavigationModeController navigationModeController) {
        mCentralSurfaces = centralSurfaces;
        mNavMode = navigationModeController.addListener(this);
    }

    protected abstract List<FeedbackEffect> findFeedbackEffects(
            NavigationBarView navigationBarView);

    protected abstract boolean isActiveFeedbackEffect(FeedbackEffect feedbackEffect);

    @Override
    public final void onNavigationModeChanged(int navigationMode) {
        mNavMode = navigationMode;
        refreshFeedbackEffects();
    }

    @Override
    public final void onProgress(float progress, int stage) {
        refreshFeedbackEffects();
        for (FeedbackEffect feedbackEffect : mFeedbackEffects) {
            if (isActiveFeedbackEffect(feedbackEffect)) {
                feedbackEffect.onProgress(progress, stage);
            }
        }
    }

    @Override
    public final void onRelease() {
        refreshFeedbackEffects();
        for (FeedbackEffect feedbackEffect : mFeedbackEffects) {
            feedbackEffect.onRelease();
        }
    }

    @Override
    public final void onResolve(DetectionProperties detectionProperties) {
        refreshFeedbackEffects();
        for (FeedbackEffect feedbackEffect : mFeedbackEffects) {
            feedbackEffect.onResolve(detectionProperties);
        }
    }

    protected void refreshFeedbackEffects() {
        NavigationBarView navigationBarView =
                ((CentralSurfacesImpl) mCentralSurfaces).getNavigationBarView();
        if (navigationBarView == null || QuickStepContract.isGesturalMode(mNavMode)) {
            resetFeedbackEffects();
            return;
        }
        if (!validateFeedbackEffects(mFeedbackEffects)) {
            mFeedbackEffects.clear();
        }
        if (mFeedbackEffects.isEmpty()) {
            mFeedbackEffects.addAll(findFeedbackEffects(navigationBarView));
        }
    }

    protected void resetFeedbackEffects() {
        mFeedbackEffects.clear();
    }

    protected abstract boolean validateFeedbackEffects(List<FeedbackEffect> feedbackEffects);
}
