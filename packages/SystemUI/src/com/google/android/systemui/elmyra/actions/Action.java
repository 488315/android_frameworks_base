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

package com.google.android.systemui.elmyra.actions;

import androidx.annotation.Nullable;

import com.google.android.systemui.elmyra.feedback.FeedbackEffect;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

/** Base class for actions triggered by gesture detection. */
public abstract class Action {

    /** Notified when this action's availability changes. */
    public interface Listener {
        void onActionChanged(Action action);
    }

    private final List<FeedbackEffect> mFeedbackEffects = new ArrayList<>();
    private final Executor mHandler;
    @Nullable private Listener mListener;

    protected Action(Executor handler, @Nullable List<FeedbackEffect> feedbackEffects) {
        mHandler = handler;
        if (feedbackEffects != null) {
            mFeedbackEffects.addAll(feedbackEffects);
        }
    }

    public abstract boolean isAvailable();

    public final void setListener(@Nullable Listener listener) {
        mListener = listener;
    }

    public final void notifyListener() {
        if (mListener == null) return;
        mHandler.execute(() -> mListener.onActionChanged(this));
        if (!isAvailable()) {
            mHandler.execute(() -> mListener.onActionChanged(this));
        }
    }

    public void onProgress(float progress, int stage) {}

    public abstract void onTrigger(@Nullable DetectionProperties detectionProperties);

    public void triggerFeedbackEffects(@Nullable DetectionProperties detectionProperties) {
        if (!isAvailable()) return;
        for (FeedbackEffect effect : mFeedbackEffects) {
            effect.onResolve(detectionProperties);
        }
    }

    public void updateFeedbackEffects(float progress, int stage) {
        if (progress == 0f || stage == 0) {
            for (FeedbackEffect effect : mFeedbackEffects) {
                effect.onRelease();
            }
        } else if (isAvailable()) {
            for (FeedbackEffect effect : mFeedbackEffects) {
                effect.onProgress(progress, stage);
            }
        }
    }

    @Override
    public String toString() {
        return getClass().getSimpleName();
    }
}
