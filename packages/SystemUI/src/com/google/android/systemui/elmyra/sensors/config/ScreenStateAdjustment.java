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

package com.google.android.systemui.elmyra.sensors.config;

import android.content.Context;
import android.os.PowerManager;
import android.util.TypedValue;

import com.android.keyguard.KeyguardUpdateMonitor;
import com.android.keyguard.KeyguardUpdateMonitorCallback;
import com.android.systemui.res.R;

import java.util.function.Consumer;

/** Adjustment to the sensitivity based on screen state. */
public final class ScreenStateAdjustment {

    public Consumer<ScreenStateAdjustment> mCallback;
    public final KeyguardUpdateMonitorCallback mKeyguardUpdateMonitorCallback;
    public final PowerManager mPowerManager;
    public final float mScreenOffAdjustment;

    public ScreenStateAdjustment(
            Context context, PowerManager powerManager, KeyguardUpdateMonitor keyguardUpdateMonitor) {
        mPowerManager = powerManager;
        TypedValue typedValue = new TypedValue();
        context.getResources().getValue(
                R.dimen.elmyra_screen_off_adjustment, typedValue, true);
        mScreenOffAdjustment = typedValue.getFloat();
        mKeyguardUpdateMonitorCallback =
                new KeyguardUpdateMonitorCallback() {
                    @Override
                    public void onFinishedGoingToSleep(int why) {
                        Consumer<ScreenStateAdjustment> callback = mCallback;
                        if (callback != null) {
                            callback.accept(ScreenStateAdjustment.this);
                        }
                    }

                    @Override
                    public void onStartedWakingUp() {
                        Consumer<ScreenStateAdjustment> callback = mCallback;
                        if (callback != null) {
                            callback.accept(ScreenStateAdjustment.this);
                        }
                    }
                };
        keyguardUpdateMonitor.registerCallback(mKeyguardUpdateMonitorCallback);
    }
}
