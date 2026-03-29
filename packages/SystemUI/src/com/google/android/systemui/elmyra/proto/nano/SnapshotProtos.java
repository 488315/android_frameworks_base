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

public final class SnapshotProtos$Event extends com.google.protobuf.nano.MessageNano {
    public static volatile com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[] _emptyArray;
    public int typesCase_ = 0;
    public java.lang.Object types_ = null;

    public SnapshotProtos$Event() {
        this.cachedSize = -1;
    }

    @Override
    public final int computeSerializedSize() {
        int iComputeMessageSize = this.typesCase_ == 1 ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(1, (com.google.protobuf.nano.MessageNano) this.types_) : 0;
        if (this.typesCase_ != 2) {
            return iComputeMessageSize;
        }
        return com.google.protobuf.nano.CodedOutputByteBufferNano.computeRawVarint32Size(((java.lang.Integer) this.types_).intValue()) + com.google.protobuf.nano.CodedOutputByteBufferNano.computeTagSize(2) + iComputeMessageSize;
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            if (tag == 10) {
                if (this.typesCase_ != 1) {
                    this.types_ = new com.google.android.systemui.elmyra.proto.nano.ChassisProtos$SensorEvent();
                }
                codedInputByteBufferNano.readMessage((com.google.protobuf.nano.MessageNano) this.types_);
                this.typesCase_ = 1;
            } else if (tag == 16) {
                this.types_ = java.lang.Integer.valueOf(codedInputByteBufferNano.readRawVarint32());
                this.typesCase_ = 2;
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) {
        if (this.typesCase_ == 1) {
            codedOutputByteBufferNano.writeMessage(1, (com.google.protobuf.nano.MessageNano) this.types_);
        }
        if (this.typesCase_ == 2) {
            int iIntValue = ((java.lang.Integer) this.types_).intValue();
            codedOutputByteBufferNano.writeTag(2, 0);
            codedOutputByteBufferNano.writeRawVarint32(iIntValue);
        }
    }
}

public final class SnapshotProtos$Snapshot extends com.google.protobuf.nano.MessageNano {
    public static volatile com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[] _emptyArray;
    public com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[] events;
    public com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$SnapshotHeader header = null;
    public float sensitivitySetting;

    public SnapshotProtos$Snapshot() {
        if (com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event._emptyArray == null) {
            synchronized (com.google.protobuf.nano.InternalNano.LAZY_INIT_LOCK) {
                try {
                    if (com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event._emptyArray == null) {
                        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event._emptyArray = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[0];
                    }
                } finally {
                }
            }
        }
        this.events = com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event._emptyArray;
        this.sensitivitySetting = 0.0f;
        this.cachedSize = -1;
    }

