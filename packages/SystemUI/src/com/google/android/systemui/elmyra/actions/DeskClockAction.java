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

package com.google.android.systemui.elmyra.actions;

import android.app.ActivityOptions;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.UserHandle;
import android.provider.Settings;
import android.util.Log;

import java.util.concurrent.Executor;

/** Shared behavior for DeskClock alarm and timer actions. */
public abstract class DeskClockAction extends Action {

    public boolean mAlertFiring;
    public final BroadcastReceiver mAlertReceiver;
    public final Context mContext;
    public boolean mReceiverRegistered;

    protected DeskClockAction(Context context, Executor executor) {
        super(executor, null);
        mContext = context;
        mAlertReceiver =
                new BroadcastReceiver() {
                    @Override
                    public void onReceive(Context receivedContext, Intent intent) {
                        if (getAlertAction().equals(intent.getAction())) {
                            mAlertFiring = true;
                        } else if (getDoneAction().equals(intent.getAction())) {
                            mAlertFiring = false;
                        }
                        notifyListener();
                    }
                };
        updateBroadcastReceiver();

        new com.google.android.systemui.elmyra.UserContentObserver(
                context,
                Settings.Secure.getUriFor("assist_gesture_silence_alerts_enabled"),
                ignored -> updateBroadcastReceiver(),
                true);
    }

    public abstract Intent createDismissIntent();

    public abstract String getAlertAction();

    public abstract String getDoneAction();

    @Override
    public final boolean isAvailable() {
        return mAlertFiring;
    }

    @Override
    public final void onTrigger(com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties detectionProperties) {
        try {
            Intent dismissIntent = createDismissIntent();
            ActivityOptions activityOptions = ActivityOptions.makeBasic();
            activityOptions.setDisallowEnterPictureInPictureWhileLaunching(true);
            dismissIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            dismissIntent.putExtra(
                    Intent.EXTRA_REFERRER,
                    Uri.parse("android-app://" + mContext.getPackageName()));
            mContext.startActivityAsUser(
                    dismissIntent, activityOptions.toBundle(), UserHandle.CURRENT);
        } catch (ActivityNotFoundException e) {
            Log.e("Elmyra/DeskClockAction", "Failed to dismiss alert", e);
        }
        mAlertFiring = false;
        notifyListener();
    }

    @Override
    public String toString() {
        return super.toString() + " [mReceiverRegistered -> " + mReceiverRegistered + "]";
    }

    public final void updateBroadcastReceiver() {
        mAlertFiring = false;
        if (mReceiverRegistered) {
            mContext.unregisterReceiver(mAlertReceiver);
            mReceiverRegistered = false;
        }
        if (Settings.Secure.getIntForUser(
                        mContext.getContentResolver(),
                        "assist_gesture_silence_alerts_enabled",
                        1,
                        -2) != 0) {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction(getAlertAction());
            intentFilter.addAction(getDoneAction());
            mContext.registerReceiverAsUser(
                    mAlertReceiver,
                    UserHandle.CURRENT,
                    intentFilter,
                    "com.android.systemui.permission.SEND_ALERT_BROADCASTS",
                    null,
                    2);
            mReceiverRegistered = true;
        }
        notifyListener();
    }
}
