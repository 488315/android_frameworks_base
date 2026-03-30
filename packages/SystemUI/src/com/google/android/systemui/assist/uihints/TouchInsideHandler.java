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

import android.metrics.LogMaker;
import android.view.MotionEvent;
import android.view.View;

import com.android.internal.logging.MetricsLogger;
import com.android.systemui.assist.AssistLogger;
import com.android.systemui.assist.AssistManager;
import com.android.systemui.navigationbar.NavigationModeController;
import com.android.systemui.shared.system.QuickStepContract;

import dagger.Lazy;

import javax.inject.Inject;

/** Handles taps inside the assist overlay. */
public final class TouchInsideHandler implements View.OnClickListener, View.OnTouchListener {
    public AssistLogger mAssistLogger;
    public Runnable mFallback;
    public boolean mInGesturalMode;

    @Inject
    public TouchInsideHandler(Lazy<AssistManager> assistManager,
            NavigationModeController navigationModeController,
            AssistLogger assistLogger) {
        mAssistLogger = assistLogger;
        mFallback = () -> assistManager.get().hideAssist();
        mInGesturalMode = QuickStepContract.isGesturalMode(
                navigationModeController.addListener(mode -> mInGesturalMode =
                        QuickStepContract.isGesturalMode(mode)));
    }

    @Override
    public void onClick(View v) {
        onTouchInside();
    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {
        if (mInGesturalMode) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                onTouchInside();
            }
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            onTouchInside();
        }
        return true;
    }

    public void onTouchInside() {
        mFallback.run();
        mAssistLogger.reportAssistantSessionEvent(
                com.android.systemui.assist.AssistantSessionEvent.ASSISTANT_SESSION_USER_DISMISS);
        MetricsLogger.action(new LogMaker(1716).setType(5).setSubtype(2));
    }
}
