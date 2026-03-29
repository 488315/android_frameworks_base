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

/** Power gate that can be bypassed by the assist wake setting. */
public final class WakeMode extends PowerState {
    public final com.android.systemui.util.settings.SecureSettings mSettings;
    public final com.google.android.systemui.elmyra.UserContentObserver mSettingsObserver;
    public boolean mWakeSettingEnabled;

    public WakeMode(android.content.Context context, java.util.concurrent.Executor executor,
            android.os.PowerManager powerManager,
            com.android.keyguard.KeyguardUpdateMonitor keyguardUpdateMonitor,
            com.android.systemui.util.settings.SecureSettings secureSettings) {
        super(executor, powerManager, keyguardUpdateMonitor);
        mSettings = secureSettings;
        android.net.Uri uri =
                android.provider.Settings.Secure.getUriFor("assist_gesture_wake_enabled");
        mSettingsObserver = new com.google.android.systemui.elmyra.UserContentObserver(context, uri,
                ignored -> updateWakeSettingEnabled(), false);
    }

    private void updateWakeSettingEnabled() {
        boolean wakeEnabled = mSettings.getIntForUser(1, "assist_gesture_wake_enabled", -2) != 0;
        if (wakeEnabled != mWakeSettingEnabled) {
            mWakeSettingEnabled = wakeEnabled;
            notifyListener();
        }
    }

    @Override
    public boolean isBlocked() {
        if (mWakeSettingEnabled) {
            return false;
        }
        return super.isBlocked();
    }

    @Override
    public void onActivate() {
        super.onActivate();
        mWakeSettingEnabled = mSettings.getIntForUser(1, "assist_gesture_wake_enabled", -2) != 0;
        mSettingsObserver.activate();
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        mSettingsObserver.deactivate();
    }

    @Override
    public String toString() {
        return super.toString() + " [mWakeSettingEnabled -> " + mWakeSettingEnabled + "]";
    }
}
