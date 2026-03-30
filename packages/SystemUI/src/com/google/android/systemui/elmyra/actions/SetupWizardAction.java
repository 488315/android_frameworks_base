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
import android.content.Intent;
import android.os.UserHandle;
import android.os.UserManager;

import com.android.keyguard.KeyguardUpdateMonitor;
import com.android.keyguard.KeyguardUpdateMonitorCallback;
import com.android.systemui.res.R;
import com.android.systemui.shade.ShadeController;
import com.google.android.systemui.elmyra.gates.Gate;
import com.google.android.systemui.elmyra.gates.KeyguardDeferredSetup;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.concurrent.Executor;
import javax.inject.Inject;

/** Action that trains the user on setup wizard if needed. */
public final class SetupWizardAction extends Action {

    public final Context mContext;
    public boolean mDeviceInDemoMode;
    public final Gate.Listener mKeyguardDeferredSetupListener;
    public final KeyguardDeferredSetup mKeyguardDeferredSetup;
    public final LaunchOpa mLaunchOpa;
    public final SettingsAction mSettingsAction;
    public final String mSettingsPackageName;
    public final ShadeController mShadeController;
    public boolean mUserCompletedSuw;
    public final KeyguardUpdateMonitorCallback mUserSwitchCallback;

    @Inject
    public SetupWizardAction(
            Context context,
            Executor executor,
            SettingsAction settingsAction,
            LaunchOpa launchOpa,
            KeyguardDeferredSetup keyguardDeferredSetup,
            KeyguardUpdateMonitor keyguardUpdateMonitor,
            ShadeController shadeController) {
        super(executor, null);
        mContext = context;
        mSettingsPackageName = context.getResources().getString(
                R.string.elmyra_settings_app_package_name);
        mSettingsAction = settingsAction;
        mLaunchOpa = launchOpa;
        mShadeController = shadeController;
        mKeyguardDeferredSetup = keyguardDeferredSetup;
        mUserSwitchCallback =
                new KeyguardUpdateMonitorCallback() {
                    @Override
                    public void onUserSwitching(int userId) {
                        mDeviceInDemoMode = UserManager.isDeviceInDemoMode(mContext);
                        notifyListener();
                    }
                };
        mKeyguardDeferredSetupListener =
                new Gate.Listener() {
                    @Override
                    public void onGateChanged(Gate gate) {
                        mUserCompletedSuw = ((KeyguardDeferredSetup) gate).mDeferredSetupComplete;
                        notifyListener();
                    }
                };
        keyguardUpdateMonitor.registerCallback(mUserSwitchCallback);
        mKeyguardDeferredSetup.setListener(mKeyguardDeferredSetupListener);
        mKeyguardDeferredSetup.activate();
        mUserCompletedSuw = mKeyguardDeferredSetup.mDeferredSetupComplete;
        mDeviceInDemoMode = UserManager.isDeviceInDemoMode(context);
    }

    @Override
    public boolean isAvailable() {
        return !mDeviceInDemoMode && mLaunchOpa.isAvailable() && !mUserCompletedSuw
                && !mSettingsAction.isAvailable();
    }

    @Override
    public void onProgress(float progress, int stage) {
        updateFeedbackEffects(progress, stage);
    }

    @Override
    public void onTrigger(DetectionProperties detectionProperties) {
        mShadeController.cancelExpansionAndCollapseShade();
        triggerFeedbackEffects(detectionProperties);
        if (mUserCompletedSuw || mSettingsAction.isAvailable()) {
            return;
        }
        Intent intent = new Intent();
        intent.setAction("com.google.android.settings.ASSIST_GESTURE_TRAINING");
        intent.setPackage(mSettingsPackageName);
        intent.setFlags(268468224);
        mContext.startActivityAsUser(intent, UserHandle.of(-2));
    }

    @Override
    public void triggerFeedbackEffects(DetectionProperties detectionProperties) {
        super.triggerFeedbackEffects(detectionProperties);
        mLaunchOpa.triggerFeedbackEffects(detectionProperties);
    }

    @Override
    public void updateFeedbackEffects(float progress, int stage) {
        super.updateFeedbackEffects(progress, stage);
        mLaunchOpa.updateFeedbackEffects(progress, stage);
    }
}
