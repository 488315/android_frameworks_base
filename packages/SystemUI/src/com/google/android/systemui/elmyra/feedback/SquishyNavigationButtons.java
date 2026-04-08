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

import android.view.View;

import com.android.systemui.keyguard.KeyguardViewMediator;
import com.android.systemui.navigationbar.NavigationModeController;
import com.android.systemui.navigationbar.views.NavigationBarView;
import com.android.systemui.statusbar.phone.CentralSurfaces;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Applies the squeeze animation to the back and recents navigation buttons. */
public final class SquishyNavigationButtons extends NavigationBarEffect {

    public KeyguardViewMediator mKeyguardViewMediator;
    public SquishyViewController mViewController;

    public SquishyNavigationButtons(
            CentralSurfaces centralSurfaces, NavigationModeController navigationModeController) {
        super(centralSurfaces, navigationModeController);
    }

    @Override
    protected List<FeedbackEffect> findFeedbackEffects(NavigationBarView navigationBarView) {
        SquishyViewController viewController = mViewController;
        viewController.translateViews(0.0f);
        viewController.mLeftViews.clear();
        viewController.mRightViews.clear();

        ArrayList<View> backViews = navigationBarView.getBackButton().getViews();
        for (int i = 0; i < backViews.size(); i++) {
            viewController.mLeftViews.add(backViews.get(i));
        }

        ArrayList<View> recentsViews = navigationBarView.getRecentsButton().getViews();
        for (int i = 0; i < recentsViews.size(); i++) {
            viewController.mRightViews.add(recentsViews.get(i));
        }

        return Collections.singletonList(viewController);
    }

    @Override
    protected boolean isActiveFeedbackEffect(FeedbackEffect feedbackEffect) {
        return !mKeyguardViewMediator.isShowingAndNotOccluded();
    }

    @Override
    protected void resetFeedbackEffects() {
        super.resetFeedbackEffects();
        SquishyViewController viewController = mViewController;
        viewController.translateViews(0.0f);
        viewController.mLeftViews.clear();
        viewController.mRightViews.clear();
    }

    @Override
    protected boolean validateFeedbackEffects(List<FeedbackEffect> feedbackEffects) {
        SquishyViewController viewController = mViewController;
        for (View view : viewController.mLeftViews) {
            if (!view.isAttachedToWindow()) {
                viewController.translateViews(0.0f);
                viewController.mLeftViews.clear();
                viewController.mRightViews.clear();
                return false;
            }
        }
        for (View view : viewController.mRightViews) {
            if (!view.isAttachedToWindow()) {
                viewController.translateViews(0.0f);
                viewController.mLeftViews.clear();
                viewController.mRightViews.clear();
                return false;
            }
        }
        return true;
    }
}
