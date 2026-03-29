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

package com.google.android.systemui.elmyra.gates;

/** Gate that blocks while battery saver is enabled and the device is idle. */
public final class PowerSaveState extends Gate {
    public boolean mBatterySaverEnabled;
    public final com.android.systemui.broadcast.BroadcastDispatcher mBroadcastDispatcher;
    public boolean mIsDeviceInteractive;
    public final java.lang.Object mLock;
    public final android.os.PowerManager mPowerManager;
    public final android.content.BroadcastReceiver mReceiver;

    public PowerSaveState(java.util.concurrent.Executor executor,
            com.android.systemui.broadcast.BroadcastDispatcher broadcastDispatcher,
            android.os.PowerManager powerManager) {
        super(executor);
        mBroadcastDispatcher = broadcastDispatcher;
        mPowerManager = powerManager;
        mLock = new java.lang.Object();
        mReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context context, android.content.Intent intent) {
                if (refreshStatus()) {
                    notifyListener();
                }
            }
        };
    }

    @Override
    public boolean isBlocked() {
        synchronized (mLock) {
            return mBatterySaverEnabled && !mIsDeviceInteractive;
        }
    }

    @Override
    public void onActivate() {
        android.content.IntentFilter intentFilter =
                new android.content.IntentFilter("android.os.action.POWER_SAVE_MODE_CHANGED");
        intentFilter.addAction("android.intent.action.SCREEN_ON");
        intentFilter.addAction("android.intent.action.SCREEN_OFF");
        mBroadcastDispatcher.registerReceiver(mReceiver, intentFilter);
        refreshStatus();
    }

    @Override
    public void onDeactivate() {
        mBroadcastDispatcher.unregisterReceiver(mReceiver);
    }

    public final boolean refreshStatus() {
        boolean batterySaverEnabled;
        boolean isDeviceInteractive;
        synchronized (mLock) {
            batterySaverEnabled = mPowerManager.getPowerSaveState(13).batterySaverEnabled;
            isDeviceInteractive = mPowerManager.isInteractive();
            if (mBatterySaverEnabled == batterySaverEnabled
                    && mIsDeviceInteractive == isDeviceInteractive) {
                return false;
            }
            mBatterySaverEnabled = batterySaverEnabled;
            mIsDeviceInteractive = isDeviceInteractive;
        }
        return true;
    }
}
