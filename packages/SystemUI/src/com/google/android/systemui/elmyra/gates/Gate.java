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

import java.util.concurrent.Executor;

/** Base class for conditions that gate gesture triggering. */
public abstract class Gate {

    /** Notified when this gate's blocked state changes. */
    public interface Listener {
        void onGateChanged(Gate gate);
    }

    private boolean mActive = false;
    private Listener mListener;
    private final Executor mNotifyExecutor;

    protected Gate(Executor notifyExecutor) {
        mNotifyExecutor = notifyExecutor;
    }

    public final void activate() {
        if (mActive) return;
        mActive = true;
        onActivate();
    }

    public final void deactivate() {
        if (!mActive) return;
        mActive = false;
        onDeactivate();
    }

    public abstract boolean isBlocked();

    public final boolean isBlocking() {
        return mActive && isBlocked();
    }

    public final void notifyListener() {
        if (!mActive || mListener == null) return;
        final Gate self = this;
        mNotifyExecutor.execute(() -> mListener.onGateChanged(self));
    }

    public final void setListener(Listener listener) {
        mListener = listener;
    }

    public abstract void onActivate();

    public abstract void onDeactivate();

    @Override
    public String toString() {
        return getClass().getSimpleName();
    }
}
