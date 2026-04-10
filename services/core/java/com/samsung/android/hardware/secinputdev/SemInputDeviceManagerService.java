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
 * Minimal in-tree implementation of Samsung's input-device binder service.
 *
 * <p>This backend is intentionally small: it provides the touch and AOD hooks
 * that current framework callers use, while returning stable defaults for the
 * wider Samsung API surface. The full vendor service can be layered back on top
 * later without changing the client-facing framework contract.</p>
 */
public class SemInputDeviceManagerService extends ISemInputDeviceManager.Stub {
    private static final String TAG = "SemInputDeviceManagerService";

    private static final String TSP_NODE_MAIN = "/sys/class/sec/tsp/input/enabled";
    private static final String TSP_NODE_TSP2 = "/sys/class/sec/tsp2/input/enabled";
    private static final String SPEN_NODE = "/sys/class/sec/sec_epen/input/enabled";

    private static final String EMPTY = "";
    private static final String RESULT_NA = "NA";
    private static final String RESULT_NG = "NG";
    private static final String COMMAND_LIST = String.join(",",
            Arrays.asList(
                    Command.AOD_RECT.name(),
                    Command.AOD_NOTI_RECT.name(),
                    Command.AOD.name(),
                    Command.SINGLETAP.name(),
                    Command.SYNC_CHANGED.name(),
                    Command.GRIP_DATA.name(),
                    Command.FOD.name(),
                    Command.FOD_RECT.name(),
                    Command.FOD_LP.name(),
                    Command.WIRELESS_CHARGER.name(),
                    Command.LOW_SENSITIVITY.name()));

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
    private final ArrayMap<Property, String> mLastProperties = new ArrayMap<>();

    public SemInputDeviceManagerService(Context context) {
        Log.i(TAG, "SemInputDeviceManagerService in-tree backend");
        seedDefaults();
    }

    public static void systemReady() {
        Log.i(TAG, "systemReady");
    }

    private void seedDefaults() {
        for (Device device : SUPPORTED_DEVICES) {
            int devId = resolvedDevice(device).toInt();
            if (device == Device.SPEN) {
                mEnabledStateByDevice.put(devId, readNode(DEVICE_NODE_PATHS.get(Device.SPEN), "0"));
            } else if (device != Device.CURRENT_TSP) {
                mEnabledStateByDevice.put(devId, readNode(DEVICE_NODE_PATHS.get(device), "0"));
            }
        }
        mLastProperties.put(Property.AOD_ENABLE, "0");
        mLastProperties.put(Property.ENABLED, "0");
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
        mLastProperties.put(Property.ENABLED, value);
        return writeNode(nodePathFor(resolved), value);
    }

    private int cacheAodRect(Command command, String value) {
        mLastCommands.put(command, value);
        mAodActiveAreaByDevice.put(Device.DEFAULT_TSP.toInt(), value);
        mAodActiveAreaByDevice.put(Device.EXTRA_TSP.toInt(), value);
        mLastProperties.put(Property.AOD_ACTIVE_AREA, value);
        return Common.ERR_NONE;
    }

    private int setAodEnableInternal(String value) {
        mLastCommands.put(Command.AOD, value);
        mLastProperties.put(Property.AOD_ENABLE, value);
        return Common.ERR_NONE;
    }

    private int setSimpleCommand(Command command, String value) {
        mLastCommands.put(command, value);
        return Common.ERR_NONE;
    }

