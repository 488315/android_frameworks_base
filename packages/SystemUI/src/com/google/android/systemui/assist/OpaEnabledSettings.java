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

package com.google.android.systemui.assist;

import android.content.Context;

import com.android.internal.widget.ILockSettings;

import javax.inject.Inject;

/** Holds context and lock settings for OPA enabled state management. */
public final class OpaEnabledSettings {

    final Context mContext;
    final ILockSettings mLockSettings;

    @Inject
    public OpaEnabledSettings(Context context, ILockSettings lockSettings) {
        mContext = context;
        mLockSettings = lockSettings;
    }
}
