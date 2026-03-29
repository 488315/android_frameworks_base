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

package com.google.android.systemui.elmyra.actions;

import android.content.Context;
import android.content.Intent;

import javax.inject.Inject;

import java.util.concurrent.Executor;

/** Dismisses a running DeskClock timer. */
public final class DismissTimer extends DeskClockAction {

    @Inject
    @Inject
    public DismissTimer(Context context, Executor executor) {
        super(context, executor);
    }

    @Override
    public Intent createDismissIntent() {
        return new Intent("android.intent.action.DISMISS_TIMER");
    }

    @Override
    public String getAlertAction() {
        return "com.google.android.deskclock.action.TIMER_ALERT";
    }

    @Override
    public String getDoneAction() {
        return "com.google.android.deskclock.action.TIMER_DONE";
    }
}
