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

package com.google.android.systemui.elmyra;

import android.content.Context;

/** Snapshot logging limits and capture timing. */
public final class SnapshotConfiguration {

    public final int mCompleteGestures;
    public final int mIncompleteGestures;
    public final int mSnapshotDelayAfterGesture;

    public SnapshotConfiguration(Context context) {
        mCompleteGestures =
                context.getResources().getInteger(
                        com.android.wm.shell.R.integer.elmyra_snapshot_logger_gesture_size);
        mIncompleteGestures =
                context.getResources().getInteger(
                        com.android.wm.shell.R.integer.elmyra_snapshot_logger_incomplete_gesture_size);
        mSnapshotDelayAfterGesture =
                context.getResources().getInteger(
                        com.android.wm.shell.R.integer.elmyra_snapshot_gesture_delay_ms);
    }
}
