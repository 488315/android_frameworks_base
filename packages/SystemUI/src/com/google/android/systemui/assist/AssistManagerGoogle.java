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

package com.google.android.systemui.assist;

import android.app.ActivityManager;
import android.content.ComponentName;
import android.content.Context;
import android.metrics.LogMaker;
import android.os.Bundle;
import android.os.Handler;
import android.os.RemoteException;
import android.os.SystemClock;
import android.util.Log;
import android.view.IWindowManager;
import android.view.WindowManager;

import com.android.internal.app.AssistUtils;
import com.android.internal.app.IVoiceInteractionSessionListener;
import com.android.internal.logging.MetricsLogger;
import com.android.keyguard.KeyguardUpdateMonitor;
import com.android.keyguard.KeyguardUpdateMonitorCallback;
import com.android.systemui.LauncherProxyService;
import com.android.systemui.assist.AssistDisclosure;
import com.android.systemui.assist.AssistLogger;
import com.android.systemui.assist.AssistManager;
import com.android.systemui.assist.PhoneStateMonitor;
import com.android.systemui.assist.ui.DefaultUiController;
import com.android.systemui.assist.domain.interactor.AssistInteractor;
import com.android.systemui.dagger.qualifiers.Background;
import com.android.systemui.dagger.qualifiers.Main;
import com.android.systemui.model.SysUiState;
import com.android.systemui.navigationbar.NavigationModeController;
import com.android.systemui.statusbar.CommandQueue;
import com.android.systemui.statusbar.policy.DeviceProvisionedController;
import com.android.systemui.settings.DisplayTracker;
import com.android.systemui.settings.UserTracker;
import com.android.systemui.topwindoweffects.data.repository.InvocationEffectEnabler;
import com.android.systemui.topwindoweffects.data.repository.SqueezeEffectRepositoryImpl;
import com.android.systemui.user.domain.interactor.SelectedUserInteractor;
import com.android.systemui.util.settings.SecureSettings;
import com.google.android.systemui.assist.uihints.AssistantPresenceHandler;
import com.google.android.systemui.assist.uihints.GoogleDefaultUiController;
import com.google.android.systemui.assist.uihints.NgaMessageHandler;
import com.google.android.systemui.assist.uihints.NgaUiController;

import dagger.Lazy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import javax.inject.Inject;

/** Google-specific assist manager that layers NGA and OPA wiring on top of SystemUI. */
public class AssistManagerGoogle extends AssistManager implements AssistantPresenceHandler.Listener {

    final GoogleDefaultUiController mDefaultUiController;
    final AssistantPresenceHandler mAssistantPresenceHandler;
    final NgaUiController mNgaUiController;
    public final OpaEnabledReceiver mOpaEnabledReceiver;
    final NgaMessageHandler mNgaMessageHandler;
    final SqueezeEffectRepositoryImpl mInvocationEffectSetUiHintsHandler;
    final SqueezeEffectRepositoryImpl mInvocationEffectEnabler;
    final ActivityManager mActivityManager;
    private final List<AssistManager.VisualQueryAttentionListener> mVisualQueryAttentionListeners =
            new ArrayList<>();
    private final Consumer<Bundle> mOnProcessBundle;
    private final KeyguardUpdateMonitorCallback mKeyguardMonitorCallback;

    private AssistManager.UiController mUiController;
    private boolean mCheckAssistantStatus = true;
    private boolean mGoogleIsAssistant;
    private boolean mNgaIsAssistant;
    private boolean mSqueezeSetUp;
    private int mNavigationMode;

