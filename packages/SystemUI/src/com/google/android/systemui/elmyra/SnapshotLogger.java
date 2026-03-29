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

import android.os.Binder;

import com.android.systemui.Dumpable;
import com.google.android.systemui.elmyra.proto.nano.ChassisProtos;
import com.google.android.systemui.elmyra.proto.nano.SnapshotProtos;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/** Ring buffer for gesture snapshots. */
public final class SnapshotLogger implements Dumpable {

    public final int mSnapshotCapacity;
    public final List<Snapshot> mSnapshots;

    public static final class Snapshot {
        public SnapshotProtos.Snapshot mSnapshot;
        public long mTimestamp;
    }

    public SnapshotLogger(int snapshotCapacity) {
        mSnapshotCapacity = snapshotCapacity;
        mSnapshots = new ArrayList<>(snapshotCapacity);
    }

    public void addSnapshot(SnapshotProtos.Snapshot snapshot, long timestamp) {
        if (mSnapshotCapacity > 0 && mSnapshots.size() == mSnapshotCapacity) {
            mSnapshots.remove(0);
        }
        Snapshot snapshotEntry = new Snapshot();
        snapshotEntry.mSnapshot = snapshot;
        snapshotEntry.mTimestamp = timestamp;
        mSnapshots.add(snapshotEntry);
    }

    @Override
    public void dump(PrintWriter printWriter, String[] args) {
        long token = Binder.clearCallingIdentity();
        try {
            dumpInternal(printWriter);
        } finally {
            Binder.restoreCallingIdentity(token);
        }
    }

    public void dumpInternal(PrintWriter printWriter) {
        printWriter.println("Dumping Elmyra Snapshots");
        for (int i = 0; i < mSnapshots.size(); i++) {
            Snapshot snapshotEntry = mSnapshots.get(i);
            SnapshotProtos.Snapshot snapshot = snapshotEntry.mSnapshot;
            printWriter.println("SystemTime: " + snapshotEntry.mTimestamp);
            printWriter.println("Snapshot: " + i);
            printWriter.print("header {");
            printWriter.print("  identifier: " + snapshot.header.identifier);
            printWriter.print("  gesture_type: " + snapshot.header.gestureType);
            printWriter.print("  feedback: " + snapshot.header.feedback);
            printWriter.print("}");
            for (int j = 0; j < snapshot.events.length; j++) {
                printWriter.print("events {");
                SnapshotProtos.Event event = snapshot.events[j];
                if (event.typesCase_ == 2) {
                    printWriter.print("  gesture_stage: " + ((Integer) event.types_).intValue());
                } else if (event.typesCase_ == 1) {
                    ChassisProtos.SensorEvent sensorEvent = (ChassisProtos.SensorEvent) event.types_;
                    printWriter.print("  sensor_event {");
                    printWriter.print("    timestamp: " + sensorEvent.timestamp);
                    for (float value : sensorEvent.values) {
                        printWriter.print("    values: " + value);
                    }
                    printWriter.print("  }");
                }
                printWriter.print("}");
            }
            printWriter.println("sensitivity_setting: " + snapshot.sensitivitySetting);
            printWriter.println();
        }
        mSnapshots.clear();
        printWriter.println("Finished Dumping Elmyra Snapshots");
    }
}