    @Override
    public final int computeSerializedSize() {
        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$SnapshotHeader snapshotProtos$SnapshotHeader = this.header;
        int i = 0;
        int iComputeMessageSize = snapshotProtos$SnapshotHeader != null ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(1, snapshotProtos$SnapshotHeader) : 0;
        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[] snapshotProtos$EventArr = this.events;
        if (snapshotProtos$EventArr != null && snapshotProtos$EventArr.length > 0) {
            while (true) {
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[] snapshotProtos$EventArr2 = this.events;
                if (i >= snapshotProtos$EventArr2.length) {
                    break;
                }
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event snapshotProtos$Event = snapshotProtos$EventArr2[i];
                if (snapshotProtos$Event != null) {
                    iComputeMessageSize = com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(2, snapshotProtos$Event) + iComputeMessageSize;
                }
                i++;
            }
        }
        return java.lang.Float.floatToIntBits(this.sensitivitySetting) != java.lang.Float.floatToIntBits(0.0f) ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(3) + iComputeMessageSize : iComputeMessageSize;
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            if (tag == 10) {
                if (this.header == null) {
                    this.header = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$SnapshotHeader();
                }
                codedInputByteBufferNano.readMessage(this.header);
            } else if (tag == 18) {
                int repeatedFieldArrayLength = com.google.protobuf.nano.WireFormatNano.getRepeatedFieldArrayLength(codedInputByteBufferNano, 18);
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[] snapshotProtos$EventArr = this.events;
                int length = snapshotProtos$EventArr == null ? 0 : snapshotProtos$EventArr.length;
                int i = repeatedFieldArrayLength + length;
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[] snapshotProtos$EventArr2 = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[i];
                if (length != 0) {
                    java.lang.System.arraycopy(snapshotProtos$EventArr, 0, snapshotProtos$EventArr2, 0, length);
                }
                while (length < i - 1) {
                    com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event snapshotProtos$Event = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event();
                    snapshotProtos$EventArr2[length] = snapshotProtos$Event;
                    codedInputByteBufferNano.readMessage(snapshotProtos$Event);
                    codedInputByteBufferNano.readTag();
                    length++;
                }
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event snapshotProtos$Event2 = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event();
                snapshotProtos$EventArr2[length] = snapshotProtos$Event2;
                codedInputByteBufferNano.readMessage(snapshotProtos$Event2);
                this.events = snapshotProtos$EventArr2;
            } else if (tag == 29) {
                this.sensitivitySetting = codedInputByteBufferNano.readFloat();
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) throws com.google.protobuf.nano.CodedOutputByteBufferNano.OutOfSpaceException {
        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$SnapshotHeader snapshotProtos$SnapshotHeader = this.header;
        if (snapshotProtos$SnapshotHeader != null) {
            codedOutputByteBufferNano.writeMessage(1, snapshotProtos$SnapshotHeader);
        }
        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[] snapshotProtos$EventArr = this.events;
        if (snapshotProtos$EventArr != null && snapshotProtos$EventArr.length > 0) {
            int i = 0;
            while (true) {
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event[] snapshotProtos$EventArr2 = this.events;
                if (i >= snapshotProtos$EventArr2.length) {
                    break;
                }
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Event snapshotProtos$Event = snapshotProtos$EventArr2[i];
                if (snapshotProtos$Event != null) {
                    codedOutputByteBufferNano.writeMessage(2, snapshotProtos$Event);
                }
                i++;
            }
        }
        if (java.lang.Float.floatToIntBits(this.sensitivitySetting) != java.lang.Float.floatToIntBits(0.0f)) {
            codedOutputByteBufferNano.writeFloat(this.sensitivitySetting, 3);
        }
    }
}

public final class SnapshotProtos$SnapshotHeader extends com.google.protobuf.nano.MessageNano {
    public long identifier = 0;
    public int gestureType = 0;
    public int feedback = 0;

    public SnapshotProtos$SnapshotHeader() {
        this.cachedSize = -1;
    }

    @Override
    public final int computeSerializedSize() {
        long j = this.identifier;
        int iComputeRawVarint64Size = j != 0 ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeRawVarint64Size(j) + com.google.protobuf.nano.CodedOutputByteBufferNano.computeTagSize(1) : 0;
        int i = this.gestureType;
        if (i != 0) {
            iComputeRawVarint64Size += com.google.protobuf.nano.CodedOutputByteBufferNano.computeInt32Size(2, i);
        }
        int i2 = this.feedback;
        return i2 != 0 ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeInt32Size(3, i2) + iComputeRawVarint64Size : iComputeRawVarint64Size;
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            if (tag == 8) {
                this.identifier = codedInputByteBufferNano.readRawVarint64();
            } else if (tag == 16) {
                int rawVarint32 = codedInputByteBufferNano.readRawVarint32();
                if (rawVarint32 == 0 || rawVarint32 == 1 || rawVarint32 == 2 || rawVarint32 == 3 || rawVarint32 == 4) {
                    this.gestureType = rawVarint32;
                }
            } else if (tag == 24) {
                int rawVarint322 = codedInputByteBufferNano.readRawVarint32();
                if (rawVarint322 == 0 || rawVarint322 == 1 || rawVarint322 == 2) {
                    this.feedback = rawVarint322;
                }
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) {
        long j = this.identifier;
        if (j != 0) {
            codedOutputByteBufferNano.writeTag(1, 0);
            codedOutputByteBufferNano.writeRawVarint64(j);
        }
        int i = this.gestureType;
        if (i != 0) {
            codedOutputByteBufferNano.writeInt32(2, i);
        }
        int i2 = this.feedback;
        if (i2 != 0) {
            codedOutputByteBufferNano.writeInt32(3, i2);
        }
    }
}

public final class SnapshotProtos$Snapshots extends com.google.protobuf.nano.MessageNano {
    public com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[] snapshots;

