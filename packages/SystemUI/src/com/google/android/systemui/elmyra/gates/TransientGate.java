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

/** Gate that blocks for a short, fixed duration when triggered. */
public abstract class TransientGate extends Gate {
    public final long mBlockDuration;
    public com.android.systemui.util.concurrency.ExecutorImpl.ExecutionToken mCancelReset;
    public final com.android.systemui.util.concurrency.DelayableExecutor mExecutor;
    public boolean mIsBlocking;
    public final java.lang.Runnable mResetGate;

    public TransientGate(com.android.systemui.util.concurrency.DelayableExecutor executor,
            long blockDuration) {
        super(executor);
        mResetGate = new java.lang.Runnable() {
            @Override
            public void run() {
                mIsBlocking = false;
                notifyListener();
            }
        };
        mBlockDuration = blockDuration;
        mExecutor = executor;
    }

    public final void block() {
        mIsBlocking = true;
        notifyListener();
        if (mCancelReset != null) {
            mCancelReset.run();
            mCancelReset = null;
        }
        mCancelReset = mExecutor.executeDelayed(mResetGate, mBlockDuration);
    }

    @Override
    public final boolean isBlocked() {
        return mIsBlocking;
    }
}
