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
import android.view.ViewParent;

import com.android.systemui.keyguard.KeyguardViewMediator;
import com.android.systemui.navigationbar.NavigationModeController;
import com.android.systemui.navigationbar.views.NavigationBarView;
import com.android.systemui.statusbar.phone.CentralSurfaces;
import com.android.systemui.statusbar.phone.CentralSurfacesImpl;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.ArrayList;
import java.util.List;

/** Routes squeeze feedback to the home button animation on the navigation bar. */
public final class OpaHomeButton extends NavigationBarEffect {

    public KeyguardViewMediator mKeyguardViewMediator;

    public OpaHomeButton(
            CentralSurfaces centralSurfaces, NavigationModeController navigationModeController) {
        super(centralSurfaces, navigationModeController);
    }

    @Override
    protected List<FeedbackEffect> findFeedbackEffects(NavigationBarView navigationBarView) {
        ArrayList<FeedbackEffect> feedbackEffects = new ArrayList<>();
        ArrayList<View> homeViews = navigationBarView.getHomeButton().getViews();
        for (int i = 0; i < homeViews.size(); i++) {
            View view = homeViews.get(i);
            if (view instanceof FeedbackEffect) {
                feedbackEffects.add((FeedbackEffect) view);
            }
        }
        return feedbackEffects;
    }

    @Override
    protected boolean isActiveFeedbackEffect(FeedbackEffect feedbackEffect) {
        if (mKeyguardViewMediator.isShowingAndNotOccluded()) {
            return false;
        }
        View currentNavigationBarView =
                ((CentralSurfacesImpl) mCentralSurfaces).getNavigationBarView().getCurrentView();
        for (ViewParent parent = ((View) feedbackEffect).getParent(); parent != null;
                parent = parent.getParent()) {
            if (parent.equals(currentNavigationBarView)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean validateFeedbackEffects(List<FeedbackEffect> feedbackEffects) {
        for (int i = 0; i < feedbackEffects.size(); i++) {
            if (!((View) feedbackEffects.get(i)).isAttachedToWindow()) {
                return false;
            }
        }
        return true;
    }
}
