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
import android.os.Handler;
import android.view.View;

import com.android.systemui.dagger.SysUISingleton;
import com.android.systemui.dagger.qualifiers.Main;
import com.android.systemui.navigationbar.views.NavigationBarView;

import javax.inject.Inject;

/** Controls visibility of the navigation bar during NGA sessions. */
@SysUISingleton
public final class NavBarFadeController {
    public final Handler handler;
    public final NavBarFader navBarFader;
    public boolean ngaVisible;
    public final Runnable onTimeout;
    public boolean systemVisible;

    @Inject
    public NavBarFadeController(NavBarFader navBarFader, @Main Handler handler) {
        this.navBarFader = navBarFader;
        this.handler = handler;
        onTimeout = this::handleTimeout;
        systemVisible = true;
        ngaVisible = true;
    }

    private void handleTimeout() {
        systemVisible = true;
        ngaVisible = true;
        update();
    }

    public void update() {
        boolean visible = systemVisible && ngaVisible;
        handler.removeCallbacks(onTimeout);
        if (!visible) {
            handler.postDelayed(onTimeout, 10000L);
        }

        NavigationBarView navigationBarView =
                navBarFader.navigationBarController.getNavigationBarView(0);
        if (navigationBarView == null) {
            return;
        }

        float targetAlpha = visible ? 1.0f : 0.0f;
        if (targetAlpha == navBarFader.targetAlpha) {
            return;
        }

        navBarFader.animator.cancel();
        float currentAlpha = navigationBarView.getAlpha();
        navBarFader.targetAlpha = targetAlpha;
        ObjectAnimator animator = ObjectAnimator.ofFloat(navigationBarView, View.ALPHA,
                currentAlpha, targetAlpha)
                .setDuration((long) (Math.abs(targetAlpha - currentAlpha) * 80.0f));
        navBarFader.animator = animator;
        if (visible) {
            animator.setStartDelay(80L);
        }
        animator.start();
    }
}
