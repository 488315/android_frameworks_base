package com.samsung.android.hardware.secinputdev.utils;

import android.os.Parcel;
import android.os.Parcelable;

public final class SemInputConstants {
    private SemInputConstants() {}

    public enum Command implements Parcelable {
        NONE(0, false, false),
        GAME(1, false, true),
        SCAN_RATE(2, false, true),
        REFRESH_RATE(3, false, true),
        GLOVE(4, false, true),
        CLEAR_COVER(5, true, false),
        ORIENTATION(6, false, true),
        PROX_LP_SCAN(7, false, false),
        GRIP_DATA(8, true, false),
        SIP(9, true, false),
        NOTE_APP(10, true, true),
        TEMPERATURE(11, true, false),
        SPAY(12, true, true),
        STYLUS(13, true, false),
        BRUSH(14, true, false),
        AOD_RECT(15, true, false),
        AOD(16, true, true),
        FOD(17, true, true),
        FOD_ICON_VISIBLE(18, true, false),
        FOD_RECT(19, true, true),
        FOD_LP(20, true, true),
        SINGLETAP(21, true, true),
        EAR_DETECT(22, false, false),
        EXTERNAL_NOISE(23, false, true),
        TOUCHABLE_AREA(24, true, false),
        FP_INT_CONTROL(25, false, false),
        SYNC_CHANGED(26, true, false),
        POCKET_MODE(27, true, true),
        LOW_SENSITIVITY(28, true, true),
        CHARGER(29, false, true),
        AOT(30, false, true),
        FOLD_STATE(31, false, true),
        WIRELESS_CHARGER(32, true, true),
        TWO_FINGER_DOUBLETAP(33, false, true),
        SPEN_COVER_TYPE(34, true, true),
        SPEN_SAVING_MODE(35, true, true),
        SPEN_POWER(36, true, true),
        SPEN_BLE_CHARGING(37, true, true),
        SPEN_SCREEN_OFF_MEMO(38, false, true),
        SPEN_PDCT_LOWSENSITIVITY(39, true, true),
        SPEN_LOWCURRENT(40, true, false),
        ALWAYS_LOW_POWER_MODE(41, true, false),
        BEZEL(42, false, false),
        BODY_DETECTION(43, false, false),
        AWD(44, false, false),
        NFC_FIELD(45, false, false),
        SPEN_SET_WIRELESS_CHARGER_TX_ID(46, false, false),
        AOD_NOTI_RECT(47, true, false),
        FAST_RESPONSE(48, false, true);

        public static final Creator<Command> CREATOR = new Creator<Command>() {
            @Override
            public Command createFromParcel(Parcel source) {
                return getFromInt(source.readInt());
            }

            @Override
            public Command[] newArray(int size) {
                return new Command[size];
            }
        };

        private final int mValue;
        private final boolean mExternal;
        private final boolean mNeedUpdate;

        Command(int value, boolean external, boolean needUpdate) {
            mValue = value;
            mExternal = external;
            mNeedUpdate = needUpdate;
        }

        public int toInt() {
            return mValue;
        }

        public boolean isExternal() {
            return mExternal;
        }

        public boolean needUpdate() {
            return mNeedUpdate;
        }

        public static Command getFromInt(int value) {
            for (Command command : values()) {
                if (command.mValue == value) {
                    return command;
                }
            }
            return NONE;
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(mValue);
        }
    }

    public enum Device implements Parcelable {
        CURRENT_TSP(0, ""),
        DEFAULT_TSP(1, "TSP"),
        EXTRA_TSP(2, "TSP_SUB"),
        SPEN(11, "SPEN"),
        KEY(21, "KEY"),
        KEYBOARD(31, "KEYBOARD"),
        TAAS(41, "TAAS"),
        NOT_SPECIFIED(100, "");

        public static final Creator<Device> CREATOR = new Creator<Device>() {
            @Override
            public Device createFromParcel(Parcel source) {
                return getFromInt(source.readInt());
            }

            @Override
            public Device[] newArray(int size) {
                return new Device[size];
            }
        };

        private final int mValue;
        private final String mName;

        Device(int value, String name) {
            mValue = value;
            mName = name;
        }

        public int toInt() {
            return mValue;
        }

        public static Device getFromInt(int value) {
            for (Device device : values()) {
                if (device.mValue == value) {
                    return device;
                }
            }
            return NOT_SPECIFIED;
        }

        public String getName() {
            return mName;
        }

        @Override
        public String toString() {
            return mName + "[" + mValue + "]";
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(mValue);
        }
    }

    public enum DisplayState implements Parcelable {
        SHUTDOWN(-1, false),
        NONE(0, false),
        OFF(1, false),
        ON(2, false),
        DOZE(3, false),
        DOZE_SUSPEND(4, false),
        FORCE_OFF(21, true),
        FORCE_ON(22, true);

