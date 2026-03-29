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

/** Gate that blocks when the navigation bar is hidden. */
public final class NavigationBarVisibility extends Gate {
    public final com.google.android.systemui.assist.AssistManagerGoogle mAssistManager;
    public final com.android.systemui.statusbar.CommandQueue.Callbacks mCommandQueueCallbacks;
    public final int mDisplayId;
    public final List<com.google.android.systemui.elmyra.actions.Action> mExceptions;
    public final Gate.Listener mGateListener;
    public boolean mIsKeyguardShowing;
    public boolean mIsNavigationGestural;
    public boolean mIsNavigationHidden;
    public final KeyguardVisibility mKeyguardGate;
    public final NonGesturalNavigation mNavigationModeGate;

    public NavigationBarVisibility(android.content.Context context,
            java.util.concurrent.Executor executor,
            com.google.android.systemui.assist.AssistManagerGoogle assistManager,
            KeyguardVisibility keyguardGate, NonGesturalNavigation navigationModeGate,
            com.android.systemui.statusbar.CommandQueue commandQueue,
            List<com.google.android.systemui.elmyra.actions.Action> exceptions) {
        super(executor);
        mAssistManager = assistManager;
        mDisplayId = context.getDisplayId();
        mExceptions = exceptions;
        mKeyguardGate = keyguardGate;
        mNavigationModeGate = navigationModeGate;
        mGateListener = new Gate.Listener() {
            @Override
            public void onGateChanged(Gate gate) {
                if (gate == mKeyguardGate) {
                    mIsKeyguardShowing = ((com.android.systemui.statusbar.policy.KeyguardStateControllerImpl)
                            mKeyguardGate.mKeyguardStateController).mShowing;
                } else if (gate == mNavigationModeGate) {
                    mIsNavigationGestural = mNavigationModeGate.mCurrentModeIsGestural;
                }
                notifyListener();
            }
        };
        mCommandQueueCallbacks = new com.android.systemui.statusbar.CommandQueue.Callbacks() {
            @Override
            public void setWindowState(int displayId, int window, int state) {
                if (mDisplayId == displayId && window == 2) {
                    boolean hidden = state != 0;
                    if (hidden != mIsNavigationHidden) {
                        mIsNavigationHidden = hidden;
                        notifyListener();
                    }
                }
            }
        };
        mKeyguardGate.setListener(mGateListener);
        mNavigationModeGate.setListener(mGateListener);
        commandQueue.addCallback(mCommandQueueCallbacks);
    }

    @Override
    public boolean isBlocked() {
        if (mIsKeyguardShowing || (mIsNavigationGestural && mAssistManager.mNgaIsAssistant)) {
            return false;
        }
        for (com.google.android.systemui.elmyra.actions.Action action : mExceptions) {
            if (action.isAvailable()) {
                return false;
            }
        }
        return mIsNavigationHidden;
    }

    @Override
    public void onActivate() {
        mKeyguardGate.activate();
        mIsKeyguardShowing = ((com.android.systemui.statusbar.policy.KeyguardStateControllerImpl)
                mKeyguardGate.mKeyguardStateController).mShowing;
        mNavigationModeGate.activate();
        mIsNavigationGestural = mNavigationModeGate.mCurrentModeIsGestural;
    }

    @Override
    public void onDeactivate() {
        mNavigationModeGate.deactivate();
        mIsNavigationGestural = mNavigationModeGate.mCurrentModeIsGestural;
        mKeyguardGate.deactivate();
        mIsKeyguardShowing = ((com.android.systemui.statusbar.policy.KeyguardStateControllerImpl)
                mKeyguardGate.mKeyguardStateController).mShowing;
    }

    @Override
    public String toString() {
        return super.toString() + " [mIsNavigationHidden -> " + mIsNavigationHidden
                + "; mExceptions -> " + mExceptions + "; mIsNavigationGestural -> "
                + mIsNavigationGestural + "; isActiveAssistantNga() -> "
                + mAssistManager.mNgaIsAssistant + "]";
    }
}
