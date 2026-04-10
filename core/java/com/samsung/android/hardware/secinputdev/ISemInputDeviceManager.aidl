package com.samsung.android.hardware.secinputdev;

import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.Command;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.Device;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.DisplayState;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.Property;

interface ISemInputDeviceManager {
    String getKeyPressStateAll();
    boolean isKeyPressedByKeycode(int keycode);
    boolean registerListener(IBinder binder, int type, String client);
    boolean unregisterListener(IBinder binder, int type, String client);
    int sendRawdataTsp(Device device, in int[] data);
    boolean isSupportMotion(String motionType);
    int enableMotion(String motionType, boolean enable, String client);
    int isEnableMotion(String motionType, String client);
    int setMotionControl(String subtype, int control, String client);
    int getMotionControl(String subtype, String client);
    int getSupportDevice(Device device);
    int getTspSupportFeature(Device device);
    int getDeviceEnabled(Device device);
    String getCommandList(Device device);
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
    int activate(Device device, DisplayState displayState, boolean enabled);
    int setCommand(Device device, Command command, String value);
    int setProperty(Device device, Property property, String value);
    String getProperty(Device device, Property property);
    String runCommand(Device device, String command);
}
