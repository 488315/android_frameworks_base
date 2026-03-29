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

import com.android.systemui.assist.AssistLogger;
import com.android.systemui.assist.AssistManager;
import com.android.systemui.assist.AssistModule;
import com.android.systemui.dagger.SysUISingleton;

import dagger.Binds;
import dagger.Module;

/**
 * Dagger module that replaces the AOSP AssistModule with Google-specific bindings,
 * providing AssistManagerGoogle and GoogleAssistLogger in place of their AOSP counterparts.
 */
@Module
public abstract class GoogleAssistModule extends AssistModule {

    @Binds
    @SysUISingleton
    abstract AssistManager bindAssistManager(AssistManagerGoogle impl);

    @Binds
    @SysUISingleton
    abstract AssistLogger bindAssistLogger(GoogleAssistLogger impl);
}
