/*
 * Copyright (C) 2026 The LineageOS Project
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

package com.android.systemui.doze;

import android.content.Context;

import com.samsung.android.aod.AODManager;
import com.android.systemui.dagger.qualifiers.Application;

import javax.inject.Inject;

/** Simple SystemUI wrapper around Samsung's framework AOD binder client. */
public final class AODManagerWrapper {
    private final Context mContext;

    @Inject
    public AODManagerWrapper(@Application Context context) {
        mContext = context;
    }

    public AODManager getService() {
        return AODManager.getInstance(mContext);
    }
}
