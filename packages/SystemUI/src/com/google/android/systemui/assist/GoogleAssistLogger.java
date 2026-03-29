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

import com.android.internal.app.AssistUtils;
import com.android.internal.logging.UiEventLogger;
import com.android.systemui.assist.AssistLogger;
import com.android.systemui.assist.PhoneStateMonitor;
import com.android.systemui.settings.UserTracker;
import com.google.android.systemui.assist.uihints.AssistantPresenceHandler;

import javax.inject.Inject;

/** Google-specific extension of {@link AssistLogger} that tracks assistant presence. */
public final class GoogleAssistLogger extends AssistLogger {

    private final AssistantPresenceHandler mAssistantPresenceHandler;

    @Inject
    public GoogleAssistLogger(Context context, UiEventLogger uiEventLogger,
            AssistUtils assistUtils, PhoneStateMonitor phoneStateMonitor,
            UserTracker userTracker, AssistantPresenceHandler assistantPresenceHandler) {
        super(context, uiEventLogger, assistUtils, phoneStateMonitor, userTracker);
        mAssistantPresenceHandler = assistantPresenceHandler;
    }
}
