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

public final class ChassisProtos {
    private ChassisProtos() {}

    public static final class Chassis extends com.google.protobuf.nano.MessageNano {
        public com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$Filter[] defaultFilters;
        public Sensor[] sensors;

        public Chassis() {
            if (Sensor._emptyArray == null) {
                synchronized (com.google.protobuf.nano.InternalNano.LAZY_INIT_LOCK) {
                    try {
                        if (Sensor._emptyArray == null) {
                            Sensor._emptyArray = new Sensor[0];
                        }
                    } finally {
                    }
                }
            }
            this.sensors = Sensor._emptyArray;
            this.defaultFilters =
                    com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$Filter.emptyArray();
            this.cachedSize = -1;
        }

        @Override
        public final int computeSerializedSize() {
            int iComputeMessageSize;
            Sensor[] chassisProtos$SensorArr = this.sensors;
            int i = 0;
            if (chassisProtos$SensorArr != null && chassisProtos$SensorArr.length > 0) {
                int i2 = 0;
                iComputeMessageSize = 0;
                while (true) {
                    Sensor[] chassisProtos$SensorArr2 = this.sensors;
                    if (i2 >= chassisProtos$SensorArr2.length) {
                        break;
                    }
                    Sensor chassisProtos$Sensor = chassisProtos$SensorArr2[i2];
                    if (chassisProtos$Sensor != null) {
                        iComputeMessageSize += com.google.protobuf.nano.CodedOutputByteBufferNano
                                                       .computeMessageSize(1, chassisProtos$Sensor);
                    }
                    i2++;
                }
            } else {
                iComputeMessageSize = 0;
            }
            com.google.android.systemui.elmyra.proto.nano
                    .ElmyraFilters$Filter[] elmyraFilters$FilterArr = this.defaultFilters;
            if (elmyraFilters$FilterArr != null && elmyraFilters$FilterArr.length > 0) {
                while (true) {
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter[] elmyraFilters$FilterArr2 = this.defaultFilters;
                    if (i >= elmyraFilters$FilterArr2.length) {
                        break;
                    }
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter elmyraFilters$Filter =
                            elmyraFilters$FilterArr2[i];
                    if (elmyraFilters$Filter != null) {
                        iComputeMessageSize = com.google.protobuf.nano.CodedOutputByteBufferNano
                                                      .computeMessageSize(2, elmyraFilters$Filter)
                                + iComputeMessageSize;
                    }
                    i++;
                }
            }
            return iComputeMessageSize;
        }

        @Override
        public final com.google.protobuf.nano.MessageNano mergeFrom(
                com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano)
                throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
            while (true) {
                int tag = codedInputByteBufferNano.readTag();
                if (tag == 0) {
                    break;
                }
                if (tag == 10) {
                    int repeatedFieldArrayLength =
                            com.google.protobuf.nano.WireFormatNano.getRepeatedFieldArrayLength(
                                    codedInputByteBufferNano, 10);
                    Sensor[] chassisProtos$SensorArr = this.sensors;
                    int length =
                            chassisProtos$SensorArr == null ? 0 : chassisProtos$SensorArr.length;
                    int i = repeatedFieldArrayLength + length;
                    Sensor[] chassisProtos$SensorArr2 = new Sensor[i];
                    if (length != 0) {
                        java.lang.System.arraycopy(
                                chassisProtos$SensorArr, 0, chassisProtos$SensorArr2, 0, length);
                    }
                    while (length < i - 1) {
                        Sensor chassisProtos$Sensor = new Sensor();
                        chassisProtos$SensorArr2[length] = chassisProtos$Sensor;
                        codedInputByteBufferNano.readMessage(chassisProtos$Sensor);
                        codedInputByteBufferNano.readTag();
                        length++;
                    }
                    Sensor chassisProtos$Sensor2 = new Sensor();
                    chassisProtos$SensorArr2[length] = chassisProtos$Sensor2;
                    codedInputByteBufferNano.readMessage(chassisProtos$Sensor2);
                    this.sensors = chassisProtos$SensorArr2;
                } else if (tag == 18) {
                    int repeatedFieldArrayLength2 =
                            com.google.protobuf.nano.WireFormatNano.getRepeatedFieldArrayLength(
                                    codedInputByteBufferNano, 18);
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter[] elmyraFilters$FilterArr = this.defaultFilters;
                    int length2 =
                            elmyraFilters$FilterArr == null ? 0 : elmyraFilters$FilterArr.length;
                    int i2 = repeatedFieldArrayLength2 + length2;
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter[] elmyraFilters$FilterArr2 =
                            new com.google.android.systemui.elmyra.proto.nano
                                    .ElmyraFilters$Filter[i2];
                    if (length2 != 0) {
                        java.lang.System.arraycopy(
                                elmyraFilters$FilterArr, 0, elmyraFilters$FilterArr2, 0, length2);
                    }
                    while (length2 < i2 - 1) {
                        com.google.android.systemui.elmyra.proto.nano
                                .ElmyraFilters$Filter elmyraFilters$Filter =
                                new com.google.android.systemui.elmyra.proto.nano
                                        .ElmyraFilters$Filter();
                        elmyraFilters$FilterArr2[length2] = elmyraFilters$Filter;
                        codedInputByteBufferNano.readMessage(elmyraFilters$Filter);
                        codedInputByteBufferNano.readTag();
                        length2++;
                    }
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter elmyraFilters$Filter2 =
                            new com.google.android.systemui.elmyra.proto.nano
                                    .ElmyraFilters$Filter();
                    elmyraFilters$FilterArr2[length2] = elmyraFilters$Filter2;
                    codedInputByteBufferNano.readMessage(elmyraFilters$Filter2);
                    this.defaultFilters = elmyraFilters$FilterArr2;
                } else if (!codedInputByteBufferNano.skipField(tag)) {
                    break;
                }
            }
            return this;
        }

