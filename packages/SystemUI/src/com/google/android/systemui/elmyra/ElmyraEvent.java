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

import com.android.internal.logging.UiEventLogger.UiEventEnum;

/** UI event constants for Elmyra gesture logging. */
public enum ElmyraEvent implements UiEventEnum {

    ELMYRA_PRIMED(559),
    ELMYRA_RELEASED(560),
    ELMYRA_TRIGGERED_AP_SUSPENDED(561),
    ELMYRA_TRIGGERED_SCREEN_OFF(575),
    ELMYRA_TRIGGERED_SCREEN_ON(576);

    private final int mId;

    ElmyraEvent(int id) {
        mId = id;
    }

    @Override
    public int getId() {
        return mId;
    }
}
