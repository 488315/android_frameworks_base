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
import android.os.ServiceManager;

import com.android.internal.app.AssistUtils;
import com.android.internal.widget.ILockSettings;
import com.android.systemui.assist.AssistLogger;
import com.android.systemui.assist.AssistManager;
import com.android.systemui.assist.AssistModule;
import com.android.systemui.dagger.SysUISingleton;
import com.android.systemui.topwindoweffects.data.repository.InvocationEffectEnabler;
import com.google.android.systemui.assist.uihints.AssistantPresenceHandler;
import com.google.android.systemui.assist.uihints.GoBackHandler;
import com.google.android.systemui.assist.uihints.NavBarFadeController;
import com.google.android.systemui.assist.uihints.NgaMessageHandler;
import com.google.android.systemui.assist.uihints.SwipeHandler;

import java.util.Optional;
import java.util.Set;

import dagger.Binds;
import dagger.Module;
import dagger.Provides;
import dagger.multibindings.IntoSet;
import dagger.multibindings.Multibinds;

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

    /** Provide AssistUtils which has no @Inject constructor. */
    @Provides
    @SysUISingleton
    static AssistUtils provideAssistUtils(Context context) {
        return new AssistUtils(context);
    }

    /** Provide ILockSettings for OpaEnabledSettings. */
    @Provides
    @SysUISingleton
    static ILockSettings provideILockSettings() {
        return ILockSettings.Stub.asInterface(
                ServiceManager.getService("lock_settings"));
    }

    /**
     * Provide an empty Optional for InvocationEffectEnabler; the assist UI does not
     * require the top-window squeeze effect on this device.
     */
    @Provides
    @SysUISingleton
    static Optional<InvocationEffectEnabler> provideInvocationEffectEnabler() {
        return Optional.empty();
    }

    /** Contribute AssistantPresenceHandler to the ConfigInfoListener set. */
    @Binds
    @IntoSet
    abstract NgaMessageHandler.ConfigInfoListener bindAssistantPresenceHandler(
            AssistantPresenceHandler impl);

    /** Declare an empty GoBackHandler set (no handlers needed on this device). */
    @Multibinds
    abstract Set<GoBackHandler> goBackHandlers();

    /** Declare an empty SwipeHandler set (no handlers needed on this device). */
    @Multibinds
    abstract Set<SwipeHandler> swipeHandlers();

    /** Contribute the NavBarFadeController to its listener set. */
    @Binds
    @IntoSet
    abstract NavBarFadeController bindNavBarFadeController(NavBarFadeController impl);
}
