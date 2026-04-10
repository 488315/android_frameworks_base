package com.samsung.android.hardware.secinputdev;

import android.content.Context;
import android.os.IBinder;
import android.util.ArrayMap;
import android.util.Log;
import android.util.SparseArray;

import com.samsung.android.hardware.secinputdev.utils.Common;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.Command;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.Device;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.DisplayState;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.MotionType;
import com.samsung.android.hardware.secinputdev.utils.SemInputConstants.Property;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;

/**
 * In-tree implementation of Samsung's input-device binder service.
 *
 * <p>This backend remains intentionally lightweight, but it now covers a broader subset of the
 * Samsung framework contract so callers can round-trip more commands and properties without
 * depending on the vendor HAL service.</p>
 */
public class SemInputDeviceManagerService extends ISemInputDeviceManager.Stub {
    private static final String TAG = "SemInputDeviceManagerService";

    private static final String TSP_NODE_MAIN = "/sys/class/sec/tsp/input/enabled";
    private static final String TSP_NODE_TSP2 = "/sys/class/sec/tsp2/input/enabled";
    private static final String SPEN_NODE = "/sys/class/sec/sec_epen/input/enabled";

    private static final String EMPTY = "";
    private static final String RESULT_NA = "NA";
    private static final String RESULT_NG = "NG";

    private static final int FEATURE_TSP = SemInputDeviceManager.SUPPORT_AOT
            | SemInputDeviceManager.SUPPORT_RR120
            | SemInputDeviceManager.SUPPORT_VRR
            | SemInputDeviceManager.SUPPORT_SYSINPUT_ENABLED;
    private static final int FEATURE_SPEN = SemInputDeviceManager.SUPPORT_AOT
            | SemInputDeviceManager.SUPPORT_WIRELESS_TX
            | SemInputDeviceManager.SUPPORT_SYSINPUT_ENABLED;

    private static final String COMMAND_LIST_TSP = String.join(",",
            Arrays.asList(
                    Command.GAME.name(),
                    Command.SCAN_RATE.name(),
                    Command.FAST_RESPONSE.name(),
                    Command.REFRESH_RATE.name(),
                    Command.GLOVE.name(),
                    Command.CLEAR_COVER.name(),
                    Command.ORIENTATION.name(),
                    Command.PROX_LP_SCAN.name(),
                    Command.GRIP_DATA.name(),
                    Command.SIP.name(),
                    Command.NOTE_APP.name(),
                    Command.TEMPERATURE.name(),
                    Command.SPAY.name(),
                    Command.STYLUS.name(),
                    Command.BRUSH.name(),
                    Command.AOD_RECT.name(),
                    Command.AOD_NOTI_RECT.name(),
                    Command.AOD.name(),
                    Command.FOD.name(),
                    Command.FOD_ICON_VISIBLE.name(),
                    Command.FOD_RECT.name(),
                    Command.FOD_LP.name(),
                    Command.SINGLETAP.name(),
                    Command.EAR_DETECT.name(),
                    Command.EXTERNAL_NOISE.name(),
                    Command.TOUCHABLE_AREA.name(),
                    Command.FP_INT_CONTROL.name(),
                    Command.SYNC_CHANGED.name(),
                    Command.POCKET_MODE.name(),
                    Command.LOW_SENSITIVITY.name(),
                    Command.CHARGER.name(),
                    Command.AOT.name(),
                    Command.FOLD_STATE.name(),
                    Command.WIRELESS_CHARGER.name(),
                    Command.TWO_FINGER_DOUBLETAP.name(),
                    Command.ALWAYS_LOW_POWER_MODE.name(),
                    Command.BEZEL.name(),
                    Command.BODY_DETECTION.name(),
                    Command.AWD.name(),
                    Command.NFC_FIELD.name()));

