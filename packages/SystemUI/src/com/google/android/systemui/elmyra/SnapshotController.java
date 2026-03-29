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

import android.os.Handler;
import android.os.Looper;
import android.os.Message;

import com.google.android.systemui.elmyra.proto.nano.SnapshotProtos;
import com.google.android.systemui.elmyra.sensors.CHREGestureSensor;
import com.google.android.systemui.elmyra.sensors.GestureSensor;
import com.google.protobuf.nano.MessageNano;

import java.util.Random;

/** Schedules delayed snapshot captures around gesture state changes. */
public final class SnapshotController implements GestureSensor.Listener {

    public final Handler mHandler;
    public int mLastGestureStage;
    public final int mSnapshotDelayAfterGesture;
    public CHREGestureSensor mSnapshotSensor;

    public SnapshotController(int snapshotDelayAfterGesture) {
        mSnapshotDelayAfterGesture = snapshotDelayAfterGesture;
        mHandler =
                new Handler(Looper.getMainLooper()) {
                    @Override
                    public void handleMessage(Message message) {
                        if (message.what != 1) {
                            return;
                        }
                        SnapshotProtos.SnapshotHeader snapshotHeader =
                                (SnapshotProtos.SnapshotHeader) message.obj;
                        CHREGestureSensor snapshotSensor = mSnapshotSensor;
                        if (snapshotSensor != null) {
                            snapshotSensor.sendMessageToNanoApp(
                                    203, MessageNano.toByteArray(snapshotHeader));
                        }
                    }
                };
    }

    @Override
    public void onGestureDetected(GestureSensor.DetectionProperties detectionProperties) {
        SnapshotProtos.SnapshotHeader snapshotHeader = new SnapshotProtos.SnapshotHeader();
        snapshotHeader.gestureType = 1;
        snapshotHeader.identifier =
                detectionProperties != null ? detectionProperties.mActionId : 0L;
        mLastGestureStage = 0;
        mHandler.sendMessageDelayed(mHandler.obtainMessage(1, snapshotHeader), mSnapshotDelayAfterGesture);
    }

    @Override
    public void onGestureProgress(float progress, int stage) {
        if (mLastGestureStage == 2 && stage != 2) {
            SnapshotProtos.SnapshotHeader snapshotHeader = new SnapshotProtos.SnapshotHeader();
            snapshotHeader.identifier = new Random().nextLong();
            snapshotHeader.gestureType = 2;
            CHREGestureSensor snapshotSensor = mSnapshotSensor;
            if (snapshotSensor != null) {
                snapshotSensor.sendMessageToNanoApp(203, MessageNano.toByteArray(snapshotHeader));
            }
        }
        mLastGestureStage = stage;
    }
}
