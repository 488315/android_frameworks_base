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
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.RemoteException;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.Log;

import com.android.internal.app.AssistUtils;
import com.android.systemui.dagger.qualifiers.Background;
import com.android.systemui.dagger.qualifiers.Main;
import com.android.systemui.util.Assert;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

import javax.inject.Inject;

/** Tracks whether OPA is currently eligible and enabled for the active user. */
public final class OpaEnabledReceiver {

    private static final String TAG = "OpaEnabledReceiver";
    private static final String GOOGLE_VOICE_INTERACTION_SERVICE =
            "com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService";

    public int[] mAssistOverrideInvocationTypes;
    public final Executor mBgExecutor;
    public final Handler mBgHandler;
    public final AssistantContentObserver mContentObserver;
    public final ContentResolver mContentResolver;
    public final Context mContext;
    public final Executor mFgExecutor;
    public boolean mIsAGSAAssistant;
    public boolean mIsLongPressHomeEnabled;
    public boolean mIsOpaEligible;
    public boolean mIsOpaEnabled;
    public final OpaEnabledSettings mOpaEnabledSettings;
    public final OpaEnabledBroadcastReceiver mBroadcastReceiver = new OpaEnabledBroadcastReceiver();
    public final List<OpaEnabledListener> mListeners = new ArrayList<>();

    public final class AssistantContentObserver extends ContentObserver {
        public AssistantContentObserver(Context context) {
            super(new Handler(context.getMainLooper()));
        }

        @Override
        public void onChange(boolean selfChange, Uri uri) {
            updateOpaEnabledState(true, null);
        }
    }

    public final class OpaEnabledBroadcastReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if ("com.google.android.systemui.OPA_ENABLED".equals(action)) {
                boolean enabled = intent.getBooleanExtra("OPA_ENABLED", false);
                Assert.isNotMainThread();
                Settings.Secure.putIntForUser(mOpaEnabledSettings.mContext.getContentResolver(),
                        "systemui.google.opa_enabled", enabled ? 1 : 0,
                        ActivityManager.getCurrentUser());
            } else if ("com.google.android.systemui.OPA_USER_ENABLED".equals(action)) {
                boolean enabled = intent.getBooleanExtra("OPA_USER_ENABLED", false);
                Assert.isNotMainThread();
                try {
                    mOpaEnabledSettings.mLockSettings.setBoolean(
                            "systemui.google.opa_user_enabled", enabled,
                            ActivityManager.getCurrentUser());
                } catch (RemoteException e) {
                    Log.e("OpaEnabledSettings", "RemoteException on OPA_USER_ENABLED", e);
                }
            }
            updateOpaEnabledState(true, goAsync());
        }
    }

    @Inject
    public OpaEnabledReceiver(Context context, @Main Executor fgExecutor,
            @Background Executor bgExecutor,
            @Background Handler bgHandler, OpaEnabledSettings opaEnabledSettings) {
        mContext = context;
        mContentResolver = context.getContentResolver();
        mContentObserver = new AssistantContentObserver(context);
        mFgExecutor = fgExecutor;
        mBgExecutor = bgExecutor;
        mOpaEnabledSettings = opaEnabledSettings;
        mBgHandler = bgHandler;
        updateOpaEnabledState(false, null);
        registerContentObserver();
        registerEnabledReceiver(-2);
    }

    public void dispatchOpaEnabledState(Context context) {
        Log.i(TAG, "Dispatching OPA eligble = " + mIsOpaEligible + "; AGSA = " + mIsAGSAAssistant
                + "; OPA enabled = " + mIsOpaEnabled);
        for (int i = 0; i < mListeners.size(); i++) {
            mListeners.get(i).onOpaEnabledReceived(context, mIsOpaEligible, mIsAGSAAssistant,
                    mIsOpaEnabled, mIsLongPressHomeEnabled);
        }
    }

    public BroadcastReceiver getBroadcastReceiver() {
        return mBroadcastReceiver;
    }

    public void registerContentObserver() {
        mContentResolver.registerContentObserver(Settings.Secure.getUriFor("assistant"), false,
                mContentObserver, -2);
        mContentResolver.registerContentObserver(
                Settings.Secure.getUriFor("assist_long_press_home_enabled"), false,
                mContentObserver, -2);
        mContentResolver.registerContentObserver(
                Settings.Secure.getUriFor("search_all_entrypoints_enabled"), false,
                mContentObserver, -2);
    }

    public void registerEnabledReceiver(int userId) {
        UserHandle userHandle = new UserHandle(userId);
        IntentFilter enabledFilter =
                new IntentFilter("com.google.android.systemui.OPA_ENABLED");
        mContext.registerReceiverAsUser(mBroadcastReceiver, userHandle, enabledFilter,
                "android.permission.CAPTURE_AUDIO_HOTWORD", mBgHandler, 2);
        mContext.registerReceiverAsUser(mBroadcastReceiver, userHandle,
                new IntentFilter("com.google.android.systemui.OPA_USER_ENABLED"),
                "android.permission.CAPTURE_AUDIO_HOTWORD", mBgHandler, 2);
    }

    public void updateOpaEnabledState(boolean shouldDispatch, BroadcastReceiver.PendingResult pendingResult) {
        mBgExecutor.execute(() -> {
            updateState();
            if (shouldDispatch) {
                mFgExecutor.execute(() -> dispatchOpaEnabledState(mContext));
            }
            if (pendingResult != null) {
                pendingResult.finish();
            }
        });
    }

    private void updateState() {
        AssistUtils assistUtils = new AssistUtils(mContext);
        android.content.ComponentName componentName = assistUtils.getAssistComponentForUser(-2);
        mIsAGSAAssistant = componentName != null
                && GOOGLE_VOICE_INTERACTION_SERVICE.equals(componentName.flattenToString());
        mIsLongPressHomeEnabled = Settings.Secure.getIntForUser(mContentResolver,
                "assist_long_press_home_enabled", 0, ActivityManager.getCurrentUser()) != 0;
        mIsOpaEligible = Settings.Secure.getIntForUser(mContentResolver,
                "search_all_entrypoints_enabled", 0, ActivityManager.getCurrentUser()) != 0;
        mIsOpaEnabled = Settings.Secure.getIntForUser(mContentResolver,
                "systemui.google.opa_enabled", 0, ActivityManager.getCurrentUser()) != 0;
    }
}
