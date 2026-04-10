/*
 * Copyright (C) 2026 The LineageOS Project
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

package com.android.systemui.aod;

import android.hardware.display.DisplayManager;
import android.os.FactoryTest;
import android.os.PowerManager;
import android.os.Process;
import android.os.UserHandle;
import android.util.Log;
import android.view.Display;

import com.android.systemui.CoreStartable;
import com.android.systemui.dagger.SysUISingleton;
import com.android.systemui.doze.AODManagerWrapper;
import com.android.systemui.keyguard.WakefulnessLifecycle;
import com.samsung.android.aod.AODManager;

import javax.inject.Inject;

/**
 * Keeps the Samsung AOD touch node in sync with display and wakefulness state.
 *
 * <p>The Samsung decompiled implementation routes this through several Samsung-specific helper
 * layers. This port keeps the behavior focused on the working touch path already wired through the
 * in-tree framework AOD service.</p>
 */
@SysUISingleton
public final class AODTouchModeManager implements CoreStartable,
        WakefulnessLifecycle.Observer, DisplayManager.DisplayListener {
    private static final String TAG = "AODTouchModeManager";

    private static final String TSP_MAIN_NODE = "/sys/class/sec/tsp/input/enabled";
    private static final String TSP_SUB_NODE = "/sys/class/sec/tsp2/input/enabled";
    private static final String SPEN_NODE = "/sys/class/sec/sec_epen/input/enabled";

    private final AODManagerWrapper mAodManagerWrapper;
    private final WakefulnessLifecycle mWakefulnessLifecycle;
    private final DisplayManager mDisplayManager;
    private final PowerManager mPowerManager;

    private volatile String mTouchNodePath = TSP_MAIN_NODE;
    private volatile TouchMode mCurrentTouchMode = TouchMode.SINGLE;
    private volatile int mCurrentDisplayState = Display.STATE_ON;
    private boolean mStarted;

    @Inject
    public AODTouchModeManager(
            AODManagerWrapper aodManagerWrapper,
            WakefulnessLifecycle wakefulnessLifecycle,
            DisplayManager displayManager,
            PowerManager powerManager) {
        mAodManagerWrapper = aodManagerWrapper;
        mWakefulnessLifecycle = wakefulnessLifecycle;
        mDisplayManager = displayManager;
        mPowerManager = powerManager;
    }

    @Override
    public void start() {
        if (mStarted || FactoryTest.isFactoryBinary() || !isSystemUser()) {
            return;
        }
        Display display = mDisplayManager.getDisplay(Display.DEFAULT_DISPLAY);
        if (display != null) {
            mCurrentDisplayState = display.getState();
        }
        mWakefulnessLifecycle.addObserver(this);
        mDisplayManager.registerDisplayListener(this, null);
        mStarted = true;
        Log.i(TAG, "start: displayState=" + mCurrentDisplayState);
    }

    @Override
    public void onStartedWakingUp() {
        if (mCurrentTouchMode == TouchMode.DOUBLE) {
            Log.i(TAG, "onStartedWakingUp: restoring single-touch mode");
            setTouchMode(TouchMode.SINGLE);
        }
    }

    @Override
    public void onDisplayChanged(int displayId) {
        Display display = mDisplayManager.getDisplay(displayId);
        if (display == null || !isSystemUser()) {
            return;
        }

        final int newState = display.getState();
        if (newState == mCurrentDisplayState) {
            return;
        }

        mTouchNodePath = resolveTouchNodePath(display);
        Log.i(TAG, "onDisplayChanged: newDisplayState=" + newState
                + " currentDisplayState=" + mCurrentDisplayState
                + " displayId=" + displayId
                + " node=" + mTouchNodePath);

        if (isDozeState(newState) && wasScreenOnOrOff(mCurrentDisplayState)) {
            setTouchMode(TouchMode.DOUBLE);
        } else if (!isDozeState(newState) && mCurrentTouchMode == TouchMode.DOUBLE) {
            setTouchMode(TouchMode.SINGLE);
        }

        mCurrentDisplayState = newState;
    }

    @Override
    public void onDisplayAdded(int displayId) {
    }

    @Override
    public void onDisplayRemoved(int displayId) {
    }

    private void setTouchMode(TouchMode touchMode) {
        if (FactoryTest.isFactoryBinary()) {
            return;
        }
        if (touchMode == TouchMode.UNKNOWN) {
            Log.i(TAG, "setTouchMode: ignoring UNKNOWN request");
            return;
        }
        if (touchMode == TouchMode.DOUBLE && mPowerManager.isInteractive()) {
            Log.i(TAG, "setTouchMode: skipping double-touch while interactive");
            return;
        }
        if (touchMode == mCurrentTouchMode) {
            return;
        }

        AODManager service = mAodManagerWrapper.getService();
        if (service == null) {
            Log.w(TAG, "setTouchMode: AOD service unavailable");
            return;
        }

        service.writeAODCommand(mTouchNodePath, touchMode.getValue(), null, null, null);
        handleSecondaryTouchInput(service, touchMode);
        mCurrentTouchMode = touchMode;
        Log.i(TAG, "setTouchMode: mode=" + touchMode + " node=" + mTouchNodePath);
    }

    private void handleSecondaryTouchInput(AODManager service, TouchMode touchMode) {
        if (TSP_SUB_NODE.equals(mTouchNodePath)) {
            return;
        }
        service.writeAODCommand(SPEN_NODE, touchMode.getValue(), null, null, null);
    }

    private static String resolveTouchNodePath(Display display) {
        return display.getDisplayId() == Display.DEFAULT_DISPLAY ? TSP_MAIN_NODE : TSP_SUB_NODE;
    }

    private static boolean isDozeState(int state) {
        return state == Display.STATE_DOZE || state == Display.STATE_DOZE_SUSPEND;
    }

    private static boolean wasScreenOnOrOff(int state) {
        return state == Display.STATE_ON || state == Display.STATE_OFF;
    }

    private static boolean isSystemUser() {
        return UserHandle.SYSTEM.equals(Process.myUserHandle());
    }

    private enum TouchMode {
        SINGLE("1"),
        DOUBLE("0"),
        UNKNOWN("-1");

        private final String mValue;

        TouchMode(String value) {
            mValue = value;
        }

        String getValue() {
            return mValue;
        }
    }
}
