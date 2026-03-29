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

/** Transient gate that blocks after a specific hardware key press. */
public final class SystemKeyPress extends TransientGate {
    public final int[] mBlockingKeys;
    public final com.android.systemui.statusbar.CommandQueue mCommandQueue;
    public final com.android.systemui.statusbar.CommandQueue.Callbacks mCommandQueueCallbacks;

    public SystemKeyPress(com.android.systemui.util.concurrency.DelayableExecutor executor,
            long blockDuration, com.android.systemui.statusbar.CommandQueue commandQueue,
            int[] blockingKeys) {
        super(executor, blockDuration);
        mBlockingKeys = blockingKeys;
        mCommandQueue = commandQueue;
        mCommandQueueCallbacks = new com.android.systemui.statusbar.CommandQueue.Callbacks() {
            @Override
            public void handleSystemKey(android.view.KeyEvent keyEvent) {
                for (int blockingKey : mBlockingKeys) {
                    if (blockingKey == keyEvent.getKeyCode()) {
                        block();
                        return;
                    }
                }
            }
        };
    }

    @Override
    public void onActivate() {
        mCommandQueue.addCallback(mCommandQueueCallbacks);
    }

    @Override
    public void onDeactivate() {
        mCommandQueue.removeCallback(mCommandQueueCallbacks);
    }
}