    @Inject
    public AssistManagerGoogle(DeviceProvisionedController deviceProvisionedController,
            Context context, AssistUtils assistUtils, CommandQueue commandQueue,
            PhoneStateMonitor phoneStateMonitor, LauncherProxyService launcherProxyService,
            Lazy<SysUiState> sysUiState, DefaultUiController defaultUiController,
            AssistLogger assistLogger, @Main Handler uiHandler,
            @Background Handler bgHandler, UserTracker userTracker,
            DisplayTracker displayTracker, SecureSettings secureSettings,
            SelectedUserInteractor selectedUserInteractor, ActivityManager activityManager,
            AssistInteractor interactor, WindowManager windowManager,
            Optional<InvocationEffectEnabler> optionalInvocationEffectEnabler,
            AssistantPresenceHandler assistantPresenceHandler, NgaUiController ngaUiController,
            NgaMessageHandler ngaMessageHandler, OpaEnabledReceiver opaEnabledReceiver,
            GoogleDefaultUiController googleDefaultUiController, IWindowManager windowManagerService,
            SqueezeEffectRepositoryImpl invocationEffectSetUiHintsHandler,
            SqueezeEffectRepositoryImpl invocationEffectEnabler, OpaEnabledDispatcher opaEnabledDispatcher,
            KeyguardUpdateMonitor keyguardUpdateMonitor, NavigationModeController navigationModeController) {
        super(deviceProvisionedController, context, assistUtils, commandQueue, phoneStateMonitor,
                launcherProxyService, sysUiState, defaultUiController, assistLogger, uiHandler,
                bgHandler, userTracker, displayTracker, secureSettings, selectedUserInteractor,
                activityManager, interactor, windowManager, optionalInvocationEffectEnabler);

        mDefaultUiController = googleDefaultUiController;
        mAssistantPresenceHandler = assistantPresenceHandler;
        mNgaUiController = ngaUiController;
        mOpaEnabledReceiver = opaEnabledReceiver;
        mNgaMessageHandler = ngaMessageHandler;
        mInvocationEffectSetUiHintsHandler = invocationEffectSetUiHintsHandler;
        mInvocationEffectEnabler = invocationEffectEnabler;
        mActivityManager = activityManager;
        mUiController = googleDefaultUiController;
        mOnProcessBundle = bundle -> mNgaMessageHandler.processBundle(bundle, null);
        mKeyguardMonitorCallback = new KeyguardUpdateMonitorCallback() {
            @Override
            public void onUserSwitching(int userId) {
                mOpaEnabledReceiver.updateOpaEnabledState(true, null);
                mOpaEnabledReceiver.mContentResolver.unregisterContentObserver(
                        mOpaEnabledReceiver.mContentObserver);
                mOpaEnabledReceiver.registerContentObserver();
                mOpaEnabledReceiver.mContext.unregisterReceiver(
                        mOpaEnabledReceiver.mBroadcastReceiver);
                mOpaEnabledReceiver.registerEnabledReceiver(userId);
            }
        };
        keyguardUpdateMonitor.registerCallback(mKeyguardMonitorCallback);
        navigationModeController.addListener(mode -> mNavigationMode = mode);
        mAssistantPresenceHandler.addListener(this);
        addOpaEnabledListener(opaEnabledDispatcher);
    }

    public void addOpaEnabledListener(OpaEnabledListener listener) {
        mOpaEnabledReceiver.mListeners.add(listener);
        listener.onOpaEnabledReceived(mOpaEnabledReceiver.mContext, mOpaEnabledReceiver.mIsOpaEligible,
                mOpaEnabledReceiver.mIsAGSAAssistant, mOpaEnabledReceiver.mIsOpaEnabled,
                mOpaEnabledReceiver.mIsLongPressHomeEnabled);
    }

    /** Returns whether NGA is the active assistant. */
    public boolean isNgaAssistant() {
        return mNgaIsAssistant;
    }

    /** Returns the current navigation mode (used by Elmyra feedback effects). */
    public int getNavigationMode() {
        return mNavigationMode;
    }

    @Override
    public void onAssistantPresenceChanged(boolean isGoogleAssistant, boolean isNgaAssistant) {
        mGoogleIsAssistant = isGoogleAssistant;
        mNgaIsAssistant = isNgaAssistant;
        mUiController = isNgaAssistant ? mNgaUiController : mDefaultUiController;
    }

    @Override
    public void onInvocationProgress(int type, float progress) {
        if (progress == 0f || progress == 1f) {
            mCheckAssistantStatus = true;
            if (type == 2) {
                mSqueezeSetUp = android.provider.Settings.Secure.getInt(
                        mContext.getContentResolver(), "assist_gesture_setup_complete", 0) == 1;
            }
        }
        if (mCheckAssistantStatus) {
            ComponentName componentName = mAssistantPresenceHandler.mAssistUtils.getAssistComponentForUser(-2);
            mAssistantPresenceHandler.updateAssistantPresence(
                    componentName != null
                            && componentName.flattenToString().equals(
                            "com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService"),
                    mAssistantPresenceHandler.mNgaIsAssistant);
            mCheckAssistantStatus = false;
        }
        if (type != 2 || mSqueezeSetUp) {
            mUiController.onInvocationProgress(type, progress);
        }
    }

    @Override
    public void onGestureCompletion(float velocity) {
        mUiController.onGestureCompletion(velocity);
    }

    @Override
    public void hideAssist() {
        mUiController.hide();
        mAssistUtils.hideCurrentSession();
    }

    @Override
    public void startAssist(Bundle bundle) {
        if (mActivityManager.getLockTaskModeState() != ActivityManager.LOCK_TASK_MODE_LOCKED) {
            super.startAssist(bundle);
        }
    }

    @Override
    public boolean shouldOverrideAssist(int invocationType) {
        return super.shouldOverrideAssist(invocationType);
    }
}
