/*
 * Copyright (C) 2023 The Pixel Experience Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.internal.util.custom;

import android.content.res.Resources;
import android.os.SystemProperties;
import android.provider.Settings;
import android.util.Log;

import com.android.internal.R;

import java.util.Arrays;

/**
 * Utilities for applying per-device {@link android.provider.DeviceConfig} overrides
 * defined in resource overlay arrays.
 *
 * <p>Two overlay arrays drive the behaviour:
 * <ul>
 *   <li>{@code global_device_configs_override} — applied across all namespaces</li>
 *   <li>{@code device_configs_override} — device-specific additions</li>
 * </ul>
 *
 * <p>Each array entry must follow the format {@code namespace/key=value}.
 * Entries that do not contain {@code /} are silently skipped.
 *
 * <p>The entire subsystem can be disabled at runtime via:
 * <pre>  persist.sys.dchooks.enable=false</pre>
 *
 * @hide
 */
public final class DeviceConfigUtils {

    private static final String TAG = DeviceConfigUtils.class.getSimpleName();
    private static final boolean DEBUG = false;

    /**
     * Runtime toggle; read once at class-load time from
     * {@code persist.sys.dchooks.enable} (default {@code true}).
     */
    private static final boolean sEnableDeviceConfigUtils =
            SystemProperties.getBoolean("persist.sys.dchooks.enable", true);

    /**
     * Returns the merged array of all device-config override entries from both
     * {@code global_device_configs_override} and {@code device_configs_override}.
     */
    private static String[] getDeviceConfigsOverride() {
        String[] globalDeviceConfigs =
            Resources.getSystem().getStringArray(R.array.global_device_configs_override);
        String[] deviceConfigs =
            Resources.getSystem().getStringArray(R.array.device_configs_override);
        String[] allDeviceConfigs = Arrays.copyOf(
                globalDeviceConfigs, globalDeviceConfigs.length + deviceConfigs.length);
        System.arraycopy(deviceConfigs, 0, allDeviceConfigs, globalDeviceConfigs.length,
                deviceConfigs.length);
        return allDeviceConfigs;
    }

    /**
     * Returns {@code true} when the given {@code namespace}/{@code property} pair is
     * present in the override arrays and should therefore be protected from external
     * writes (e.g. from GMS acting as the device configurator).
     *
     * @param namespace the {@link android.provider.DeviceConfig} namespace
     * @param property  the property key within that namespace
     */
    public static boolean shouldDenyDeviceConfigControl(String namespace, String property) {
        if (!sEnableDeviceConfigUtils) return false;

        logd("shouldDenyDeviceConfigControl namespace=" + namespace + " property=" + property);
        for (String p : getDeviceConfigsOverride()) {
            String[] kv = p.split("=", 2);
            String fullKey = kv[0];
            String[] nsKey = fullKey.split("/", 2);
            if (nsKey.length < 2) continue;
            if (nsKey[0].equals(namespace) && nsKey[1].equals(property)) {
                logd("shouldDenyDeviceConfigControl: deny namespace=" + namespace
                        + " property=" + property);
                return true;
            }
        }
        logd("shouldDenyDeviceConfigControl: allow namespace=" + namespace
                + " property=" + property);
        return false;
    }

    /**
     * Writes all override entries from the overlay arrays into
     * {@link android.provider.Settings.Config}, optionally skipping entries
     * whose namespace or key matches the provided filter arguments.
     *
     * <p>Called on boot completion and after {@code setStrings}/{@code resetToDefaults}
     * to re-apply any overrides that GMS may have clobbered.
     *
     * @param filterNamespace if non-null, entries with this namespace are skipped
     * @param filterProperty  if non-null, entries with this key are skipped
     */
    public static void setDefaultProperties(String filterNamespace, String filterProperty) {
        if (!sEnableDeviceConfigUtils) return;

        logd("setDefaultProperties");
        for (String p : getDeviceConfigsOverride()) {
            String[] kv = p.split("=", 2);
            String fullKey = kv[0];
            String[] nsKey = fullKey.split("/", 2);
            if (nsKey.length < 2) continue;

            String namespace = nsKey[0];
            String key = nsKey[1];

            if (filterNamespace != null && filterNamespace.equals(namespace)) {
                continue;
            }
            if (filterProperty != null && filterProperty.equals(key)) {
                continue;
            }

            String value = kv.length > 1 ? kv[1] : "";
            Settings.Config.putString(namespace, key, value, false);
        }
    }

    private static void logd(String msg) {
        if (DEBUG) Log.d(TAG, msg);
    }
}
