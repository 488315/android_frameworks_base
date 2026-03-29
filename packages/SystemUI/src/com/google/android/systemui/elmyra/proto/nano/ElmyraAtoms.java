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
package com.google.android.systemui.elmyra.proto.nano;

public final class ElmyraAtoms$ElmyraSnapshot extends com.google.protobuf.nano.MessageNano {
    public com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot snapshot = null;
    public com.google.android.systemui.elmyra.proto.nano.ChassisProtos$Chassis chassis = null;

    public ElmyraAtoms$ElmyraSnapshot() {
        this.cachedSize = -1;
    }

    @Override
    public final int computeSerializedSize() {
        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot snapshotProtos$Snapshot = this.snapshot;
        int iComputeMessageSize = snapshotProtos$Snapshot != null ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(1, snapshotProtos$Snapshot) : 0;
        com.google.android.systemui.elmyra.proto.nano.ChassisProtos$Chassis chassisProtos$Chassis = this.chassis;
        return chassisProtos$Chassis != null ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(2, chassisProtos$Chassis) + iComputeMessageSize : iComputeMessageSize;
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            if (tag == 10) {
                if (this.snapshot == null) {
                    this.snapshot = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot();
                }
                codedInputByteBufferNano.readMessage(this.snapshot);
            } else if (tag == 18) {
                if (this.chassis == null) {
                    this.chassis = new com.google.android.systemui.elmyra.proto.nano.ChassisProtos$Chassis();
                }
                codedInputByteBufferNano.readMessage(this.chassis);
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) {
        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot snapshotProtos$Snapshot = this.snapshot;
        if (snapshotProtos$Snapshot != null) {
            codedOutputByteBufferNano.writeMessage(1, snapshotProtos$Snapshot);
        }
        com.google.android.systemui.elmyra.proto.nano.ChassisProtos$Chassis chassisProtos$Chassis = this.chassis;
        if (chassisProtos$Chassis != null) {
            codedOutputByteBufferNano.writeMessage(2, chassisProtos$Chassis);
        }
    }
}