    private static final String COMMAND_LIST_SPEN = String.join(",",
            Arrays.asList(
                    Command.REFRESH_RATE.name(),
                    Command.CLEAR_COVER.name(),
                    Command.AOD.name(),
                    Command.FOLD_STATE.name(),
                    Command.WIRELESS_CHARGER.name(),
                    Command.SPEN_COVER_TYPE.name(),
                    Command.SPEN_SAVING_MODE.name(),
                    Command.SPEN_POWER.name(),
                    Command.SPEN_BLE_CHARGING.name(),
                    Command.SPEN_SCREEN_OFF_MEMO.name(),
                    Command.SPEN_PDCT_LOWSENSITIVITY.name(),
                    Command.SPEN_LOWCURRENT.name(),
                    Command.SPEN_SET_WIRELESS_CHARGER_TX_ID.name()));

    private static final Set<Device> SUPPORTED_DEVICES = EnumSet.of(
            Device.CURRENT_TSP,
            Device.DEFAULT_TSP,
            Device.EXTRA_TSP,
            Device.SPEN);

    private static final ArrayMap<Device, String> DEVICE_NODE_PATHS = new ArrayMap<>();

    static {
        DEVICE_NODE_PATHS.put(Device.DEFAULT_TSP, TSP_NODE_MAIN);
        DEVICE_NODE_PATHS.put(Device.EXTRA_TSP, TSP_NODE_TSP2);
        DEVICE_NODE_PATHS.put(Device.SPEN, SPEN_NODE);
    }

    private final SparseArray<String> mAodActiveAreaByDevice = new SparseArray<>();
    private final SparseArray<String> mEnabledStateByDevice = new SparseArray<>();
    private final ArrayMap<Command, String> mLastCommands = new ArrayMap<>();
    private final ArrayMap<String, String> mPropertyValues = new ArrayMap<>();

    public SemInputDeviceManagerService(Context context) {
        Log.i(TAG, "SemInputDeviceManagerService in-tree backend");
        seedDefaults();
    }

    public static void systemReady() {
        Log.i(TAG, "systemReady");
    }

    private void seedDefaults() {
        for (Device device : SUPPORTED_DEVICES) {
            Device resolved = resolvedDevice(device);
            int devId = resolved.toInt();
            if (resolved == Device.SPEN) {
                String enabled = readNode(DEVICE_NODE_PATHS.get(Device.SPEN), "0");
                mEnabledStateByDevice.put(devId, enabled);
                cacheProperty(resolved, Property.ENABLED, enabled);
                cacheProperty(resolved, Property.FEATURE, Integer.toString(FEATURE_SPEN));
                cacheProperty(resolved, Property.CMD_LIST, COMMAND_LIST_SPEN);
                cacheProperty(resolved, Property.AOD_ENABLE, "0");
                cacheProperty(resolved, Property.BLE_CHARGING, "0");
                cacheProperty(resolved, Property.EPEN_SAVING, "0");
                cacheProperty(resolved, Property.EPEN_MEMO, "0");
                cacheProperty(resolved, Property.EPEN_WCHARGING, "0");
                cacheProperty(resolved, Property.EPEN_POS, RESULT_NA);
            } else if (resolved != Device.CURRENT_TSP) {
                String enabled = readNode(DEVICE_NODE_PATHS.get(resolved), "0");
                mEnabledStateByDevice.put(devId, enabled);
                cacheProperty(resolved, Property.ENABLED, enabled);
                cacheProperty(resolved, Property.FEATURE, Integer.toString(FEATURE_TSP));
                cacheProperty(resolved, Property.CMD_LIST, COMMAND_LIST_TSP);
                cacheProperty(resolved, Property.AOD_ENABLE, "0");
                cacheProperty(resolved, Property.AOD_ACTIVE_AREA, RESULT_NG);
                cacheProperty(resolved, Property.FOD_INFO, RESULT_NA);
                cacheProperty(resolved, Property.FOD_POS, RESULT_NA);
                cacheProperty(resolved, Property.SCRUB_POS, RESULT_NA);
                cacheProperty(resolved, Property.PROX_OFF, "0");
                cacheProperty(resolved, Property.HW_PARAM, RESULT_NA);
                cacheProperty(resolved, Property.LP_DUMP, RESULT_NA);
                cacheProperty(resolved, Property.HAND_EDGE, RESULT_NA);
            }
        }
        cacheProperty(Device.NOT_SPECIFIED, Property.AOD_ENABLE, "0");
        cacheProperty(Device.NOT_SPECIFIED, Property.CMD_LIST, COMMAND_LIST_TSP);
        cacheProperty(Device.NOT_SPECIFIED, Property.FEATURE, Integer.toString(FEATURE_TSP));
    }

