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

import android.content.Context;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;

import androidx.annotation.Nullable;

import com.android.systemui.telephony.TelephonyListenerManager;
import com.google.android.systemui.elmyra.feedback.FeedbackEffect;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.List;
import java.util.concurrent.Executor;

/** Silences an incoming ringing call. */
public final class SilenceCall extends Action {

    public Context mContext;
    public boolean mIsPhoneRinging;
    public TelephonyCallback.CallStateListener mPhoneStateListener;
    public boolean mSilenceSettingEnabled;
    public TelecomManager mTelecomManager;
    public TelephonyListenerManager mTelephonyListenerManager;
    public TelephonyManager mTelephonyManager;

    public SilenceCall(Executor executor, @Nullable List<FeedbackEffect> feedbackEffects) {
        super(executor, feedbackEffects);
        mPhoneStateListener =
                new TelephonyCallback.CallStateListener() {
                    @Override
                    public void onCallStateChanged(int state) {
                        boolean ringing = state == TelephonyManager.CALL_STATE_RINGING;
                        if (mIsPhoneRinging != ringing) {
                            mIsPhoneRinging = ringing;
                            notifyListener();
                        }
                    }
                };
    }

    @Override
    public boolean isAvailable() {
        return mSilenceSettingEnabled && mIsPhoneRinging;
    }

    @Override
    public void onTrigger(@Nullable DetectionProperties detectionProperties) {
        mTelecomManager.silenceRinger();
    }

    @Override
    public String toString() {
        return super.toString() + " [mSilenceSettingEnabled -> " + mSilenceSettingEnabled + "]";
    }

    public void updatePhoneStateListener() {
        boolean enabled =
                Settings.Secure.getIntForUser(
                        mContext.getContentResolver(),
                        "assist_gesture_silence_alerts_enabled",
                        1,
                        -2)
                        != 0;
        if (enabled != mSilenceSettingEnabled) {
            mSilenceSettingEnabled = enabled;
            if (enabled) {
                mTelephonyListenerManager.addCallStateListener(mPhoneStateListener);
            } else {
                mTelephonyListenerManager.removeCallStateListener(mPhoneStateListener);
            }
            mIsPhoneRinging = mTelephonyManager.getCallState() == TelephonyManager.CALL_STATE_RINGING;
            notifyListener();
        }
    }
}
