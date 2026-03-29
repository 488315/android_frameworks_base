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

import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.provider.Settings;

import com.android.internal.app.AssistUtils;

import java.util.HashSet;
import java.util.Set;

import javax.inject.Inject;

/** Tracks whether Google and NGA are eligible to act as the assistant. */
public final class AssistantPresenceHandler implements NgaMessageHandler.ConfigInfoListener {
    private static final String SETTINGS_KEY_NGA_IS_ASSISTANT =
            "com.google.android.systemui.assist.uihints.NGA_IS_ASSISTANT";
    private static final String GOOGLE_VOICE_INTERACTION_SERVICE =
            "com.google.android.googlequicksearchbox/com.google.android.voiceinteraction.GsaVoiceInteractionService";

    public interface Listener {
        void onAssistantPresenceChanged(boolean isGoogleAssistant, boolean isNgaAssistant);
    }

    public AssistUtils mAssistUtils;
    public Set<Listener> mAssistantPresenceChangeListeners;
    public ContentResolver mContentResolver;
    public boolean mGoogleIsAssistant;
    public boolean mNgaIsAssistant;

    @Inject
    public AssistantPresenceHandler(Context context, AssistUtils assistUtils) {
        mAssistantPresenceChangeListeners = new HashSet<>();
        mContentResolver = context.getContentResolver();
        mAssistUtils = assistUtils;
        mNgaIsAssistant = Settings.Secure.getInt(mContentResolver, SETTINGS_KEY_NGA_IS_ASSISTANT,
                0) != 0;
    }

    @Override
    public void onConfigInfo(NgaMessageHandler.ConfigInfo configInfo) {
        ComponentName assistComponentForUser = mAssistUtils.getAssistComponentForUser(-2);
        boolean googleIsAssistant = assistComponentForUser != null
                && GOOGLE_VOICE_INTERACTION_SERVICE.equals(assistComponentForUser.flattenToString());
        updateAssistantPresence(googleIsAssistant, configInfo.ngaIsAssistant);
    }

    public void addListener(Listener listener) {
        mAssistantPresenceChangeListeners.add(listener);
    }

    public void removeListener(Listener listener) {
        mAssistantPresenceChangeListeners.remove(listener);
    }

    public void updateAssistantPresence(boolean googleIsAssistant, boolean ngaIsAssistant) {
        boolean combinedNgaIsAssistant = googleIsAssistant && ngaIsAssistant;
        if (mGoogleIsAssistant == googleIsAssistant && mNgaIsAssistant == combinedNgaIsAssistant) {
            return;
        }

        mGoogleIsAssistant = googleIsAssistant;
        mNgaIsAssistant = combinedNgaIsAssistant;
        Settings.Secure.putInt(mContentResolver, SETTINGS_KEY_NGA_IS_ASSISTANT,
                combinedNgaIsAssistant ? 1 : 0);
        for (Listener listener : new HashSet<>(mAssistantPresenceChangeListeners)) {
            listener.onAssistantPresenceChanged(mGoogleIsAssistant, mNgaIsAssistant);
        }
    }
}
