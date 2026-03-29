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
import android.os.Binder;

import androidx.annotation.Nullable;
import javax.inject.Inject;

import com.android.systemui.shade.ShadeController;
import com.google.android.systemui.elmyra.feedback.FeedbackEffect;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executor;

/** Action that routes the gesture to the Settings app. */
public final class SettingsAction extends ServiceAction {

    public LaunchOpa mLaunchOpa;
    public String mSettingsPackageName;
    public ShadeController mShadeController;

    @Inject
    public SettingsAction(
            Context context,
            Executor executor,
            @Nullable List<FeedbackEffect> feedbackEffects) {
        super(context, executor, feedbackEffects);
    }

    @Override
    public boolean checkSupportedCaller() {
        String[] packagesForUid = mContext.getPackageManager().getPackagesForUid(
                Binder.getCallingUid());
        if (packagesForUid == null) {
            return false;
        }
        return Arrays.asList(packagesForUid).contains(mSettingsPackageName);
    }

    @Override
    public void onTrigger(@Nullable DetectionProperties detectionProperties) {
        mShadeController.cancelExpansionAndCollapseShade();
        super.onTrigger(detectionProperties);
    }

    @Override
    public void triggerAction() {
        if (mLaunchOpa != null && mLaunchOpa.isAvailable()) {
            mLaunchOpa.launchOpa(0L);
        }
    }
}
