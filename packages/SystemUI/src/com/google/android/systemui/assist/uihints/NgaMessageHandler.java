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

import android.app.PendingIntent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import com.android.systemui.dagger.qualifiers.Main;
import com.android.systemui.navigationbar.NavigationModeController;
import com.android.systemui.shared.system.QuickStepContract;

import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

import javax.inject.Inject;

/** Dispatches NGA bundle messages to UI listeners. */
public final class NgaMessageHandler {
    public static final boolean VERBOSE;

    public AssistantPresenceHandler mAssistantPresenceHandler;
    public Set<ConfigInfoListener> mConfigInfoListeners;
    public Set<GoBackHandler> mGoBackListeners;
    public Handler mHandler;
    public boolean mIsGestureNav;
    public Set<NavBarFadeController> mNavBarVisibilityListeners;
    public NgaUiController mNgaUiController;
    public Set<SwipeHandler> mSwipeListeners;

    static {
        String buildType = android.os.Build.TYPE;
        Locale locale = Locale.ROOT;
        VERBOSE = buildType.toLowerCase(locale).contains("debug")
                || buildType.toLowerCase(locale).equals("eng");
    }

    public final class ConfigInfo {
        public PendingIntent capabilitiesCallback;
        public boolean ngaIsAssistant;
    }

    public interface ConfigInfoListener {
        void onConfigInfo(ConfigInfo configInfo);
    }

    @Inject
    public NgaMessageHandler(NgaUiController ngaUiController,
            AssistantPresenceHandler assistantPresenceHandler,
            NavigationModeController navigationModeController,
            Set<ConfigInfoListener> configInfoListeners,
            Set<GoBackHandler> goBackListeners,
            Set<SwipeHandler> swipeListeners,
            Set<NavBarFadeController> navBarVisibilityListeners,
            @Main Handler handler) {
        mNgaUiController = ngaUiController;
        mAssistantPresenceHandler = assistantPresenceHandler;
        mConfigInfoListeners = configInfoListeners;
        mGoBackListeners = goBackListeners;
        mSwipeListeners = swipeListeners;
        mNavBarVisibilityListeners = navBarVisibilityListeners;
        mHandler = handler;
        mIsGestureNav = QuickStepContract.isGesturalMode(
                navigationModeController.addListener(mode -> mIsGestureNav =
                        QuickStepContract.isGesturalMode(mode)));
    }

    public void processBundle(Bundle bundle, Runnable runnable) {
        if (Looper.myLooper() != mHandler.getLooper()) {
            mHandler.post(() -> processBundle(bundle, runnable));
            return;
        }

        if (VERBOSE) {
            for (String key : bundle.keySet()) {
                Log.d("NgaMessageHandler", key + "=" + bundle.get(key));
            }
        }

        String action = bundle.getString("action", "");
        if (action.isEmpty()) {
            Log.w("NgaMessageHandler", "No action specified, ignoring");
            return;
        }

        boolean handled = false;
        boolean ngaIsAssistant = mAssistantPresenceHandler.mNgaIsAssistant;

        switch (action) {
            case "config":
                ConfigInfo configInfo = new ConfigInfo();
                configInfo.ngaIsAssistant = bundle.getBoolean("nga_is_assistant");
                configInfo.capabilitiesCallback = bundle.getParcelable("capabilities_callback");
                for (ConfigInfoListener listener : mConfigInfoListeners) {
                    listener.onConfigInfo(configInfo);
                }
                mNgaUiController.refresh();
                handled = true;
                break;
            case "gesture_nav_bar_visible":
                if (mIsGestureNav) {
                    boolean visible = bundle.getBoolean("visible", true);
                    for (NavBarFadeController navBarFadeController : mNavBarVisibilityListeners) {
                        navBarFadeController.ngaVisible = visible;
                        navBarFadeController.update();
                    }
                }
                handled = true;
                break;
            case "go_back":
                if (ngaIsAssistant) {
                    for (GoBackHandler ignored : mGoBackListeners) {
                        long now = SystemClock.uptimeMillis();
                        android.hardware.input.InputManagerGlobal.getInstance().injectInputEvent(
                                new android.view.KeyEvent(now, now, 0, 4, 0, 0, -1, 0, 72, 257), 0);
                        long upTime = SystemClock.uptimeMillis();
                        android.hardware.input.InputManagerGlobal.getInstance().injectInputEvent(
                                new android.view.KeyEvent(upTime, upTime, 1, 4, 0, 0, -1, 0, 72,
                                        257), 0);
                    }
                    handled = true;
                }
                break;
            case "swipe":
                if (ngaIsAssistant) {
                    Bundle swipeAction = bundle.getParcelable("swipe_action");
                    if (swipeAction == null) {
                        Log.e("NgaMessageHandler", "Missing swipe action argument, ignoring request");
                        break;
                    }
                    for (SwipeHandler swipeHandler : mSwipeListeners) {
                        swipeHandler.startSwipe(swipeAction.getFloat("start_x", 0.0f),
                                swipeAction.getFloat("start_y", 0.0f),
                                swipeAction.getFloat("end_x", 0.0f),
                                swipeAction.getFloat("end_y", 0.0f),
                                swipeAction.getInt("duration_ms", 1000),
                                swipeAction.getInt("num_motion_events",
                                        (swipeAction.getInt("duration_ms", 1000) * 60) / 1000));
                    }
                    handled = true;
                }
                break;
            default:
                break;
        }

        if (!handled) {
            Log.w("NgaMessageHandler", "Invalid action \"" + action + "\" for state:\n"
                    + "  NGA is Assistant = " + ngaIsAssistant);
        }
        if (runnable != null) {
            runnable.run();
        }
    }
}