        public static final Creator<DisplayState> CREATOR = new Creator<DisplayState>() {
            @Override
            public DisplayState createFromParcel(Parcel source) {
                return getFromInt(source.readInt());
            }

            @Override
            public DisplayState[] newArray(int size) {
                return new DisplayState[size];
            }
        };

        private final int mValue;
        private final boolean mExternal;

        DisplayState(int value, boolean external) {
            mValue = value;
            mExternal = external;
        }

        public int toInt() {
            return mValue;
        }

        public boolean isExternal() {
            return mExternal;
        }

        public static DisplayState getFromInt(int value) {
            for (DisplayState state : values()) {
                if (state.mValue == value) {
                    return state;
                }
            }
            return NONE;
        }

        @Override
        public String toString() {
            return name() + "[" + mValue + "]";
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(mValue);
        }
    }

    public enum Property implements Parcelable {
        NONE(0, "", false, false),
        FEATURE(1, "support_feature", false, false),
        CMD_LIST(2, "cmd_list", false, false),
        SCRUB_POS(3, "scrub_pos", true, false),
        FOD_INFO(4, "fod_info", true, false),
        FOD_POS(5, "fod_pos", true, false),
        AOD_ACTIVE_AREA(6, "aod_active_area", true, false),
        AOD_ENABLE(7, "aod_enable", false, false),
        EPEN_POS(8, "get_epen_pos", true, false),
        PROX_OFF(9, "prox_power_off", false, true),
        HW_PARAM(10, "hw_param", false, false),
        LP_DUMP(11, "get_lp_dump", false, false),
        BLE_CHARGING(12, "epen_ble_charging_mode", false, false),
        EPEN_SAVING(13, "epen_saving_mode", false, false),
        EPEN_MEMO(14, "screen_off_memo_enable", false, false),
        HAND_EDGE(15, "hand_edge", false, false),
        EPEN_WCHARGING(16, "epen_wcharging_mode", false, false),
        ENABLED(17, "enabled", false, false),
        CMD(18, "cmd", false, false);

        public static final Creator<Property> CREATOR = new Creator<Property>() {
            @Override
            public Property createFromParcel(Parcel source) {
                return getFromInt(source.readInt());
            }

            @Override
            public Property[] newArray(int size) {
                return new Property[size];
            }
        };

        private final int mValue;
        private final String mNodeName;
        private final boolean mExternalRead;
        private final boolean mExternalWrite;

        Property(int value, String nodeName, boolean externalRead, boolean externalWrite) {
            mValue = value;
            mNodeName = nodeName;
            mExternalRead = externalRead;
            mExternalWrite = externalWrite;
        }

        public int toInt() {
            return mValue;
        }

        public boolean isExternalRead() {
            return mExternalRead;
        }

        public boolean isExternalWrite() {
            return mExternalWrite;
        }

        public static Property getFromInt(int value) {
            for (Property property : values()) {
                if (property.mValue == value) {
                    return property;
                }
            }
            return NONE;
        }

        public String getNodeName() {
            return mNodeName;
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(mValue);
        }
    }

    public enum MotionType implements Parcelable {
        NONE(0, "NONE", 0),
        PALM_MUTE(1, "PALM", 1048576),
        PALM_SWIPE(2, "PALM_SWIPE", 4194304),
        EAR_DETECTION(3, "EAR_DETECTION", 0),
        GRIP_FILTER(4, "GRIP_FILTER", 0),
        AIVF(5, "AIVF", 2097152),
        AWD(6, "AWD", 8388608),
        STREAM(7, "STREAM", -1),
        CALLBACK(8, "CALLBACK", -1),
        APD(9, "POCKET_DETECT", 524288);

        public static final Creator<MotionType> CREATOR = new Creator<MotionType>() {
            @Override
            public MotionType createFromParcel(Parcel source) {
                return getFromInt(source.readInt());
            }

            @Override
            public MotionType[] newArray(int size) {
                return new MotionType[size];
            }
        };

        private final int mValue;
        private final String mName;
        private final int mFeature;

        MotionType(int value, String name, int feature) {
            mValue = value;
            mName = name;
            mFeature = feature;
        }

        public int toInt() {
            return mValue;
        }

        public String getName() {
            return mName;
        }

        public static MotionType getFromInt(int value) {
            for (MotionType motionType : values()) {
                if (motionType.mValue == value) {
                    return motionType;
                }
            }
            return NONE;
        }

        public static MotionType getFromName(String name) {
            for (MotionType motionType : values()) {
                if (motionType.mName.equals(name)) {
                    return motionType;
                }
            }
            return NONE;
        }

        public boolean isFeatureEnabled(int features) {
            return (mFeature & features) != 0;
        }

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(mValue);
        }
    }
}
