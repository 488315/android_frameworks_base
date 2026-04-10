package com.samsung.android.hardware.secinputdev;

interface ISemInputDeviceManager {
    String getKeyPressStateAll();
    boolean isKeyPressedByKeycode(int keycode);
    boolean registerListener(IBinder binder, int type, String client);
    boolean unregisterListener(IBinder binder, int type, String client);
    int sendRawdataTsp(int device, in int[] data);
    boolean isSupportMotion(String motionType);
    int enableMotion(String motionType, boolean enable, String client);
    int isEnableMotion(String motionType, String client);
    int setMotionControl(String subtype, int control, String client);
    int getMotionControl(String subtype, String client);
    int getSupportDevice(int device);
    int getTspSupportFeature(int device);
    int getDeviceEnabled(int device);
    String getCommandList(int device);
    int setTspEnabled(int devid, int displayState, boolean enabled);
    int setTemperature(int value);
    int setAodRect(int left, int top, int right, int bottom);
    int setAodEnable(int mode);
    int setAotEnable(int mode);
    int setFodEnable(int mode, int arg1, int arg2, int arg3);
    int setFodRect(int left, int top, int right, int bottom);
    int setFodLpMode(int mode);
    int setSingletapEnable(int mode);
    int setSyncChanged(int mode);
    int setSpenEnabled(int devid, int displayState, boolean enabled);
    int activate(int device, int displayState, boolean enabled);
    int setCommand(int device, int command, String value);
    int setProperty(int device, int property, String value);
    String getProperty(int device, int property);
    String runCommand(int device, String command);
}
