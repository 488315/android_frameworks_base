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

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.view.WindowManager;

import com.android.internal.logging.MetricsLogger;
import com.android.systemui.assist.AssistLogger;
import com.android.systemui.assist.ui.DefaultUiController;
import com.android.systemui.navigationbar.NavigationBarControllerImpl;
import com.android.systemui.topwindoweffects.data.repository.SqueezeEffectRepositoryImpl;
import com.android.wm.shell.R;

import dagger.Lazy;

import java.util.Optional;

import javax.inject.Inject;

/** Default UiController wrapper that swaps in the Google invocation lights view. */
public final class GoogleDefaultUiController extends DefaultUiController {

    @Inject
    public GoogleDefaultUiController(Context context, AssistLogger assistLogger,
            WindowManager windowManager, MetricsLogger metricsLogger, Lazy<?> assistManagerLazy,
            NavigationBarControllerImpl navigationBarController,
            SqueezeEffectRepositoryImpl squeezeEffectRepositoryImpl) {
        super(context, assistLogger, windowManager, metricsLogger, (Lazy) assistManagerLazy,
                navigationBarController, Optional.of(squeezeEffectRepositoryImpl));

        AssistantInvocationLightsView replacement = new AssistantInvocationLightsView(context);
        replacement.setId(R.id.invocation_lights);
        replacement.setNavigationBarController(navigationBarController);
        replacement.mUseNavBarColor = true;
        replacement.mPaint.setStrokeCap(android.graphics.Paint.Cap.BUTT);

        ViewGroup.LayoutParams layoutParams = mInvocationLightsView.getLayoutParams();
        mRoot.removeView(mInvocationLightsView);
        mInvocationLightsView = replacement;
        if (layoutParams != null) {
            mRoot.addView(replacement, layoutParams);
        } else {
            mRoot.addView(replacement);
        }
    }
}