    private static Device resolvedDevice(Device device) {
        return device == Device.CURRENT_TSP ? Device.DEFAULT_TSP : device;
    }

    private static boolean isTsp(Device device) {
        Device resolved = resolvedDevice(device);
        return resolved == Device.DEFAULT_TSP || resolved == Device.EXTRA_TSP;
    }

    private static boolean isSpen(Device device) {
        return resolvedDevice(device) == Device.SPEN;
    }

    private static String enabledValueFor(DisplayState state) {
        return state == DisplayState.FORCE_ON ? "1" : "0";
    }

    private static String nodePathFor(Device device) {
        return DEVICE_NODE_PATHS.get(resolvedDevice(device));
    }

    private static String propertyKey(Device device, Property property) {
        return resolvedDevice(device).toInt() + ":" + property.name();
    }

    private void cacheProperty(Device device, Property property, String value) {
        mPropertyValues.put(propertyKey(device, property), value);
    }

    private String getCachedProperty(Device device, Property property, String fallback) {
        String value = mPropertyValues.get(propertyKey(device, property));
        if (value != null) {
            return value;
        }
        if (device != Device.NOT_SPECIFIED) {
            value = mPropertyValues.get(propertyKey(Device.NOT_SPECIFIED, property));
            if (value != null) {
                return value;
            }
        }
        return fallback;
    }

    private static String readNode(String path, String fallback) {
        if (path == null) {
            return fallback;
        }
        try {
            String value = Files.readString(Path.of(path), StandardCharsets.UTF_8).trim();
            return value.isEmpty() ? fallback : value;
        } catch (IOException e) {
            return fallback;
        }
    }

    private static int writeNode(String path, String value) {
        if (path == null) {
            return Common.ERR_NO_DEVICE;
        }
        try {
            Files.writeString(Path.of(path), value, StandardCharsets.UTF_8);
            return Common.ERR_NONE;
        } catch (IOException e) {
            Log.w(TAG, "Failed to write " + path + "=" + value, e);
            return Common.ERR_EXCEPTION;
        }
    }

    private int markEnabled(Device device, String value) {
        Device resolved = resolvedDevice(device);
        mEnabledStateByDevice.put(resolved.toInt(), value);
        cacheProperty(resolved, Property.ENABLED, value);
        return writeNode(nodePathFor(resolved), value);
    }

    private int cacheAodRect(Command command, String value) {
        mLastCommands.put(command, value);
        mAodActiveAreaByDevice.put(Device.DEFAULT_TSP.toInt(), value);
        mAodActiveAreaByDevice.put(Device.EXTRA_TSP.toInt(), value);
        cacheProperty(Device.DEFAULT_TSP, Property.AOD_ACTIVE_AREA, value);
        cacheProperty(Device.EXTRA_TSP, Property.AOD_ACTIVE_AREA, value);
        return Common.ERR_NONE;
    }

    private int setAodEnableInternal(String value) {
        mLastCommands.put(Command.AOD, value);
        cacheProperty(Device.NOT_SPECIFIED, Property.AOD_ENABLE, value);
        cacheProperty(Device.DEFAULT_TSP, Property.AOD_ENABLE, value);
        cacheProperty(Device.EXTRA_TSP, Property.AOD_ENABLE, value);
        cacheProperty(Device.SPEN, Property.AOD_ENABLE, value);
        return Common.ERR_NONE;
    }

