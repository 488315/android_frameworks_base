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

package com.google.android.systemui.assist.uihints;

import android.animation.ObjectAnimator;

import com.android.systemui.navigationbar.NavigationBarControllerImpl;
import com.android.systemui.navigationbar.views.NavigationBarView;

import javax.inject.Inject;

/** Fades the navigation bar view in and out. */
public final class NavBarFader {
    public ObjectAnimator animator = new ObjectAnimator();
    public final NavigationBarControllerImpl navigationBarController;
    public float targetAlpha;

    @Inject
    public NavBarFader(NavigationBarControllerImpl navigationBarController) {
        this.navigationBarController = navigationBarController;
        navigationBarController.mDisplayTracker.getClass();
        NavigationBarView navigationBarView = navigationBarController.getNavigationBarView(0);
        targetAlpha = navigationBarView != null ? navigationBarView.getAlpha() : 1.0f;
    }
}
