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

package com.google.android.systemui.assist.uihints;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.view.WindowManager;

import com.android.systemui.res.R;

import javax.inject.Inject;

/** Holds the assist overlay root view and window attachment state. */
public final class OverlayUiHost {
    public boolean mAttached;
    public WindowManager.LayoutParams mLayoutParams;
    public AssistUIView mRoot;
    public WindowManager mWindowManager;

    @Inject
    public OverlayUiHost(Context context, WindowManager windowManager) {
        mAttached = false;
        mRoot = (AssistUIView) LayoutInflater.from(context).inflate(R.layout.assist_ui,
                (ViewGroup) null, false);
        mWindowManager = windowManager;
    }
}
