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

import android.app.KeyguardManager;
import android.content.Context;
import android.os.Bundle;

import androidx.annotation.Nullable;
import javax.inject.Inject;

import com.android.systemui.shade.ShadeController;
import com.android.systemui.tuner.TunerService;
import com.google.android.systemui.assist.AssistManagerGoogle;
import com.google.android.systemui.assist.OpaEnabledListener;
import com.google.android.systemui.assist.OpaEnabledReceiver;
import com.google.android.systemui.elmyra.feedback.FeedbackEffect;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.List;
import java.util.concurrent.Executor;

/** Action that launches OPA / Assist. */
public final class LaunchOpa extends Action implements TunerService.Tunable {

    public AssistManagerGoogle mAssistManager;
    public Context mContext;
    public boolean mEnableForAnyAssistant;
    public boolean mIsGestureEnabled;
    public boolean mIsOpaEnabled;
    public KeyguardManager mKeyguardManager;
    public OpaEnabledListener mOpaEnabledListener;
    public ShadeController mShadeController;

    @Inject
    public LaunchOpa(Executor executor, List<FeedbackEffect> feedbackEffects) {
        super(executor, feedbackEffects);
        mOpaEnabledListener =
                new OpaEnabledListener() {
                    @Override
                    public void onOpaEnabledReceived(
                            Context context,
                            boolean assistEnabled,
                            boolean anyAssistantEnabled,
                            boolean opaEnabled,
                            boolean assistantPresenceChanged) {
                        boolean enabled =
                                assistEnabled
                                        && (anyAssistantEnabled || mEnableForAnyAssistant)
                                        && opaEnabled;
                        if (mIsOpaEnabled != enabled) {
                            mIsOpaEnabled = enabled;
                            notifyListener();
                        }
                    }
                };
    }

    @Override
    public boolean isAvailable() {
        return mIsGestureEnabled && mIsOpaEnabled;
    }

    public void launchOpa(long latencyId) {
        if (mAssistManager == null || mKeyguardManager == null) {
            return;
        }
        Bundle bundle = new Bundle();
        bundle.putInt("triggered_by", mKeyguardManager.isKeyguardLocked() ? 14 : 13);
        bundle.putLong("latency_id", latencyId);
        bundle.putInt("invocation_type", 2);
        mAssistManager.startAssist(bundle);
    }

    @Override
    public void onProgress(float progress, int stage) {
        updateFeedbackEffects(progress, stage);
    }

    @Override
    public void onTrigger(@Nullable DetectionProperties detectionProperties) {
        mShadeController.cancelExpansionAndCollapseShade();
        triggerFeedbackEffects(detectionProperties);
        launchOpa(detectionProperties != null ? detectionProperties.mActionId : 0L);
    }

    @Override
    public void onTuningChanged(String key, String newValue) {
        if (!"assist_gesture_any_assistant".equals(key)) {
            return;
        }
        mEnableForAnyAssistant = "1".equals(newValue);
        if (mAssistManager == null) {
            return;
        }
        OpaEnabledReceiver opaEnabledReceiver = mAssistManager.mOpaEnabledReceiver;
        if (opaEnabledReceiver != null) {
            opaEnabledReceiver.dispatchOpaEnabledState(opaEnabledReceiver.mContext);
        }
    }

    @Override
    public String toString() {
        return super.toString()
                + " [mIsGestureEnabled -> "
                + mIsGestureEnabled
                + "; mIsOpaEnabled -> "
                + mIsOpaEnabled
                + "]";
    }
}
