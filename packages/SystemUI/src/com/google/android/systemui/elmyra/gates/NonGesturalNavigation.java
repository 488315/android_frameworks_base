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

/** Gate that blocks when the system is in a non-gestural navigation mode. */
public final class NonGesturalNavigation extends Gate {
    public boolean mCurrentModeIsGestural;
    public final com.android.systemui.navigationbar.NavigationModeController mModeController;
    public final com.android.systemui.navigationbar.NavigationModeController.ModeChangedListener
            mModeListener;

    public NonGesturalNavigation(java.util.concurrent.Executor executor,
            com.android.systemui.navigationbar.NavigationModeController modeController) {
        super(executor);
        mModeController = modeController;
        mModeListener = new com.android.systemui.navigationbar.NavigationModeController.ModeChangedListener() {
            @Override
            public void onNavigationModeChanged(int mode) {
                mCurrentModeIsGestural = com.android.systemui.shared.system.QuickStepContract
                        .isGesturalMode(mode);
                notifyListener();
            }
        };
    }

    @Override
    public boolean isBlocked() {
        return !mCurrentModeIsGestural;
    }

    @Override
    public void onActivate() {
        mCurrentModeIsGestural = com.android.systemui.shared.system.QuickStepContract
                .isGesturalMode(mModeController.addListener(mModeListener));
    }

    @Override
    public void onDeactivate() {
        mModeController.removeListener(mModeListener);
    }
}
