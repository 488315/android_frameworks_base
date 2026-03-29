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

public final class ElmyraFilters$Filter extends com.google.protobuf.nano.MessageNano {
    public static volatile com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$Filter[] _emptyArray;
    public int parametersCase_ = 0;
    public com.google.protobuf.nano.MessageNano parameters_ = null;

    public ElmyraFilters$Filter() {
        this.cachedSize = -1;
    }

    public static com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$Filter[] emptyArray() {
        if (_emptyArray == null) {
            synchronized (com.google.protobuf.nano.InternalNano.LAZY_INIT_LOCK) {
                try {
                    if (_emptyArray == null) {
                        _emptyArray = new com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$Filter[0];
                    }
                } finally {
                }
            }
        }
        return _emptyArray;
    }

    @Override
    public final int computeSerializedSize() {
        int iComputeMessageSize = this.parametersCase_ == 1 ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(1, this.parameters_) : 0;
        if (this.parametersCase_ == 2) {
            iComputeMessageSize += com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(2, this.parameters_);
        }
        if (this.parametersCase_ == 3) {
            iComputeMessageSize += com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(3, this.parameters_);
        }
        return this.parametersCase_ == 4 ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeMessageSize(4, this.parameters_) + iComputeMessageSize : iComputeMessageSize;
    }

