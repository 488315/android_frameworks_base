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

/** Gate that tracks interactive power state changes. */
public class PowerState extends Gate {
    public final com.android.keyguard.KeyguardUpdateMonitor mKeyguardUpdateMonitor;
    public final com.android.keyguard.KeyguardUpdateMonitorCallback mKeyguardUpdateMonitorCallback;
    public final android.os.PowerManager mPowerManager;

    public PowerState(java.util.concurrent.Executor executor,
            android.os.PowerManager powerManager,
            com.android.keyguard.KeyguardUpdateMonitor keyguardUpdateMonitor) {
        super(executor);
        mKeyguardUpdateMonitorCallback = new com.android.keyguard.KeyguardUpdateMonitorCallback() {
            @Override
            public void onFinishedGoingToSleep(int why) {
                notifyListener();
            }

            @Override
            public void onStartedWakingUp() {
                notifyListener();
            }
        };
        mPowerManager = powerManager;
        mKeyguardUpdateMonitor = keyguardUpdateMonitor;
    }

    @Override
    public boolean isBlocked() {
        return !mPowerManager.isInteractive();
    }

    @Override
    public void onActivate() {
        mKeyguardUpdateMonitor.registerCallback(mKeyguardUpdateMonitorCallback);
    }

    @Override
    public void onDeactivate() {
        mKeyguardUpdateMonitor.removeCallback(mKeyguardUpdateMonitorCallback);
    }
}
