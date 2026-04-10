package com.samsung.android.hardware.secinputdev;

oneway interface ISemInputDeviceRemoteServiceCallback {
    void deliveryRawdata(in int[] data);
    void deliveryLastData(in int[] data, float result);
}