    private int setSimpleCommand(Command command, String value) {
        mLastCommands.put(command, value);
        return Common.ERR_NONE;
    }

    private int cacheCommandProperty(Device device, Command command, String value) {
        setSimpleCommand(command, value);
        switch (command) {
            case FOD:
                cacheProperty(device, Property.FOD_INFO, value);
                return Common.ERR_NONE;
            case FOD_RECT:
                cacheProperty(device, Property.FOD_POS, value);
                return Common.ERR_NONE;
            case SPEN_BLE_CHARGING:
                cacheProperty(Device.SPEN, Property.BLE_CHARGING, value);
                return Common.ERR_NONE;
            case SPEN_SAVING_MODE:
                cacheProperty(Device.SPEN, Property.EPEN_SAVING, value);
                return Common.ERR_NONE;
            case SPEN_SCREEN_OFF_MEMO:
                cacheProperty(Device.SPEN, Property.EPEN_MEMO, value);
                return Common.ERR_NONE;
            case WIRELESS_CHARGER:
                if (isSpen(device)) {
                    cacheProperty(Device.SPEN, Property.EPEN_WCHARGING, value);
                }
                return Common.ERR_NONE;
            default:
                return Common.ERR_NONE;
        }
    }

    private int supportResult(Device device) {
        return SUPPORTED_DEVICES.contains(device) ? Common.ERR_NONE : Common.ERR_NO_DEVICE;
    }

    private static int featureFor(Device device) {
        return isSpen(device) ? FEATURE_SPEN : FEATURE_TSP;
    }

    private static String commandListFor(Device device) {
        return isSpen(device) ? COMMAND_LIST_SPEN : COMMAND_LIST_TSP;
    }

    @Override
    public String getKeyPressStateAll() {
        return EMPTY;
    }

    @Override
    public boolean isKeyPressedByKeycode(int keycode) {
        return false;
    }

    @Override
    public boolean registerListener(IBinder binder, int type, String client) {
        Log.d(TAG, "registerListener: unsupported type=" + type + " client=" + client);
        return false;
    }

    @Override
    public boolean unregisterListener(IBinder binder, int type, String client) {
        return true;
    }

    @Override
    public int sendRawdataTsp(int deviceId, int[] data) {
        return Common.ERR_NOT_DEFINED;
    }

    @Override
    public boolean isSupportMotion(String motionType) {
        MotionType type = MotionType.getFromName(motionType);
        return type != MotionType.NONE;
    }

    @Override
    public int enableMotion(String motionType, boolean enable, String client) {
        return Common.ERR_NOT_DEFINED;
    }

    @Override
    public int isEnableMotion(String motionType, String client) {
        return Common.ERR_NOT_DEFINED;
    }

    @Override
    public int setMotionControl(String subtype, int control, String client) {
        return Common.ERR_NOT_DEFINED;
    }

    @Override
    public int getMotionControl(String subtype, String client) {
        return Common.ERR_NOT_DEFINED;
    }

    @Override
    public int getSupportDevice(int deviceId) {
        return supportResult(resolvedDevice(Device.getFromInt(deviceId)));
    }

    @Override
    public int getTspSupportFeature(int deviceId) {
        Device resolved = resolvedDevice(Device.getFromInt(deviceId));
        if (!isTsp(resolved) && !isSpen(resolved)) {
            return 0;
        }
        return featureFor(resolved);
    }

