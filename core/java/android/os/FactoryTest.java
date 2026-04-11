/*
 * Copyright (C) 2012 The Android Open Source Project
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

package android.os;

import android.content.Context;
import android.provider.Settings;
import android.telephony.TelephonyManager;
import android.util.Log;

import com.android.internal.os.RoSystemProperties;

import java.io.File;

/**
 * Provides support for in-place factory test functions.
 *
 * This class provides a few properties that alter the normal operation of the system
 * during factory testing.
 *
 * @hide
 */
public final class FactoryTest {
    private static final String TAG = "FactoryTest";

    public static final int FACTORY_TEST_OFF = 0;
    public static final int FACTORY_TEST_LOW_LEVEL = 1;
    public static final int FACTORY_TEST_HIGH_LEVEL = 2;
    public static final int OPTION_SCREEN_LOCK = 0;
    public static final int OPTION_FACTORY_APP = 1;

    /**
     * Gets the current factory test mode.
     *
     * @return One of: {@link #FACTORY_TEST_OFF}, {@link #FACTORY_TEST_LOW_LEVEL},
     * or {@link #FACTORY_TEST_HIGH_LEVEL}.
     */
    public static int getMode() {
        return RoSystemProperties.FACTORYTEST;
    }

    /**
     * When true, long-press on power should immediately cause the device to
     * shut down, without prompting the user.
     */
    public static boolean isLongPressOnPowerOffEnabled() {
        return SystemProperties.getInt("factory.long_press_power_off", 0) != 0;
    }

    public static boolean isFactoryPBAPhase() {
        return "PBA".equals(SystemProperties.get("ril.factory_mode"));
    }

    /**
     * @deprecated Prefer {@link #isFactoryMode()}.
     */
    @Deprecated
    public static boolean isFactoryMode(Context context, TelephonyManager telephonyManager) {
        if (isFactoryBinary()) {
            Log.d(TAG, "Binary type is factory");
            return true;
        }
        if (isAutomaticTestMode(context)) {
            Log.d(TAG, "Factory mode enabled by automation flag");
            return true;
        }
        if (telephonyManager != null
                && "999999999999999".equals(telephonyManager.getSubscriberId())) {
            Log.d(TAG, "Factory mode enabled by subscriber id");
            return true;
        }
        if (isFactoryApk()) {
            Log.d(TAG, "Factory mode enabled by launcher marker");
            return true;
        }
        return false;
    }

    public static boolean isAutomaticTestMode(Context context) {
        if (context == null) {
            return false;
        }
        boolean enabled = Settings.System.getInt(
                context.getContentResolver(), "SHOULD_SHUT_DOWN", 0) == 1;
        if (enabled) {
            Log.d(TAG, "Automatic test mode enabled");
        }
        return enabled;
    }

    public static boolean checkAutomationTestOption(Context context, int option) {
        Log.d(TAG, "checkAutomationTestOption(): option=" + option);
        if (context == null) {
            return false;
        }
        if (option == OPTION_SCREEN_LOCK) {
            int value = Settings.System.getInt(
                    context.getContentResolver(), "OPTION_SCREEN_LOCK", 0);
            Log.d(TAG, "checkAutomationTestOption(): screen_lock=" + value);
            return value == 1;
        }
        if (option == OPTION_FACTORY_APP) {
            int value = Settings.System.getInt(
                    context.getContentResolver(), "OPTION_FACTORY_APP", 0);
            Log.d(TAG, "checkAutomationTestOption(): factory_app=" + value);
            return value == 1;
        }
        return false;
    }

    public static boolean isFactoryMode() {
        return isFactoryBinary() || isFactoryApk();
    }

    public static boolean isFactoryBinary() {
        return "factory".equalsIgnoreCase(
                SystemProperties.get("ro.factory.factory_binary", "unknown"));
    }

    public static boolean isFactoryApk() {
        return new File("/data/data/com.samsung.android.FactoryTestLauncher/factoryMode").exists();
    }

    public static String getBuildType() {
        String buildType = SystemProperties.get("ro.build.type", "unknown");
        Log.i(TAG, "getBuildType=" + buildType);
        return buildType;
    }

    public static boolean isRunningFactoryApp() {
        String value = SystemProperties.get("sys.factory.runningFactoryApp", "false");
        boolean running = Boolean.parseBoolean(value);
        if (running) {
            Log.i(TAG, "isRunningFactoryApp=" + value);
        }
        return running;
    }

    public static boolean setRunningFactoryApp(boolean running) {
        SystemProperties.set("sys.factory.runningFactoryApp", Boolean.toString(running));
        Log.i(TAG, "setRunningFactoryApp=" + isRunningFactoryApp());
        return true;
    }

    public static boolean needBlockingPowerKey() {
        if (!isFactoryBinary()) {
            return false;
        }
        String value = SystemProperties.get("sys.factory.blockingPowerKey", "false");
        boolean blocking = Boolean.parseBoolean(value);
        if (blocking) {
            Log.i(TAG, "needBlockingPowerKey=" + value);
        }
        return blocking;
    }

    public static boolean setBlockingPowerKey(boolean blocking) {
        if (!isFactoryBinary()) {
            return false;
        }
        SystemProperties.set("sys.factory.blockingPowerKey", Boolean.toString(blocking));
        Log.i(TAG, "setBlockingPowerKey=" + needBlockingPowerKey());
        return true;
    }
}
