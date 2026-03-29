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

/** Gate that tracks whether keyguard is showing. */
public final class KeyguardVisibility extends Gate {
    public final com.android.systemui.statusbar.policy.KeyguardStateController mKeyguardStateController;
    public final com.android.systemui.statusbar.policy.KeyguardStateController.Callback
            mKeyguardMonitorCallback;

    public KeyguardVisibility(java.util.concurrent.Executor executor,
            com.android.systemui.statusbar.policy.KeyguardStateController keyguardStateController) {
        super(executor);
        mKeyguardStateController = keyguardStateController;
        mKeyguardMonitorCallback = new com.android.systemui.statusbar.policy.KeyguardStateController.Callback() {
            @Override
            public void onKeyguardShowingChanged() {
                notifyListener();
            }
        };
    }

    @Override
    public boolean isBlocked() {
        return ((com.android.systemui.statusbar.policy.KeyguardStateControllerImpl)
                mKeyguardStateController).mShowing;
    }

    @Override
    public void onActivate() {
        ((com.android.systemui.statusbar.policy.KeyguardStateControllerImpl) mKeyguardStateController)
                .addCallback(mKeyguardMonitorCallback);
    }

    @Override
    public void onDeactivate() {
        ((com.android.systemui.statusbar.policy.KeyguardStateControllerImpl) mKeyguardStateController)
                .removeCallback(mKeyguardMonitorCallback);
    }
}
