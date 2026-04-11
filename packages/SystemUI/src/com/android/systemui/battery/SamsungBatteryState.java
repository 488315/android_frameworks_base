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

package com.android.systemui.battery;

import android.os.BatteryManager;

/** Immutable state bag used by the Samsung-style status bar battery renderer. */
public final class SamsungBatteryState {
    public static final int BATTERY_HEALTH_OVERHEAT_LIMIT = 8;
    public static final int CHARGING_TYPE_NONE = 0;
    public static final int CHARGING_TYPE_WIRED = 1;
    public static final int CHARGING_TYPE_WIRELESS = 2;
    public static final int CHARGING_TYPE_DOCK = 3;
    public static final int CHARGING_TYPE_DIRECT = 4;

    public final int level;
    public final boolean pluggedIn;
    public final boolean charging;
    public final int batteryStatus;
    public final int batteryHealth;
    public final int batteryOnline;
    public final boolean isDirectPowerMode;
    public final int miscEvent;
    public final int chargingType;

    public SamsungBatteryState() {
        this(
                -1,
                false,
                false,
                BatteryManager.BATTERY_STATUS_UNKNOWN,
                BatteryManager.BATTERY_HEALTH_UNKNOWN,
                1,
                false,
                0,
                CHARGING_TYPE_NONE);
    }

    public SamsungBatteryState(int level, boolean pluggedIn, boolean charging) {
        this(
                level,
                pluggedIn,
                charging,
                charging ? BatteryManager.BATTERY_STATUS_CHARGING : BatteryManager.BATTERY_STATUS_UNKNOWN,
                BatteryManager.BATTERY_HEALTH_UNKNOWN,
                1,
                false,
                0,
                charging ? CHARGING_TYPE_WIRED : CHARGING_TYPE_NONE);
    }

    public SamsungBatteryState(
            int level,
            boolean pluggedIn,
            boolean charging,
            int batteryStatus,
            int batteryHealth,
            int batteryOnline,
            boolean isDirectPowerMode,
            int miscEvent,
            int chargingType) {
        this.level = level;
        this.pluggedIn = pluggedIn;
        this.charging = charging;
        this.batteryStatus = batteryStatus;
        this.batteryHealth = batteryHealth;
        this.batteryOnline = batteryOnline;
        this.isDirectPowerMode = isDirectPowerMode;
        this.miscEvent = miscEvent;
        this.chargingType = chargingType;
    }

    public boolean shouldShowChargingIcon() {
        if (isDirectPowerMode) {
            return true;
        }
        if (!pluggedIn) {
            return false;
        }

        return batteryStatus != BatteryManager.BATTERY_STATUS_NOT_CHARGING
                && batteryStatus != BatteryManager.BATTERY_STATUS_DISCHARGING
                && batteryStatus != BatteryManager.BATTERY_STATUS_UNKNOWN;
    }
}
