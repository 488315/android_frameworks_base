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

import android.content.Context;
import android.provider.Settings;

import androidx.annotation.Nullable;

import com.android.systemui.statusbar.notification.headsup.HeadsUpManager;
import com.android.systemui.statusbar.notification.headsup.HeadsUpManagerImpl;
import com.android.systemui.statusbar.notification.headsup.OnHeadsUpChangedListener;
import com.google.android.systemui.elmyra.feedback.FeedbackEffect;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;

/** Unpins any currently pinned heads-up notifications. */
public final class UnpinNotifications extends Action {

    public Context mContext;
    public boolean mHasPinnedHeadsUp;
    public OnHeadsUpChangedListener mHeadsUpChangedListener;
    public Optional<HeadsUpManager> mHeadsUpManagerOptional;
    public boolean mSilenceSettingEnabled;

    public UnpinNotifications(Executor executor, @Nullable List<FeedbackEffect> feedbackEffects) {
        super(executor, feedbackEffects);
        mHeadsUpChangedListener =
                new OnHeadsUpChangedListener() {
                    @Override
                    public void onHeadsUpPinnedModeChanged(boolean isPinned) {
                        if (mHasPinnedHeadsUp != isPinned) {
                            mHasPinnedHeadsUp = isPinned;
                            notifyListener();
                        }
                    }
                };
    }

    @Override
    public boolean isAvailable() {
        return mSilenceSettingEnabled && mHasPinnedHeadsUp;
    }

    @Override
    public void onTrigger(@Nullable DetectionProperties detectionProperties) {
        mHeadsUpManagerOptional.ifPresent(
                headsUpManager -> ((HeadsUpManagerImpl) headsUpManager).unpinAll("UnpinNotifications"));
    }

    public void updateHeadsUpListener() {
        if (mHeadsUpManagerOptional == null || !mHeadsUpManagerOptional.isPresent()) {
            return;
        }
        boolean enabled =
                Settings.Secure.getIntForUser(
                        mContext.getContentResolver(),
                        "assist_gesture_silence_alerts_enabled",
                        1,
                        -2)
                        != 0;
        if (mSilenceSettingEnabled != enabled) {
            mSilenceSettingEnabled = enabled;
            HeadsUpManagerImpl headsUpManager = (HeadsUpManagerImpl) mHeadsUpManagerOptional.get();
            if (enabled) {
                mHasPinnedHeadsUp = headsUpManager.mHasPinnedNotification;
                headsUpManager.addListener(mHeadsUpChangedListener);
            } else {
                mHasPinnedHeadsUp = false;
                headsUpManager.mListeners.remove(mHeadsUpChangedListener);
            }
            notifyListener();
        }
    }
}
