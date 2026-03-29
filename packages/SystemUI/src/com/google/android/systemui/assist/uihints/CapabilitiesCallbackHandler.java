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

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import java.util.ArrayList;

import javax.inject.Inject;

/** Sends NGA capability information back to the client. */
public final class CapabilitiesCallbackHandler implements NgaMessageHandler.ConfigInfoListener {
    private final Context mContext;

    @Inject
    public CapabilitiesCallbackHandler(Context context) {
        mContext = context;
    }

    @Override
    public void onConfigInfo(NgaMessageHandler.ConfigInfo configInfo) {
        PendingIntent callback = configInfo.capabilitiesCallback;
        if (callback == null) {
            return;
        }

        Intent intent = new Intent();
        ArrayList<CharSequence> capabilities = new ArrayList<>();
        capabilities.add("config/nga_is_assistant");
        capabilities.add("config/capabilities_callback");
        capabilities.add("go_back");
        capabilities.add("swipe/swipe_action");
        capabilities.add("gesture_nav_bar_visible/visible");
        intent.putCharSequenceArrayListExtra("capabilities", capabilities);
        try {
            callback.send(mContext, 0, intent);
        } catch (PendingIntent.CanceledException e) {
            Log.e("CapabilitiesCallbackHandler", "Pending intent canceled", e);
        }
    }
}