    @Override
    public int getDeviceEnabled(int deviceId) {
        Device resolved = resolvedDevice(Device.getFromInt(deviceId));
        if (supportResult(resolved) != Common.ERR_NONE) {
            return Common.ERR_NO_DEVICE;
        }
        String value = mEnabledStateByDevice.get(resolved.toInt(), "0");
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return Common.ERR_EXCEPTION;
        }
    }

    @Override
    public String getCommandList(int deviceId) {
        Device resolved = resolvedDevice(Device.getFromInt(deviceId));
        return supportResult(resolved) == Common.ERR_NONE ? commandListFor(resolved) : RESULT_NG;
    }

    @Override
    public int setTspEnabled(int devid, int displayState, boolean enabled) {
        Device device = Device.getFromInt(devid);
        if (!isTsp(device)) {
            return Common.ERR_NO_DEVICE;
        }
        return activate(device.toInt(), displayState, enabled);
    }

    @Override
    public int setTemperature(int value) {
        return cacheCommandProperty(Device.NOT_SPECIFIED, Command.TEMPERATURE,
                Integer.toString(value));
    }

    @Override
    public int setAodRect(int left, int top, int right, int bottom) {
        return cacheAodRect(Command.AOD_RECT, left + "," + top + "," + right + "," + bottom);
    }

    @Override
    public int setAodEnable(int mode) {
        return setAodEnableInternal(Integer.toString(mode));
    }

    @Override
    public int setAotEnable(int mode) {
        return cacheCommandProperty(Device.NOT_SPECIFIED, Command.AOT, Integer.toString(mode));
    }

    @Override
    public int setFodEnable(int mode, int arg1, int arg2, int arg3) {
        String value = mode == 1
                ? mode + "," + arg1 + "," + arg2 + "," + arg3
                : Integer.toString(mode);
        return cacheCommandProperty(Device.DEFAULT_TSP, Command.FOD, value);
    }

    @Override
    public int setFodRect(int left, int top, int right, int bottom) {
        return cacheCommandProperty(Device.DEFAULT_TSP, Command.FOD_RECT,
                left + "," + top + "," + right + "," + bottom);
    }

    @Override
    public int setFodLpMode(int mode) {
        return cacheCommandProperty(Device.NOT_SPECIFIED, Command.FOD_LP, Integer.toString(mode));
    }

    @Override
    public int setSingletapEnable(int mode) {
        return cacheCommandProperty(Device.NOT_SPECIFIED, Command.SINGLETAP,
                Integer.toString(mode));
    }

    @Override
    public int setSyncChanged(int mode) {
        return cacheCommandProperty(Device.NOT_SPECIFIED, Command.SYNC_CHANGED,
                Integer.toString(mode));
    }

    @Override
    public int setSpenEnabled(int devid, int displayState, boolean enabled) {
        Device device = Device.getFromInt(devid);
        if (!isSpen(device)) {
            return Common.ERR_NO_DEVICE;
        }
        return activate(device.toInt(), displayState, enabled);
    }

    @Override
    public int activate(int deviceId, int displayState, boolean enabled) {
        Device resolved = resolvedDevice(Device.getFromInt(deviceId));
        if (isTsp(resolved) || isSpen(resolved)) {
            return markEnabled(resolved, enabledValueFor(DisplayState.getFromInt(displayState)));
        }
        return Common.ERR_NO_DEVICE;
    }

    @Override
    public int setCommand(int deviceId, int commandId, String value) {
        Device resolved = resolvedDevice(Device.getFromInt(deviceId));
        Command command = Command.getFromInt(commandId);
        switch (command) {
            case GAME:
            case SCAN_RATE:
            case FAST_RESPONSE:
            case REFRESH_RATE:
            case GLOVE:
            case CLEAR_COVER:
            case ORIENTATION:
            case PROX_LP_SCAN:
            case GRIP_DATA:
            case SIP:
            case NOTE_APP:
            case TEMPERATURE:
            case SPAY:
            case STYLUS:
            case BRUSH:
            case FOD:
            case FOD_ICON_VISIBLE:
            case FOD_RECT:
            case FOD_LP:
            case SINGLETAP:
            case EAR_DETECT:
            case EXTERNAL_NOISE:
            case TOUCHABLE_AREA:
            case FP_INT_CONTROL:
            case SYNC_CHANGED:
            case POCKET_MODE:
            case LOW_SENSITIVITY:
            case CHARGER:
            case AOT:
            case FOLD_STATE:
            case WIRELESS_CHARGER:
            case TWO_FINGER_DOUBLETAP:
            case ALWAYS_LOW_POWER_MODE:
            case BEZEL:
            case BODY_DETECTION:
            case AWD:
            case NFC_FIELD:
                return cacheCommandProperty(resolved, command, value);
            case AOD_RECT:
            case AOD_NOTI_RECT:
                return cacheAodRect(command, value);
            case AOD:
                if (resolved == Device.SPEN || resolved == Device.NOT_SPECIFIED || isTsp(resolved)) {
                    return setAodEnableInternal(value);
                }
                return Common.ERR_NO_DEVICE;
            case SPEN_COVER_TYPE:
            case SPEN_SAVING_MODE:
            case SPEN_POWER:
            case SPEN_BLE_CHARGING:
            case SPEN_SCREEN_OFF_MEMO:
            case SPEN_PDCT_LOWSENSITIVITY:
            case SPEN_LOWCURRENT:
            case SPEN_SET_WIRELESS_CHARGER_TX_ID:
                if (!isSpen(resolved) && resolved != Device.NOT_SPECIFIED) {
                    return Common.ERR_NO_DEVICE;
                }
                return cacheCommandProperty(Device.SPEN, command, value);
            default:
                return command.isExternal() ? cacheCommandProperty(resolved, command, value)
                        : Common.ERR_NOT_DEFINED;
        }
    }

    @Override
    public int setProperty(int deviceId, int propertyId, String value) {
        Device resolved = resolvedDevice(Device.getFromInt(deviceId));
        Property property = Property.getFromInt(propertyId);
        if (supportResult(resolved) != Common.ERR_NONE && resolved != Device.NOT_SPECIFIED) {
            return Common.ERR_NO_DEVICE;
        }
        if (property == Property.ENABLED && resolved != Device.NOT_SPECIFIED) {
            return markEnabled(resolved, value);
        }
        cacheProperty(resolved, property, value);
        return Common.ERR_NONE;
    }

    @Override
    public String getProperty(int deviceId, int propertyId) {
        Device resolved = resolvedDevice(Device.getFromInt(deviceId));
        Property property = Property.getFromInt(propertyId);
        switch (property) {
            case FEATURE:
                return Integer.toString(getTspSupportFeature(resolved.toInt()));
            case CMD_LIST:
                return commandListFor(resolved);
            case AOD_ACTIVE_AREA:
                return mAodActiveAreaByDevice.get(resolved.toInt(), RESULT_NG);
            case AOD_ENABLE:
                return getCachedProperty(resolved, Property.AOD_ENABLE, "0");
            case ENABLED:
                if (resolved == Device.NOT_SPECIFIED) {
                    return RESULT_NA;
                }
                return mEnabledStateByDevice.get(resolved.toInt(), "0");
            case FOD_INFO:
            case FOD_POS:
            case SCRUB_POS:
            case EPEN_POS:
            case PROX_OFF:
            case HW_PARAM:
            case LP_DUMP:
            case BLE_CHARGING:
            case EPEN_SAVING:
            case EPEN_MEMO:
            case HAND_EDGE:
            case EPEN_WCHARGING:
            case CMD:
                return getCachedProperty(resolved, property, RESULT_NA);
            default:
                return getCachedProperty(resolved, property, RESULT_NA);
        }
    }

    @Override
    public String runCommand(int deviceId, String command) {
        Device resolved = resolvedDevice(Device.getFromInt(deviceId));
        if ("support_feature".equals(command) || "get_support_feature".equals(command)) {
            return Integer.toString(featureFor(resolved));
        }
        if ("cmd_list".equals(command) || "get_command_list".equals(command)) {
            return commandListFor(resolved);
        }
        Log.d(TAG, "runCommand unsupported: device=" + resolved + " command=" + command);
        return RESULT_NA;
    }
}
