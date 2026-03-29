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

public final class ContextHubMessages$GestureDetected extends com.google.protobuf.nano.MessageNano {
    public boolean hapticConsumed;
    public boolean hostSuspended;

    public static com.google.android.systemui.elmyra.proto.nano.ContextHubMessages$GestureDetected parseFrom(byte[] bArr) {
        com.google.android.systemui.elmyra.proto.nano.ContextHubMessages$GestureDetected contextHubMessages$GestureDetected = new com.google.android.systemui.elmyra.proto.nano.ContextHubMessages$GestureDetected();
        contextHubMessages$GestureDetected.hostSuspended = false;
        contextHubMessages$GestureDetected.hapticConsumed = false;
        contextHubMessages$GestureDetected.cachedSize = -1;
        return (com.google.android.systemui.elmyra.proto.nano.ContextHubMessages$GestureDetected) com.google.protobuf.nano.MessageNano.mergeFrom(contextHubMessages$GestureDetected, bArr);
    }

    @Override
    public final int computeSerializedSize() {
        int iComputeTagSize = this.hostSuspended ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeTagSize(1) + 1 : 0;
        return this.hapticConsumed ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeTagSize(2) + 1 + iComputeTagSize : iComputeTagSize;
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            if (tag == 8) {
                this.hostSuspended = codedInputByteBufferNano.readRawVarint32() != 0;
            } else if (tag == 16) {
                this.hapticConsumed = codedInputByteBufferNano.readRawVarint32() != 0;
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) {
        boolean z = this.hostSuspended;
        if (z) {
            codedOutputByteBufferNano.writeTag(1, 0);
            codedOutputByteBufferNano.writeRawByte(z ? 1 : 0);
        }
        boolean z2 = this.hapticConsumed;
        if (z2) {
            codedOutputByteBufferNano.writeTag(2, 0);
            codedOutputByteBufferNano.writeRawByte(z2 ? 1 : 0);
        }
    }
}

public final class ContextHubMessages$GestureProgress extends com.google.protobuf.nano.MessageNano {
    public float progress;

    public static com.google.android.systemui.elmyra.proto.nano.ContextHubMessages$GestureProgress parseFrom(byte[] bArr) {
        com.google.android.systemui.elmyra.proto.nano.ContextHubMessages$GestureProgress contextHubMessages$GestureProgress = new com.google.android.systemui.elmyra.proto.nano.ContextHubMessages$GestureProgress();
        contextHubMessages$GestureProgress.progress = 0.0f;
        contextHubMessages$GestureProgress.cachedSize = -1;
        return (com.google.android.systemui.elmyra.proto.nano.ContextHubMessages$GestureProgress) com.google.protobuf.nano.MessageNano.mergeFrom(contextHubMessages$GestureProgress, bArr);
    }

    @Override
    public final int computeSerializedSize() {
        if (java.lang.Float.floatToIntBits(this.progress) != java.lang.Float.floatToIntBits(0.0f)) {
            return com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(1);
        }
        return 0;
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            if (tag == 13) {
                this.progress = codedInputByteBufferNano.readFloat();
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) throws com.google.protobuf.nano.CodedOutputByteBufferNano.OutOfSpaceException {
        if (java.lang.Float.floatToIntBits(this.progress) != java.lang.Float.floatToIntBits(0.0f)) {
            codedOutputByteBufferNano.writeFloat(this.progress, 1);
        }
    }
}

public final class ContextHubMessages$RecognizerStart extends com.google.protobuf.nano.MessageNano {
    public float progressReportThreshold = 0.0f;
    public float sensitivity = 0.0f;

    public ContextHubMessages$RecognizerStart() {
        this.cachedSize = -1;
    }

    @Override
    public final int computeSerializedSize() {
        int iComputeFloatSize = java.lang.Float.floatToIntBits(this.progressReportThreshold) != java.lang.Float.floatToIntBits(0.0f) ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(1) : 0;
        return java.lang.Float.floatToIntBits(this.sensitivity) != java.lang.Float.floatToIntBits(0.0f) ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(2) + iComputeFloatSize : iComputeFloatSize;
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            if (tag == 13) {
                this.progressReportThreshold = codedInputByteBufferNano.readFloat();
            } else if (tag == 21) {
                this.sensitivity = codedInputByteBufferNano.readFloat();
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) throws com.google.protobuf.nano.CodedOutputByteBufferNano.OutOfSpaceException {
        if (java.lang.Float.floatToIntBits(this.progressReportThreshold) != java.lang.Float.floatToIntBits(0.0f)) {
            codedOutputByteBufferNano.writeFloat(this.progressReportThreshold, 1);
        }
        if (java.lang.Float.floatToIntBits(this.sensitivity) != java.lang.Float.floatToIntBits(0.0f)) {
            codedOutputByteBufferNano.writeFloat(this.sensitivity, 2);
        }
    }
}

public final class ContextHubMessages$SensitivityUpdate extends com.google.protobuf.nano.MessageNano {
    public float sensitivity = 0.0f;

    public ContextHubMessages$SensitivityUpdate() {
        this.cachedSize = -1;
    }

    @Override
    public final int computeSerializedSize() {
        if (java.lang.Float.floatToIntBits(this.sensitivity) != java.lang.Float.floatToIntBits(0.0f)) {
            return com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(1);
        }
        return 0;
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            if (tag == 13) {
                this.sensitivity = codedInputByteBufferNano.readFloat();
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) throws com.google.protobuf.nano.CodedOutputByteBufferNano.OutOfSpaceException {
        if (java.lang.Float.floatToIntBits(this.sensitivity) != java.lang.Float.floatToIntBits(0.0f)) {
            codedOutputByteBufferNano.writeFloat(this.sensitivity, 1);
        }
    }
}