    private int supportResult(Device device) {
        return SUPPORTED_DEVICES.contains(device) ? Common.ERR_NONE : Common.ERR_NO_DEVICE;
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
    public int sendRawdataTsp(Device device, int[] data) {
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
    public int getSupportDevice(Device device) {
        return supportResult(resolvedDevice(device));
    }

    @Override
    public int getTspSupportFeature(Device device) {
        Device resolved = resolvedDevice(device);
        if (!isTsp(resolved) && !isSpen(resolved)) {
            return 0;
        }
        return SemInputDeviceManager.SUPPORT_AOT | SemInputDeviceManager.SUPPORT_SYSINPUT_ENABLED;
    }

    @Override
    public int getDeviceEnabled(Device device) {
        Device resolved = resolvedDevice(device);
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
    public String getCommandList(Device device) {
        return supportResult(resolvedDevice(device)) == Common.ERR_NONE ? COMMAND_LIST : RESULT_NG;
    }

    @Override
    public int setTspEnabled(int devid, int displayState, boolean enabled) {
        Device device = Device.getFromInt(devid);
        if (!isTsp(device)) {
            return Common.ERR_NO_DEVICE;
        }
        return activate(device, DisplayState.getFromInt(displayState), enabled);
    }

    @Override
    public int setTemperature(int value) {
        return setSimpleCommand(Command.TEMPERATURE, Integer.toString(value));
    }

    @Override
    public int setAodRect(int left, int top, int right, int bottom) {
        return cacheAodRect(Command.AOD_RECT,
                left + "," + top + "," + right + "," + bottom);
    }

    @Override
    public int setAodEnable(int mode) {
        return setAodEnableInternal(Integer.toString(mode));
    }

    @Override
    public int setAotEnable(int mode) {
        return setSimpleCommand(Command.AOT, Integer.toString(mode));
    }

    @Override
    public int setFodEnable(int mode, int arg1, int arg2, int arg3) {
        String value = mode == 1
                ? mode + "," + arg1 + "," + arg2 + "," + arg3
                : Integer.toString(mode);
        return setSimpleCommand(Command.FOD, value);
    }

    @Override
    public int setFodRect(int left, int top, int right, int bottom) {
        return setSimpleCommand(Command.FOD_RECT,
                left + "," + top + "," + right + "," + bottom);
    }

    @Override
    public int setFodLpMode(int mode) {
        return setSimpleCommand(Command.FOD_LP, Integer.toString(mode));
    }

    @Override
    public int setSingletapEnable(int mode) {
        return setSimpleCommand(Command.SINGLETAP, Integer.toString(mode));
    }

    @Override
    public int setSyncChanged(int mode) {
        return setSimpleCommand(Command.SYNC_CHANGED, Integer.toString(mode));
    }

    @Override
    public int setSpenEnabled(int devid, int displayState, boolean enabled) {
        Device device = Device.getFromInt(devid);
        if (!isSpen(device)) {
            return Common.ERR_NO_DEVICE;
        }
        return activate(device, DisplayState.getFromInt(displayState), enabled);
    }

    @Override
    public int activate(Device device, DisplayState displayState, boolean enabled) {
        Device resolved = resolvedDevice(device);
        if (isTsp(resolved) || isSpen(resolved)) {
            return markEnabled(resolved, enabledValueFor(displayState));
        }
        return Common.ERR_NO_DEVICE;
    }

    @Override
    public int setCommand(Device device, Command command, String value) {
        Device resolved = resolvedDevice(device);
        switch (command) {
            case AOD_RECT:
            case AOD_NOTI_RECT:
                return cacheAodRect(command, value);
            case AOD:
                return setAodEnableInternal(value);
            case SINGLETAP:
            case SYNC_CHANGED:
            case GRIP_DATA:
            case FOD:
            case FOD_RECT:
            case FOD_LP:
            case TEMPERATURE:
            case LOW_SENSITIVITY:
            case WIRELESS_CHARGER:
                return setSimpleCommand(command, value);
            case CLEAR_COVER:
            case SPEN_COVER_TYPE:
            case SPEN_SAVING_MODE:
            case SPEN_POWER:
            case SPEN_BLE_CHARGING:
            case SPEN_SCREEN_OFF_MEMO:
            case SPEN_PDCT_LOWSENSITIVITY:
            case SPEN_LOWCURRENT:
            case ALWAYS_LOW_POWER_MODE:
                if (!isSpen(resolved) && resolved != Device.NOT_SPECIFIED) {
                    return Common.ERR_NO_DEVICE;
                }
                return setSimpleCommand(command, value);
            default:
                return command.isExternal() ? setSimpleCommand(command, value)
                        : Common.ERR_NOT_DEFINED;
        }
    }

    @Override
    public int setProperty(Device device, Property property, String value) {
        Device resolved = resolvedDevice(device);
        if (supportResult(resolved) != Common.ERR_NONE && resolved != Device.NOT_SPECIFIED) {
            return Common.ERR_NO_DEVICE;
        }
        mLastProperties.put(property, value);
        if (property == Property.ENABLED && resolved != Device.NOT_SPECIFIED) {
            return markEnabled(resolved, value);
        }
        return Common.ERR_NONE;
    }

    @Override
    public String getProperty(Device device, Property property) {
        Device resolved = resolvedDevice(device);
        switch (property) {
            case FEATURE:
                return Integer.toString(getTspSupportFeature(resolved));
            case CMD_LIST:
                return getCommandList(resolved);
            case AOD_ACTIVE_AREA:
                return mAodActiveAreaByDevice.get(resolved.toInt(), RESULT_NG);
            case AOD_ENABLE:
                return mLastProperties.getOrDefault(Property.AOD_ENABLE, "0");
            case ENABLED:
                if (resolved == Device.NOT_SPECIFIED) {
                    return RESULT_NA;
                }
                return mEnabledStateByDevice.get(resolved.toInt(), "0");
            default:
                String value = mLastProperties.get(property);
                return value != null ? value : RESULT_NA;
        }
    }

    @Override
    public String runCommand(Device device, String command) {
        Log.d(TAG, "runCommand unsupported: device=" + device + " command=" + command);
        return RESULT_NG;
    }
}
