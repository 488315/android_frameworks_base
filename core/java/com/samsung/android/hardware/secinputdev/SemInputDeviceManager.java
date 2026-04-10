package com.samsung.android.hardware.secinputdev;

import android.os.IBinder;
import android.util.Log;

import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.Command;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.Device;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.DisplayState;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.MotionType;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.Property;

public class SemInputDeviceManager {
    public static final int DEVID_DEFAULT_TSP = 1;
    public static final int DEVID_EXTRA_TSP = 2;
    public static final int DEVID_KEY = 21;
    public static final int DEVID_KEYBOARD = 31;
    public static final int DEVID_SPEN = 11;
    public static final int DEVID_TAAS = 41;
    public static final int DEVID_TSP_MAX = 3;

    public static final int FORCE_OFF = 21;
    public static final int FORCE_ON = 22;

    public static final int KEY_APPSELECT = 580;
    public static final int KEY_BACK = 158;
    public static final int KEY_EMERGENCY = 672;
    public static final int KEY_HOME = 172;
    public static final int KEY_HOT = 252;
    public static final int KEY_MICMUTE = 248;
    public static final int KEY_POWER = 116;
    public static final int KEY_RECENT = 254;
    public static final int KEY_VOLUMEDOWN = 114;
    public static final int KEY_VOLUMEUP = 115;

    public static final int MODE_DISABLE = 0;
    public static final int MODE_ENABLE = 1;

    public static final int MOTION_CONTROL_AIVF_THRESHOLD_TO_HIGH = 2;
    public static final int MOTION_CONTROL_AIVF_THRESHOLD_TO_LOW = 0;
    public static final int MOTION_CONTROL_AIVF_THRESHOLD_TO_MID = 1;

    public static final String MOTION_CONTROL_TYPE_AIVF_EVENT = "AIVF_EVENT";
    public static final String MOTION_CONTROL_TYPE_AIVF_SENSITIVITY = "AIVF_SENSITIVITY";
    public static final String MOTION_CONTROL_TYPE_AIVF_THRESHOLD = "AIVF_THRESHOLD";
    public static final String MOTION_CONTROL_TYPE_AIVF_VOLUME = "AIVF_VOLUME";
    public static final String MOTION_CONTROL_TYPE_ALL = "ALL";

    public static final String MOTION_ENABLE_TYPE_AIVF = "AIVF";
    public static final String MOTION_ENABLE_TYPE_AWD = "AWD";
    public static final String MOTION_ENABLE_TYPE_PALM = "PALM";
    public static final String MOTION_ENABLE_TYPE_PALM_SWIPE = "PALM_SWIPE";
    public static final String MOTION_ENABLE_TYPE_POCKET_DETECT = "POCKET_DETECT";

    public static final int MOTION_ERROR_TYPE_NOT_LOADED_SERVICE = -2;
    public static final int MOTION_ERROR_TYPE_NOT_SUPPORT_HARDWARE = -1;
    public static final int MOTION_ERROR_TYPE_NOT_SUPPORT_MOTION = -3;
    public static final int MOTION_ERROR_TYPE_NULL_STRING = -4;

    public static final int MOTION_TYPE_AIVF = 5;
    public static final int MOTION_TYPE_AWD = 6;
    public static final int MOTION_TYPE_CALLBACK = 8;
    public static final int MOTION_TYPE_EAR_DETECTION = 3;
    public static final int MOTION_TYPE_GRIP_FILTER = 4;
    public static final int MOTION_TYPE_NONE = 0;
    public static final int MOTION_TYPE_PALM_MUTE = 1;
    public static final int MOTION_TYPE_PALM_SWIPE = 2;
    public static final int MOTION_TYPE_POCKET_DETECT = 9;
    public static final int MOTION_TYPE_STREAM = 7;

    public static final int RESULT_NG = -1;
    public static final int RESULT_OK = 0;
    public static final String RESULT_STR_NA = "NA";
    public static final String RESULT_STR_NG = "NG";

    public static final int SUPPORT_AOT = 1;
    public static final int SUPPORT_INPUT_MONITOR = 65536;
    public static final int SUPPORT_MISCALIBRATION = 512;
    public static final int SUPPORT_MULTICALIBRATION = 1024;
    public static final int SUPPORT_OPENSHORT = 256;
    public static final int SUPPORT_PRESSURE = 2;
    public static final int SUPPORT_PROX_LP_SCAN_ENABLED = 64;
    public static final int SUPPORT_RAWDATA_MOTION_AIVF = 2097152;
    public static final int SUPPORT_RAWDATA_MOTION_AWD = 8388608;
    public static final int SUPPORT_RAWDATA_MOTION_PALM = 1048576;
    public static final int SUPPORT_RAWDATA_MOTION_PALM_SWIPE = 4194304;
    public static final int SUPPORT_RAWDATA_MOTION_POCKET_DETECT = 524288;
    public static final int SUPPORT_RAWDATA_TRANSFER = 262144;
    public static final int SUPPORT_RR120 = 4;
    public static final int SUPPORT_SYSINPUT_ENABLED = 32;
    public static final int SUPPORT_VRR = 8;
    public static final int SUPPORT_WIRELESS_TX = 16;

