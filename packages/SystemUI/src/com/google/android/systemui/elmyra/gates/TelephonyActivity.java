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

package com.google.android.systemui.elmyra.gates;

/** Gate that blocks while the phone is in an active call. */
public final class TelephonyActivity extends Gate {
    public boolean mIsCallBlocked;
    public final android.telephony.TelephonyCallback.CallStateListener mPhoneStateListener;
    public final com.android.systemui.telephony.TelephonyListenerManager mTelephonyListenerManager;
    public final android.telephony.TelephonyManager mTelephonyManager;

    public TelephonyActivity(java.util.concurrent.Executor executor,
            com.android.systemui.telephony.TelephonyListenerManager telephonyListenerManager,
            android.telephony.TelephonyManager telephonyManager) {
        super(executor);
        mTelephonyListenerManager = telephonyListenerManager;
        mTelephonyManager = telephonyManager;
        mPhoneStateListener = new android.telephony.TelephonyCallback.CallStateListener() {
            @Override
            public void onCallStateChanged(int state) {
                boolean isBlocked = state == android.telephony.TelephonyManager.CALL_STATE_OFFHOOK;
                if (isBlocked != mIsCallBlocked) {
                    mIsCallBlocked = isBlocked;
                    notifyListener();
                }
            }
        };
    }

    @Override
    public boolean isBlocked() {
        return mIsCallBlocked;
    }

    @Override
    public void onActivate() {
        mIsCallBlocked = mTelephonyManager.getCallState()
                == android.telephony.TelephonyManager.CALL_STATE_OFFHOOK;
        mTelephonyListenerManager.addCallStateListener(mPhoneStateListener);
    }

    @Override
    public void onDeactivate() {
        mTelephonyListenerManager.removeCallStateListener(mPhoneStateListener);
    }
}
