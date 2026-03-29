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

import java.util.List;

/** Gate that blocks until deferred setup is complete. */
public final class KeyguardDeferredSetup extends Gate {
    public boolean mDeferredSetupComplete;
    public final List<com.google.android.systemui.elmyra.actions.Action> mExceptions;
    public final KeyguardVisibility mKeyguardGate;
    public final Gate.Listener mKeyguardGateListener;
    public final com.android.systemui.util.settings.SecureSettings mSecureSettings;
    public final com.google.android.systemui.elmyra.UserContentObserver mSettingsObserver;

    public KeyguardDeferredSetup(android.content.Context context,
            java.util.concurrent.Executor executor, KeyguardVisibility keyguardGate,
            com.android.systemui.util.settings.SecureSettings secureSettings,
            List<com.google.android.systemui.elmyra.actions.Action> exceptions) {
        super(executor);
        mExceptions = exceptions;
        mKeyguardGate = keyguardGate;
        mSecureSettings = secureSettings;
        mKeyguardGateListener = new Gate.Listener() {
            @Override
            public void onGateChanged(Gate gate) {
                notifyListener();
            }
        };
        mKeyguardGate.setListener(mKeyguardGateListener);
        mSettingsObserver = new com.google.android.systemui.elmyra.UserContentObserver(context,
                android.provider.Settings.Secure.getUriFor("assist_gesture_setup_complete"),
                ignored -> updateDeferredSetupComplete(), false);
    }

    private void updateDeferredSetupComplete() {
        boolean setupComplete =
                mSecureSettings.getIntForUser(0, "assist_gesture_setup_complete", -2) != 0;
        if (mDeferredSetupComplete != setupComplete) {
            mDeferredSetupComplete = setupComplete;
            notifyListener();
        }
    }

    @Override
    public boolean isBlocked() {
        for (com.google.android.systemui.elmyra.actions.Action action : mExceptions) {
            if (action.isAvailable()) {
                return false;
            }
        }
        return !mDeferredSetupComplete && mKeyguardGate.isBlocking();
    }

    @Override
    public void onActivate() {
        mKeyguardGate.activate();
        mDeferredSetupComplete =
                mSecureSettings.getIntForUser(0, "assist_gesture_setup_complete", -2) != 0;
        mSettingsObserver.activate();
    }

    @Override
    public void onDeactivate() {
        mKeyguardGate.deactivate();
        mSettingsObserver.deactivate();
    }

    @Override
    public String toString() {
        return super.toString() + " [mDeferredSetupComplete -> " + mDeferredSetupComplete + "]";
    }
}