    private static final String TAG = "SemInputDeviceManager";

    public static int gloveMode;

    private final ISemInputDeviceManager mService;

    public SemInputDeviceManager(ISemInputDeviceManager service) {
        if (service == null) {
            Log.d(TAG, "ISemInputDeviceManager is null");
        } else {
            Log.d(TAG, "SemInputDeviceManager ++");
        }
        mService = service;
    }

    public int getSupportDevice(int devid) {
        if (mService == null) {
            Log.e(TAG, "getSupportDevice: service is not enabled");
            return RESULT_NG;
        }
        try {
            return mService.getSupportDevice(Device.getFromInt(devid).toInt());
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    private int activate(Device device, DisplayState displayState, boolean enabled) {
        if (mService == null) {
            Log.e(TAG, "activate: service is not enabled");
            return RESULT_NG;
        }
        Log.d(TAG, "activate: " + device + " " + displayState + "," + enabled);
        try {
            return mService.activate(device.toInt(), displayState.toInt(), enabled);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    private int setProperty(Device device, Command command, String value) {
        if (mService == null) {
            Log.e(TAG, "setProperty: service is not enabled");
            return RESULT_NG;
        }
        Log.d(TAG, "setProperty: " + device + " " + Property.CMD + "," + command + "," + value);
        try {
            return mService.setCommand(device.toInt(), command.toInt(), value);
        } catch (Exception e) {
            Log.e(TAG, "setProperty: Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    private int setProperty(Command command, String value) {
        return setProperty(Device.NOT_SPECIFIED, command, value);
    }

    private int setProperty(Device device, Property property, String value) {
        if (mService == null) {
            Log.e(TAG, "setProperty: service is not enabled");
            return RESULT_NG;
        }
        Log.d(TAG, "setProperty: " + device + " " + property + "," + value);
        try {
            return mService.setProperty(device.toInt(), property.toInt(), value);
        } catch (Exception e) {
            Log.e(TAG, "setProperty: Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    private String getProperty(Device device, Property property) {
        if (mService == null) {
            Log.e(TAG, "getProperty: service is not enabled");
            return RESULT_STR_NG;
        }
        Log.d(TAG, "getProperty: " + device + " " + property);
        try {
            return mService.getProperty(device.toInt(), property.toInt());
        } catch (Exception e) {
            Log.e(TAG, "getProperty: Failed to call interface: ", e);
            return RESULT_STR_NG;
        }
    }

    public String getCommandList(int devid) {
        if (mService == null) {
            Log.e(TAG, "getCommandList: service is not enabled");
            return RESULT_STR_NG;
        }
        try {
            return mService.getCommandList(Device.getFromInt(devid).toInt());
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_STR_NG;
        }
    }

    private String runCommand(Device device, String command) {
        if (mService == null) {
            Log.e(TAG, "runCommand: service is not enabled");
            return RESULT_STR_NG;
        }
        Log.d(TAG, "runCommand: " + device + " " + command);
        try {
            return mService.runCommand(device.toInt(), command);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_STR_NG;
        }
    }

    public String runEmergency(int devid, String command) {
        return runCommand(Device.getFromInt(devid), command);
    }

    public String runEmergencyCurrentTsp(String command) {
        return runCommand(Device.CURRENT_TSP, command);
    }

    public String getKeyPressStateAll() {
        if (mService == null) {
            Log.e(TAG, "getKeyPressStateAll: service is not enabled");
            return "";
        }
        try {
            return mService.getKeyPressStateAll();
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return "";
        }
    }

    public boolean isKeyPressedByKeycode(int keycode) {
        if (mService == null) {
            Log.e(TAG, "isKeyPressedByKeycode: service is not enabled");
            return false;
        }
        try {
            return mService.isKeyPressedByKeycode(keycode);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return false;
        }
    }

    public int setTspEnabled(int devid, int displayState, boolean enabled) {
        return activate(Device.getFromInt(devid), DisplayState.getFromInt(displayState), enabled);
    }

    public int setGripData(String value) {
        return setProperty(Device.CURRENT_TSP, Command.GRIP_DATA, value);
    }

    public int setSipMode(int mode) {
        setMotionControl(MOTION_CONTROL_TYPE_ALL, mode == 0 ? 12 : 11, getClass().getName());
        return setProperty(Command.SIP, Integer.toString(mode));
    }

    public int setNoteMode(int mode) {
        return setProperty(Command.NOTE_APP, Integer.toString(mode));
    }

    public int setTemperature(int value) {
        return setProperty(Command.TEMPERATURE, Integer.toString(value));
    }

    public int setSpayEnable(int mode) {
        return setProperty(Command.SPAY, Integer.toString(mode));
    }

    public int setStylusEnable(int mode) {
        return setProperty(Command.STYLUS, Integer.toString(mode));
    }

    public int setBrushEnable(int mode) {
        return setProperty(Command.BRUSH, Integer.toString(mode));
    }

    public int setAodRect(int left, int top, int right, int bottom) {
        return setProperty(Command.AOD_RECT, left + "," + top + "," + right + "," + bottom);
    }

    public int setAodNotiRect(int left, int top, int right, int bottom) {
        return setProperty(Command.AOD_NOTI_RECT, left + "," + top + "," + right + "," + bottom);
    }

    public int setAodEnable(int mode) {
        return setProperty(Command.AOD, Integer.toString(mode));
    }

    public int setAotEnable(int mode) {
        if (mService == null) {
            Log.e(TAG, "setAotEnable: service is not enabled");
            return RESULT_NG;
        }
        Log.d(TAG, "setAotEnable: " + mode);
        try {
            return mService.setAotEnable(mode);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    public int setFodEnable(int mode, int arg1, int arg2, int arg3) {
        if (mode == 1) {
            return setProperty(Command.FOD, mode + "," + arg1 + "," + arg2 + "," + arg3);
        }
        return setProperty(Command.FOD, Integer.toString(mode));
    }

    public int setFodIconVisible(int mode) {
        return setProperty(Command.FOD_ICON_VISIBLE, Integer.toString(mode));
    }

    public int setFodRect(int left, int top, int right, int bottom) {
        return setProperty(Device.CURRENT_TSP, Command.FOD_RECT,
                left + "," + top + "," + right + "," + bottom);
    }

    public int setFodLpMode(int mode) {
        return setProperty(Command.FOD_LP, Integer.toString(mode));
    }

    public int setSingletapEnable(int mode) {
        return setProperty(Command.SINGLETAP, Integer.toString(mode));
    }

    public int setTouchableArea(int mode) {
        return setProperty(Command.TOUCHABLE_AREA, Integer.toString(mode));
    }

    public int setSyncChanged(int mode) {
        return setProperty(Command.SYNC_CHANGED, Integer.toString(mode));
    }

    public int setPocketModeEnable(int mode) {
        return setProperty(Command.POCKET_MODE, Integer.toString(mode));
    }

    public int setLowSensitivityModeEnable(int mode) {
        return setProperty(Command.LOW_SENSITIVITY, Integer.toString(mode));
    }

    public int setLowSensitivityMode(int mode, int level) {
        return setProperty(Command.LOW_SENSITIVITY, mode + "," + level);
    }

    public int setAlwaysLowPowerMode(int devid, int mode) {
        return setProperty(Device.getFromInt(devid), Command.ALWAYS_LOW_POWER_MODE,
                Integer.toString(mode));
    }

    public int getTspSupportFeature(int devid) {
        if (mService == null) {
            Log.e(TAG, "getTspSupportFeature: service is not enabled");
            return 0;
        }
        try {
            return mService.getTspSupportFeature(Device.getFromInt(devid).toInt());
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return 0;
        }
    }

    public String getScrubPosition(int devid) {
        return getProperty(Device.getFromInt(devid), Property.SCRUB_POS);
    }

    public int setProxPowerOff(int devid, int mode) {
        return setProperty(Device.getFromInt(devid), Property.PROX_OFF, Integer.toString(mode));
    }

    public int setWirelessChargingMode(int devid, int mode) {
        if (devid == DEVID_DEFAULT_TSP) {
            return setProperty(Device.NOT_SPECIFIED, Command.WIRELESS_CHARGER,
                    Integer.toString(mode));
        }
        return setProperty(Device.getFromInt(devid), Command.WIRELESS_CHARGER,
                Integer.toString(mode));
    }

    public void setCoverMode(boolean opened, int coverType) {
        if (opened) {
            setProperty(Device.DEFAULT_TSP, Command.CLEAR_COVER, Integer.toString(gloveMode));
            setProperty(Device.EXTRA_TSP, Command.CLEAR_COVER, Integer.toString(gloveMode));
            setProperty(Device.SPEN, Command.CLEAR_COVER, "0," + coverType);
            return;
        }
        setProperty(Device.NOT_SPECIFIED, Command.CLEAR_COVER, "3," + coverType);
    }

    public String getFodInfo(int devid) {
        return getProperty(Device.getFromInt(devid), Property.FOD_INFO);
    }

    public String getFodPosition(int devid) {
        return getProperty(Device.getFromInt(devid), Property.FOD_POS);
    }

    public String getAodActiveArea(int devid) {
        return getProperty(Device.getFromInt(devid), Property.AOD_ACTIVE_AREA);
    }

    public int setSpenEnabled(int devid, int displayState, boolean enabled) {
        return activate(Device.getFromInt(devid), DisplayState.getFromInt(displayState), enabled);
    }

    public int setSpenCoverType(int coverType) {
        return setProperty(Device.SPEN, Command.SPEN_COVER_TYPE, Integer.toString(coverType));
    }

    public String getSpenPosition() {
        return getProperty(Device.SPEN, Property.EPEN_POS);
    }

    public int setSpenPower(int mode) {
        return setProperty(Device.SPEN, Command.SPEN_POWER, Integer.toString(mode));
    }

    public int setSpenBleChargeMode(int mode) {
        return setProperty(Device.SPEN, Command.SPEN_BLE_CHARGING, Integer.toString(mode));
    }

    public int setSpenPdctLowSensitivityEnable(int mode) {
        return setProperty(Device.SPEN, Command.SPEN_PDCT_LOWSENSITIVITY,
                Integer.toString(mode));
    }

    public int setSpenLowCurrentMode(int mode) {
        return setProperty(Device.SPEN, Command.SPEN_LOWCURRENT, Integer.toString(mode));
    }

    public int setSpenPowerSavingMode(int mode) {
        return setProperty(Device.SPEN, Command.SPEN_SAVING_MODE, Integer.toString(mode));
    }

    public int getDeviceEnabled(int devid) {
        if (mService == null) {
            Log.e(TAG, "getDeviceEnabled: service is not enabled");
            return RESULT_NG;
        }
        try {
            return mService.getDeviceEnabled(Device.getFromInt(devid).toInt());
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    public boolean registerListener(int type, String client) {
        if (mService == null) {
            Log.e(TAG, "registerListener: service is not enabled");
            return false;
        }
        try {
            return mService.registerListener(null, type, client);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return false;
        }
    }

    public boolean unregisterListener(int type, String client) {
        if (mService == null) {
            Log.e(TAG, "unregisterListener: service is not enabled");
            return false;
        }
        try {
            return mService.unregisterListener(null, type, client);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return false;
        }
    }

    public boolean registerListener(IBinder binder, int type, String client) {
        if (mService == null) {
            Log.e(TAG, "registerListener: service is not enabled");
            return false;
        }
        try {
            return mService.registerListener(binder, type, client);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return false;
        }
    }

    public boolean unregisterListener(IBinder binder, int type, String client) {
        if (mService == null) {
            Log.e(TAG, "unregisterListener: service is not enabled");
            return false;
        }
        try {
            return mService.unregisterListener(binder, type, client);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return false;
        }
    }

    public int sendRawdataTsp(int devid, int[] data) {
        if (mService == null) {
            Log.e(TAG, "sendRawdataTsp: service is not enabled");
            return RESULT_NG;
        }
        try {
            return mService.sendRawdataTsp(Device.getFromInt(devid).toInt(), data);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    public boolean isSupportMotion(String motionType) {
        if (mService == null) {
            Log.e(TAG, "isSupportMotion: service is not enabled");
            return false;
        }
        try {
            return mService.isSupportMotion(motionType);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return false;
        }
    }

    public boolean isSupportMotion(MotionType motionType) {
        return isSupportMotion(motionType.getName());
    }

    public int enableMotion(String motionType, boolean enable, String client) {
        if (mService == null) {
            Log.e(TAG, "enableMotion: service is not enabled");
            return RESULT_NG;
        }
        try {
            return mService.enableMotion(motionType, enable, client);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    public int enableMotion(MotionType motionType, boolean enable, String client) {
        return enableMotion(motionType.getName(), enable, client);
    }

    public int setMotionControl(String subtype, int control, String client) {
        if (mService == null) {
            Log.e(TAG, "setMotionControl: service is not enabled");
            return RESULT_NG;
        }
        try {
            return mService.setMotionControl(subtype, control, client);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    public int isEnableMotion(String motionType, String client) {
        if (mService == null) {
            Log.e(TAG, "isEnableMotion: service is not enabled");
            return RESULT_NG;
        }
        try {
            return mService.isEnableMotion(motionType, client);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_NG;
        }
    }

    public int isEnableMotion(MotionType motionType, String client) {
        return isEnableMotion(motionType.getName(), client);
    }

    public int getMotionControl(String subtype, String client) {
        if (mService == null) {
            Log.e(TAG, "getMotionControl: service is not enabled");
            return RESULT_NG;
        }
        try {
            return mService.getMotionControl(subtype, client);
        } catch (Exception e) {
            Log.e(TAG, "Failed to call interface: ", e);
            return RESULT_NG;
        }
    }
}