    @Override
    public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
        while (true) {
            int tag = codedInputByteBufferNano.readTag();
            if (tag == 0) {
                break;
            }
            final int i = 1;
            if (tag == 10) {
                if (this.parametersCase_ != 1) {
                    this.parameters_ = new com.google.protobuf.nano.MessageNano() { // from class: com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$FIRFilter
                        public float[] coefficients = com.google.protobuf.nano.WireFormatNano.EMPTY_FLOAT_ARRAY;

                        {
                            this.cachedSize = -1;
                        }

                        @Override
                        public final int computeSerializedSize() {
                            float[] fArr = this.coefficients;
                            if (fArr.length > 0) {
                                return (fArr.length * 4) + fArr.length;
                            }
                            return 0;
                        }

                        @Override
                        public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano2) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
                            while (true) {
                                int tag2 = codedInputByteBufferNano2.readTag();
                                if (tag2 == 0) {
                                    break;
                                }
                                if (tag2 == 10) {
                                    int rawVarint32 = codedInputByteBufferNano2.readRawVarint32();
                                    int iPushLimit = codedInputByteBufferNano2.pushLimit(rawVarint32);
                                    float[] fArr = this.coefficients;
                                    int length = fArr.length;
                                    int i2 = (rawVarint32 / 4) + length;
                                    float[] fArr2 = new float[i2];
                                    if (length != 0) {
                                        java.lang.System.arraycopy(fArr, 0, fArr2, 0, length);
                                    }
                                    while (length < i2) {
                                        fArr2[length] = codedInputByteBufferNano2.readFloat();
                                        length++;
                                    }
                                    this.coefficients = fArr2;
                                    codedInputByteBufferNano2.currentLimit = iPushLimit;
                                    int i3 = codedInputByteBufferNano2.bufferSize + codedInputByteBufferNano2.bufferSizeAfterLimit;
                                    codedInputByteBufferNano2.bufferSize = i3;
                                    if (i3 > iPushLimit) {
                                        int i4 = i3 - iPushLimit;
                                        codedInputByteBufferNano2.bufferSizeAfterLimit = i4;
                                        codedInputByteBufferNano2.bufferSize = i3 - i4;
                                    } else {
                                        codedInputByteBufferNano2.bufferSizeAfterLimit = 0;
                                    }
                                } else if (tag2 == 13) {
                                    int repeatedFieldArrayLength = com.google.protobuf.nano.WireFormatNano.getRepeatedFieldArrayLength(codedInputByteBufferNano2, 13);
                                    float[] fArr3 = this.coefficients;
                                    int length2 = fArr3.length;
                                    int i5 = repeatedFieldArrayLength + length2;
                                    float[] fArr4 = new float[i5];
                                    if (length2 != 0) {
                                        java.lang.System.arraycopy(fArr3, 0, fArr4, 0, length2);
                                    }
                                    while (length2 < i5 - 1) {
                                        fArr4[length2] = codedInputByteBufferNano2.readFloat();
                                        codedInputByteBufferNano2.readTag();
                                        length2++;
                                    }
                                    fArr4[length2] = codedInputByteBufferNano2.readFloat();
                                    this.coefficients = fArr4;
                                } else if (!codedInputByteBufferNano2.skipField(tag2)) {
                                    break;
                                }
                            }
                            return this;
                        }

                        @Override
                        public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) throws com.google.protobuf.nano.CodedOutputByteBufferNano.OutOfSpaceException {
                            if (this.coefficients.length <= 0) {
                                return;
                            }
                            int i2 = 0;
                            while (true) {
                                float[] fArr = this.coefficients;
                                if (i2 >= fArr.length) {
                                    return;
                                }
                                codedOutputByteBufferNano.writeFloat(fArr[i2], 1);
                                i2++;
                            }
                        }
                    };
                }
                codedInputByteBufferNano.readMessage(this.parameters_);
                this.parametersCase_ = 1;
            } else if (tag == 18) {
                if (this.parametersCase_ != 2) {
                    this.parameters_ = new com.google.protobuf.nano.MessageNano(i) { // from class: com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$LowpassFilter
                        public final /* synthetic */ int $r8$classId;
                        public float cutoff;
                        public float rate;

                        {
                            this.$r8$classId = i;
                            switch (i) {
                                case 1:
                                    this.cutoff = 0.0f;
                                    this.rate = 0.0f;
                                    this.cachedSize = -1;
                                    break;
                                default:
                                    this.cutoff = 0.0f;
                                    this.rate = 0.0f;
                                    this.cachedSize = -1;
                                    break;
                            }
                        }

                        @Override
                        public final int computeSerializedSize() {
                            switch (this.$r8$classId) {
                                case 0:
                                    int iComputeFloatSize = java.lang.Float.floatToIntBits(this.cutoff) != java.lang.Float.floatToIntBits(0.0f) ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(1) : 0;
                                    return java.lang.Float.floatToIntBits(this.rate) != java.lang.Float.floatToIntBits(0.0f) ? iComputeFloatSize + com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(2) : iComputeFloatSize;
                                default:
                                    int iComputeFloatSize2 = java.lang.Float.floatToIntBits(this.cutoff) != java.lang.Float.floatToIntBits(0.0f) ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(1) : 0;
                                    return java.lang.Float.floatToIntBits(this.rate) != java.lang.Float.floatToIntBits(0.0f) ? iComputeFloatSize2 + com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(2) : iComputeFloatSize2;
                            }
                        }

                        @Override
                        public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano2) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
                            switch (this.$r8$classId) {
                                case 0:
                                    while (true) {
                                        int tag2 = codedInputByteBufferNano2.readTag();
                                        if (tag2 == 0) {
                                            break;
                                        } else if (tag2 == 13) {
                                            this.cutoff = codedInputByteBufferNano2.readFloat();
                                        } else if (tag2 == 21) {
                                            this.rate = codedInputByteBufferNano2.readFloat();
                                        } else if (!codedInputByteBufferNano2.skipField(tag2)) {
                                            break;
                                        }
                                    }
                                    break;
                                default:
                                    while (true) {
                                        int tag3 = codedInputByteBufferNano2.readTag();
                                        if (tag3 == 0) {
                                            break;
                                        } else if (tag3 == 13) {
                                            this.cutoff = codedInputByteBufferNano2.readFloat();
                                        } else if (tag3 == 21) {
                                            this.rate = codedInputByteBufferNano2.readFloat();
                                        } else if (!codedInputByteBufferNano2.skipField(tag3)) {
                                            break;
                                        }
                                    }
                                    break;
                            }
                            return this;
                        }

                        @Override
                        public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) throws com.google.protobuf.nano.CodedOutputByteBufferNano.OutOfSpaceException {
                            switch (this.$r8$classId) {
                                case 0:
                                    if (java.lang.Float.floatToIntBits(this.cutoff) != java.lang.Float.floatToIntBits(0.0f)) {
                                        codedOutputByteBufferNano.writeFloat(this.cutoff, 1);
                                    }
                                    if (java.lang.Float.floatToIntBits(this.rate) != java.lang.Float.floatToIntBits(0.0f)) {
                                        codedOutputByteBufferNano.writeFloat(this.rate, 2);
                                    }
                                    break;
                                default:
                                    if (java.lang.Float.floatToIntBits(this.cutoff) != java.lang.Float.floatToIntBits(0.0f)) {
                                        codedOutputByteBufferNano.writeFloat(this.cutoff, 1);
                                    }
                                    if (java.lang.Float.floatToIntBits(this.rate) != java.lang.Float.floatToIntBits(0.0f)) {
                                        codedOutputByteBufferNano.writeFloat(this.rate, 2);
                                    }
                                    break;
                            }
                        }
                    };
                }
                codedInputByteBufferNano.readMessage(this.parameters_);
                this.parametersCase_ = 2;
            } else if (tag == 26) {
                if (this.parametersCase_ != 3) {
                    final int i2 = 0;
                    this.parameters_ = new com.google.protobuf.nano.MessageNano(i2) { // from class: com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$LowpassFilter
                        public final /* synthetic */ int $r8$classId;
                        public float cutoff;
                        public float rate;

                        {
                            this.$r8$classId = i2;
                            switch (i2) {
                                case 1:
                                    this.cutoff = 0.0f;
                                    this.rate = 0.0f;
                                    this.cachedSize = -1;
                                    break;
                                default:
                                    this.cutoff = 0.0f;
                                    this.rate = 0.0f;
                                    this.cachedSize = -1;
                                    break;
                            }
                        }

                        @Override
                        public final int computeSerializedSize() {
                            switch (this.$r8$classId) {
                                case 0:
                                    int iComputeFloatSize = java.lang.Float.floatToIntBits(this.cutoff) != java.lang.Float.floatToIntBits(0.0f) ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(1) : 0;
                                    return java.lang.Float.floatToIntBits(this.rate) != java.lang.Float.floatToIntBits(0.0f) ? iComputeFloatSize + com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(2) : iComputeFloatSize;
                                default:
                                    int iComputeFloatSize2 = java.lang.Float.floatToIntBits(this.cutoff) != java.lang.Float.floatToIntBits(0.0f) ? com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(1) : 0;
                                    return java.lang.Float.floatToIntBits(this.rate) != java.lang.Float.floatToIntBits(0.0f) ? iComputeFloatSize2 + com.google.protobuf.nano.CodedOutputByteBufferNano.computeFloatSize(2) : iComputeFloatSize2;
                            }
                        }

                        @Override
                        public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano2) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
                            switch (this.$r8$classId) {
                                case 0:
                                    while (true) {
                                        int tag2 = codedInputByteBufferNano2.readTag();
                                        if (tag2 == 0) {
                                            break;
                                        } else if (tag2 == 13) {
                                            this.cutoff = codedInputByteBufferNano2.readFloat();
                                        } else if (tag2 == 21) {
                                            this.rate = codedInputByteBufferNano2.readFloat();
                                        } else if (!codedInputByteBufferNano2.skipField(tag2)) {
                                            break;
                                        }
                                    }
                                    break;
                                default:
                                    while (true) {
                                        int tag3 = codedInputByteBufferNano2.readTag();
                                        if (tag3 == 0) {
                                            break;
                                        } else if (tag3 == 13) {
                                            this.cutoff = codedInputByteBufferNano2.readFloat();
                                        } else if (tag3 == 21) {
                                            this.rate = codedInputByteBufferNano2.readFloat();
                                        } else if (!codedInputByteBufferNano2.skipField(tag3)) {
                                            break;
                                        }
                                    }
                                    break;
                            }
                            return this;
                        }

                        @Override
                        public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) throws com.google.protobuf.nano.CodedOutputByteBufferNano.OutOfSpaceException {
                            switch (this.$r8$classId) {
                                case 0:
                                    if (java.lang.Float.floatToIntBits(this.cutoff) != java.lang.Float.floatToIntBits(0.0f)) {
                                        codedOutputByteBufferNano.writeFloat(this.cutoff, 1);
                                    }
                                    if (java.lang.Float.floatToIntBits(this.rate) != java.lang.Float.floatToIntBits(0.0f)) {
                                        codedOutputByteBufferNano.writeFloat(this.rate, 2);
                                    }
                                    break;
                                default:
                                    if (java.lang.Float.floatToIntBits(this.cutoff) != java.lang.Float.floatToIntBits(0.0f)) {
                                        codedOutputByteBufferNano.writeFloat(this.cutoff, 1);
                                    }
                                    if (java.lang.Float.floatToIntBits(this.rate) != java.lang.Float.floatToIntBits(0.0f)) {
                                        codedOutputByteBufferNano.writeFloat(this.rate, 2);
                                    }
                                    break;
                            }
                        }
                    };
                }
                codedInputByteBufferNano.readMessage(this.parameters_);
                this.parametersCase_ = 3;
            } else if (tag == 34) {
                if (this.parametersCase_ != 4) {
                    this.parameters_ = new com.google.protobuf.nano.MessageNano() { // from class: com.google.android.systemui.elmyra.proto.nano.ElmyraFilters$MedianFilter
                        public int windowSize = 0;

                        {
                            this.cachedSize = -1;
                        }

                        @Override
                        public final int computeSerializedSize() {
                            int i3 = this.windowSize;
                            if (i3 == 0) {
                                return 0;
                            }
                            return com.google.protobuf.nano.CodedOutputByteBufferNano.computeRawVarint32Size(i3) + com.google.protobuf.nano.CodedOutputByteBufferNano.computeTagSize(1);
                        }

                        @Override
                        public final com.google.protobuf.nano.MessageNano mergeFrom(com.google.protobuf.nano.CodedInputByteBufferNano codedInputByteBufferNano2) throws com.google.protobuf.nano.InvalidProtocolBufferNanoException {
                            while (true) {
                                int tag2 = codedInputByteBufferNano2.readTag();
                                if (tag2 == 0) {
                                    break;
                                }
                                if (tag2 == 8) {
                                    this.windowSize = codedInputByteBufferNano2.readRawVarint32();
                                } else if (!codedInputByteBufferNano2.skipField(tag2)) {
                                    break;
                                }
                            }
                            return this;
                        }

                        @Override
                        public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) {
                            int i3 = this.windowSize;
                            if (i3 != 0) {
                                codedOutputByteBufferNano.writeTag(1, 0);
                                codedOutputByteBufferNano.writeRawVarint32(i3);
                            }
                        }
                    };
                }
                codedInputByteBufferNano.readMessage(this.parameters_);
                this.parametersCase_ = 4;
            } else if (!codedInputByteBufferNano.skipField(tag)) {
                break;
            }
        }
        return this;
    }

    @Override
    public final void writeTo(com.google.protobuf.nano.CodedOutputByteBufferNano codedOutputByteBufferNano) {
        if (this.parametersCase_ == 1) {
            codedOutputByteBufferNano.writeMessage(1, this.parameters_);
        }
        if (this.parametersCase_ == 2) {
            codedOutputByteBufferNano.writeMessage(2, this.parameters_);
        }
        if (this.parametersCase_ == 3) {
            codedOutputByteBufferNano.writeMessage(3, this.parameters_);
        }
        if (this.parametersCase_ == 4) {
            codedOutputByteBufferNano.writeMessage(4, this.parameters_);
        }
    }
}
