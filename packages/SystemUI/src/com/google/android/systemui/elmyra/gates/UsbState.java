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

/** Transient gate that blocks when USB state changes. */
public final class UsbState extends TransientGate {
    public final android.content.Context mContext;
    public boolean mUsbConnected;
    public final android.content.BroadcastReceiver mUsbReceiver;

    public UsbState(android.content.Context context,
            com.android.systemui.util.concurrency.DelayableExecutor executor, int blockDuration) {
        super(executor, blockDuration);
        mContext = context;
        mUsbReceiver = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context context, android.content.Intent intent) {
                boolean connected = intent.getBooleanExtra("connected", false);
                if (connected != mUsbConnected) {
                    mUsbConnected = connected;
                    block();
                }
            }
        };
    }

    @Override
    public void onActivate() {
        android.content.IntentFilter intentFilter =
                new android.content.IntentFilter("android.hardware.usb.action.USB_STATE");
        android.content.Intent stickyIntent = mContext.registerReceiver(null, intentFilter);
        if (stickyIntent != null) {
            mUsbConnected = stickyIntent.getBooleanExtra("connected", false);
        }
        mContext.registerReceiver(mUsbReceiver, intentFilter);
    }

    @Override
    public void onDeactivate() {
        mContext.unregisterReceiver(mUsbReceiver);
    }
}
