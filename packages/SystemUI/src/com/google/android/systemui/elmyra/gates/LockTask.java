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

/** Gate that blocks while the device is locked into task mode. */
public final class LockTask extends Gate {
    public boolean mIsBlocked;
    public final com.android.systemui.shared.system.TaskStackChangeListener mTaskStackListener;

    public LockTask(java.util.concurrent.Executor executor) {
        super(executor);
        mTaskStackListener = new com.android.systemui.shared.system.TaskStackChangeListener() {
            @Override
            public void onLockTaskModeChanged(int mode) {
                android.util.Log.d("Elmyra/LockTask", "Mode: " + mode);
                mIsBlocked = mode != 0;
                notifyListener();
            }
        };
    }

    @Override
    public boolean isBlocked() {
        return mIsBlocked;
    }

    @Override
    public void onActivate() {
        com.android.systemui.shared.system.TaskStackChangeListeners.getInstance()
                .registerTaskStackListener(mTaskStackListener);
    }

    @Override
    public void onDeactivate() {
        com.android.systemui.shared.system.TaskStackChangeListeners.getInstance()
                .unregisterTaskStackListener(mTaskStackListener);
    }
}
