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

import android.os.Handler;
import android.os.Looper;
import android.view.CompositionSamplingListener;

import java.util.concurrent.Executor;
import java.util.function.Consumer;

import javax.inject.Inject;

/** Monitors sampled screen lightness for scrim and prompt theming. */
public final class LightnessProvider {
    public ColorSamplingListener mColorMonitor;
    public boolean mIsMonitoringColor;
    public Consumer<Float> mListener;
    public boolean mMuted;
    public Handler mUiHandler;

    @Inject
    public LightnessProvider() {
        mIsMonitoringColor = false;
        mMuted = false;
        mUiHandler = new Handler(Looper.getMainLooper());
        mColorMonitor = new ColorSamplingListener(Runnable::run);
    }

    public final class ColorSamplingListener extends CompositionSamplingListener {
        public ColorSamplingListener(Executor executor) {
            super(executor);
        }

        @Override
        public void onSampleCollected(float medianLuma) {
            mUiHandler.post(() -> handleSample(medianLuma));
        }
    }

    void handleSample(float lightness) {
        if (mListener == null || mMuted) {
            return;
        }
        mListener.accept(lightness);
    }
}