        @Override
        public final void writeTo(
                com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) {
            Sensor[] chassisProtos$SensorArr = this.sensors;
            int i = 0;
            if (chassisProtos$SensorArr != null && chassisProtos$SensorArr.length > 0) {
                int i2 = 0;
                while (true) {
                    Sensor[] chassisProtos$SensorArr2 = this.sensors;
                    if (i2 >= chassisProtos$SensorArr2.length) {
                        break;
                    }
                    Sensor chassisProtos$Sensor = chassisProtos$SensorArr2[i2];
                    if (chassisProtos$Sensor != null) {
                        codedOutputByteBufferNano.writeMessage(1, chassisProtos$Sensor);
                    }
                    i2++;
                }
            }
            com.google.android.systemui.elmyra.proto.nano
                    .ElmyraFilters$Filter[] elmyraFilters$FilterArr = this.defaultFilters;
            if (elmyraFilters$FilterArr == null || elmyraFilters$FilterArr.length <= 0) {
                return;
            }
            while (true) {
                com.google.android.systemui.elmyra.proto.nano
                        .ElmyraFilters$Filter[] elmyraFilters$FilterArr2 = this.defaultFilters;
                if (i >= elmyraFilters$FilterArr2.length) {
                    return;
                }
                com.google.android.systemui.elmyra.proto.nano
                        .ElmyraFilters$Filter elmyraFilters$Filter = elmyraFilters$FilterArr2[i];
                if (elmyraFilters$Filter != null) {
                    codedOutputByteBufferNano.writeMessage(2, elmyraFilters$Filter);
                }
                i++;
            }
        }
    }

    public static final class Sensor extends com.google.protobuf.nano.MessageNano {
        public static volatile Sensor[] _emptyArray;
        public int source = 0;
        public int gain = 0;
        public float sensitivity = 0.0f;
        public com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$Filter[] filters =
                com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$Filter.emptyArray();

        public Sensor() {
            this.cachedSize = -1;
        }

        @Override
        public final int computeSerializedSize() {
            int iComputeMessageSize;
            int i = this.source;
            int i2 = 0;
            if (i != 0) {
                iComputeMessageSize =
                        com.google.protobuf.nano.CodedOutputByteBufferNano.computeRawVarint32Size(i)
                        + com.google.protobuf.nano.CodedOutputByteBufferNano.computeTagSize(1);
            } else {
                iComputeMessageSize = 0;
            }
            int i3 = this.gain;
            if (i3 != 0) {
                iComputeMessageSize +=
                        com.google.protobuf.nano.CodedOutputByteBufferNano.computeInt32Size(2, i3);
            }
            if (java.lang.Float.floatToIntBits(this.sensitivity)
                    != java.lang.Float.floatToIntBits(0.0f)) {
                iComputeMessageSize +=
                        com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(3);
            }
            com.google.android.systemui.elmyra.proto.nano
                    .ElmyraFilters$Filter[] elmyraFilters$FilterArr = this.filters;
            if (elmyraFilters$FilterArr != null && elmyraFilters$FilterArr.length > 0) {
                while (true) {
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter[] elmyraFilters$FilterArr2 = this.filters;
                    if (i2 >= elmyraFilters$FilterArr2.length) {
                        break;
                    }
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter elmyraFilters$Filter =
                            elmyraFilters$FilterArr2[i2];
                    if (elmyraFilters$Filter != null) {
                        iComputeMessageSize = com.google.protobuf.nano.CodedOutputByteBufferNano
                                                      .computeMessageSize(4, elmyraFilters$Filter)
                                + iComputeMessageSize;
                    }
                    i2++;
                }
            }
            return iComputeMessageSize;
        }

        @Override
        public final com.google.protobuf.nano.MessageNano mergeFrom(
                com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano)
                throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
            while (true) {
                int tag = codedInputByteBufferNano.readTag();
                if (tag == 0) {
                    break;
                }
                if (tag == 8) {
                    this.source = codedInputByteBufferNano.readRawVarint32();
                } else if (tag == 16) {
                    this.gain = codedInputByteBufferNano.readRawVarint32();
                } else if (tag == 29) {
                    this.sensitivity = codedInputByteBufferNano.readFloat();
                } else if (tag == 34) {
                    int repeatedFieldArrayLength =
                            com.google.protobuf.nano.WireFormatNano.getRepeatedFieldArrayLength(
                                    codedInputByteBufferNano, 34);
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter[] elmyraFilters$FilterArr = this.filters;
                    int length =
                            elmyraFilters$FilterArr == null ? 0 : elmyraFilters$FilterArr.length;
                    int i = repeatedFieldArrayLength + length;
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter[] elmyraFilters$FilterArr2 =
                            new com.google.android.systemui.elmyra.proto.nano
                                    .ElmyraFilters$Filter[i];
                    if (length != 0) {
                        java.lang.System.arraycopy(
                                elmyraFilters$FilterArr, 0, elmyraFilters$FilterArr2, 0, length);
                    }
                    while (length < i - 1) {
                        com.google.android.systemui.elmyra.proto.nano
                                .ElmyraFilters$Filter elmyraFilters$Filter =
                                new com.google.android.systemui.elmyra.proto.nano
                                        .ElmyraFilters$Filter();
                        elmyraFilters$FilterArr2[length] = elmyraFilters$Filter;
                        codedInputByteBufferNano.readMessage(elmyraFilters$Filter);
                        codedInputByteBufferNano.readTag();
                        length++;
                    }
                    com.google.android.systemui.elmyra.proto.nano
                            .ElmyraFilters$Filter elmyraFilters$Filter2 =
                            new com.google.android.systemui.elmyra.proto.nano
                                    .ElmyraFilters$Filter();
                    elmyraFilters$FilterArr2[length] = elmyraFilters$Filter2;
                    codedInputByteBufferNano.readMessage(elmyraFilters$Filter2);
                    this.filters = elmyraFilters$FilterArr2;
                } else if (!codedInputByteBufferNano.skipField(tag)) {
                    break;
                }
            }
            return this;
        }

        @Override
        public final void writeTo(
                com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano)
                throws com.google.protobuf.nano.CodedOutputByteBufferNano.OutOfSpaceException {
            int i = this.source;
            int i2 = 0;
            if (i != 0) {
                codedOutputByteBufferNano.writeTag(1, 0);
                codedOutputByteBufferNano.writeRawVarint32(i);
            }
            int i3 = this.gain;
            if (i3 != 0) {
                codedOutputByteBufferNano.writeInt32(2, i3);
            }
            if (java.lang.Float.floatToIntBits(this.sensitivity)
                    != java.lang.Float.floatToIntBits(0.0f)) {
                codedOutputByteBufferNano.writeFloat(this.sensitivity, 3);
            }
            com.google.android.systemui.elmyra.proto.nano
                    .ElmyraFilters$Filter[] elmyraFilters$FilterArr = this.filters;
            if (elmyraFilters$FilterArr == null || elmyraFilters$FilterArr.length <= 0) {
                return;
            }
            while (true) {
                com.google.android.systemui.elmyra.proto.nano
                        .ElmyraFilters$Filter[] elmyraFilters$FilterArr2 = this.filters;
                if (i2 >= elmyraFilters$FilterArr2.length) {
                    return;
                }
                com.google.android.systemui.elmyra.proto.nano
                        .ElmyraFilters$Filter elmyraFilters$Filter = elmyraFilters$FilterArr2[i2];
                if (elmyraFilters$Filter != null) {
                    codedOutputByteBufferNano.writeMessage(4, elmyraFilters$Filter);
                }
                i2++;
            }
        }
    }

    public static final class SensorEvent extends com.google.protobuf.nano.MessageNano {
        public long timestamp = 0;
        public float[] values = com.google.protobuf.nano.WireFormatNano.EMPTY_FLOAT_ARRAY;

        public SensorEvent() {
            this.cachedSize = -1;
        }

        @Override
        public final int computeSerializedSize() {
            long j = this.timestamp;
            int iComputeRawVarint64Size = j != 0
                    ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeRawVarint64Size(j)
                            + com.google.protobuf.nano.CodedOutputByteBufferNano.computeTagSize(1)
                    : 0;
            float[] fArr = this.values;
            return fArr.length > 0 ? (fArr.length * 4) + iComputeRawVarint64Size + fArr.length
                                   : iComputeRawVarint64Size;
        }

        @Override
        public final com.google.protobuf.nano.MessageNano mergeFrom(
                com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano)
                throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
            while (true) {
                int tag = codedInputByteBufferNano.readTag();
                if (tag == 0) {
                    break;
                }
                if (tag == 8) {
                    this.timestamp = codedInputByteBufferNano.readRawVarint64();
                } else if (tag == 18) {
                    int rawVarint32 = codedInputByteBufferNano.readRawVarint32();
                    int iPushLimit = codedInputByteBufferNano.pushLimit(rawVarint32);
                    float[] fArr = this.values;
                    int length = fArr.length;
                    int i = (rawVarint32 / 4) + length;
                    float[] fArr2 = new float[i];
                    if (length != 0) {
                        java.lang.System.arraycopy(fArr, 0, fArr2, 0, length);
                    }
                    while (length < i) {
                        fArr2[length] = codedInputByteBufferNano.readFloat();
                        length++;
                    }
                    this.values = fArr2;
                    codedInputByteBufferNano.currentLimit = iPushLimit;
                    int i2 = codedInputByteBufferNano.bufferSize
                            + codedInputByteBufferNano.bufferSizeAfterLimit;
                    codedInputByteBufferNano.bufferSize = i2;
                    if (i2 > iPushLimit) {
                        int i3 = i2 - iPushLimit;
                        codedInputByteBufferNano.bufferSizeAfterLimit = i3;
                        codedInputByteBufferNano.bufferSize = i2 - i3;
                    } else {
                        codedInputByteBufferNano.bufferSizeAfterLimit = 0;
                    }
                } else if (tag == 21) {
                    int repeatedFieldArrayLength =
                            com.google.protobuf.nano.WireFormatNano.getRepeatedFieldArrayLength(
                                    codedInputByteBufferNano, 21);
                    float[] fArr3 = this.values;
                    int length2 = fArr3.length;
                    int i4 = repeatedFieldArrayLength + length2;
                    float[] fArr4 = new float[i4];
                    if (length2 != 0) {
                        java.lang.System.arraycopy(fArr3, 0, fArr4, 0, length2);
                    }
                    while (length2 < i4 - 1) {
                        fArr4[length2] = codedInputByteBufferNano.readFloat();
                        codedInputByteBufferNano.readTag();
                        length2++;
                    }
                    fArr4[length2] = codedInputByteBufferNano.readFloat();
                    this.values = fArr4;
                } else if (!codedInputByteBufferNano.skipField(tag)) {
                    break;
                }
            }
            return this;
        }

        @Override
        public final void writeTo(
                com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano)
                throws com.google.protobuf.nano.CodedOutputByteBufferNano.OutOfSpaceException {
            long j = this.timestamp;
            int i = 0;
            if (j != 0) {
                codedOutputByteBufferNano.writeTag(1, 0);
                codedOutputByteBufferNano.writeRawVarint64(j);
            }
            if (this.values.length <= 0) {
                return;
            }
            while (true) {
                float[] fArr = this.values;
                if (i >= fArr.length) {
                    return;
                }
                codedOutputByteBufferNano.writeFloat(fArr[i], 2);
                i++;
            }
        }
    }
}