    public SnapshotProtos$Snapshots() {
        if (com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot._emptyArray == null) {
            synchronized (com.google.protobuf.nano.InternalNano.LAZY_INIT_LOCK) {
                try {
                    if (com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot._emptyArray == null) {
                        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot._emptyArray = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[0];
                    }
                } finally {
                }
            }
        }
        this.snapshots = com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot._emptyArray;
        this.cachedSize = -1;
    }

    @Override
    public final int computeSerializedSize() {
        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[] snapshotProtos$SnapshotArr = this.snapshots;
        int i = 0;
        if (snapshotProtos$SnapshotArr == null || snapshotProtos$SnapshotArr.length <= 0) {
            return 0;
        }
        int iComputeMessageSize = 0;
        while (true) {
            com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[] snapshotProtos$SnapshotArr2 = this.snapshots;
            if (i >= snapshotProtos$SnapshotArr2.length) {
                return iComputeMessageSize;
            }
            com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot snapshotProtos$Snapshot = snapshotProtos$SnapshotArr2[i];
            if (snapshotProtos$Snapshot != null) {
                iComputeMessageSize = com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(1, snapshotProtos$Snapshot) + iComputeMessageSize;
            }
            i++;
        }
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            if (tag == 10) {
                int repeatedFieldArrayLength = com.google.protobuf.nano.WireFormatNano.getRepeatedFieldArrayLength(codedInputByteBufferNano, 10);
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[] snapshotProtos$SnapshotArr = this.snapshots;
                int length = snapshotProtos$SnapshotArr == null ? 0 : snapshotProtos$SnapshotArr.length;
                int i = repeatedFieldArrayLength + length;
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[] snapshotProtos$SnapshotArr2 = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[i];
                if (length != 0) {
                    java.lang.System.arraycopy(snapshotProtos$SnapshotArr, 0, snapshotProtos$SnapshotArr2, 0, length);
                }
                while (length < i - 1) {
                    com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot snapshotProtos$Snapshot = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot();
                    snapshotProtos$SnapshotArr2[length] = snapshotProtos$Snapshot;
                    codedInputByteBufferNano.readMessage(snapshotProtos$Snapshot);
                    codedInputByteBufferNano.readTag();
                    length++;
                }
                com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot snapshotProtos$Snapshot2 = new com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot();
                snapshotProtos$SnapshotArr2[length] = snapshotProtos$Snapshot2;
                codedInputByteBufferNano.readMessage(snapshotProtos$Snapshot2);
                this.snapshots = snapshotProtos$SnapshotArr2;
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) {
        com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[] snapshotProtos$SnapshotArr = this.snapshots;
        if (snapshotProtos$SnapshotArr == null || snapshotProtos$SnapshotArr.length <= 0) {
            return;
        }
        int i = 0;
        while (true) {
            com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot[] snapshotProtos$SnapshotArr2 = this.snapshots;
            if (i >= snapshotProtos$SnapshotArr2.length) {
                return;
            }
            com.google.android.systemui.elmyra.proto.nano.SnapshotProtos$Snapshot snapshotProtos$Snapshot = snapshotProtos$SnapshotArr2[i];
            if (snapshotProtos$Snapshot != null) {
                codedOutputByteBufferNano.writeMessage(1, snapshotProtos$Snapshot);
            }
            i++;
        }
    }
}
