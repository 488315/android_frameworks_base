/*
 * Copyright (C) 2021 The Android Open Source Project
 *           (C) 2023 ArrowOS
 *           (C) 2023 The LibreMobileOS Foundation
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

package com.android.internal.util.custom;

import android.app.Application;
import android.content.Context;
import android.os.Build;
import android.os.SystemProperties;
import android.text.TextUtils;
import android.util.Log;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Hooks applied during {@link android.app.Instrumentation#newApplication} to spoof
 * {@link android.os.Build} properties for specific packages that require a Pixel XL
 * fingerprint to function correctly (e.g. Google Photos unlimited storage, Snapchat
 * camera features).
 *
 * <p>Spoofing is controlled per package via system properties:
 * <ul>
 *   <li>{@code persist.sys.pp.photos} — enable Photos spoof (default {@code true})</li>
 *   <li>{@code persist.sys.pp.snapchat} — enable Snapchat spoof (default {@code false})</li>
 * </ul>
 *
 * @hide
 */
public final class AttestationHooks {

    private static final String TAG = "AttestationHooks";
    private static final boolean DEBUG = false;

    private static final String PACKAGE_PHOTOS = "com.google.android.apps.photos";
    private static final String PACKAGE_SNAPCHAT = "com.snapchat.android";

    /** System property key to toggle Google Photos build-prop spoof. */
    private static final String SPOOF_PHOTOS = "persist.sys.pp.photos";

    /** System property key to toggle Snapchat build-prop spoof. */
    private static final String SPOOF_SNAPCHAT = "persist.sys.pp.snapchat";

    /**
     * Build props spoofed to Pixel XL (marlin, Android 10).
     * Photos uses this fingerprint to unlock original-quality backup.
     */
    private static final Map<String, Object> sPixelXLProps = Map.of(
        "BRAND", "google",
        "MANUFACTURER", "Google",
        "DEVICE", "marlin",
        "PRODUCT", "marlin",
        "MODEL", "Pixel XL",
        "FINGERPRINT", "google/marlin/marlin:10/QP1A.191005.007.A3/5972272:user/release-keys"
    );

    private static volatile String sProcessName;

    private AttestationHooks() { }

    /**
     * Called once per process during {@link android.app.Instrumentation#newApplication}.
     * Applies {@link Build} property overrides for packages that require a specific
     * device fingerprint.
     *
     * @param context the application context for the process being initialised
     */
    public static void setProps(Context context) {
        final String packageName = context.getPackageName();
        final String processName = Application.getProcessName();

        if (TextUtils.isEmpty(packageName) || processName == null) {
            return;
        }

        sProcessName = processName;

        boolean isPhotosSpoofEnabled = SystemProperties.getBoolean(SPOOF_PHOTOS, true);

        if (packageName.equals(PACKAGE_PHOTOS)) {
            if (!isPhotosSpoofEnabled) {
                return;
            } else {
                sPixelXLProps.forEach(AttestationHooks::setPropValue);
            }
        }

        if (packageName.equals(PACKAGE_SNAPCHAT)) {
            if (SystemProperties.getBoolean(SPOOF_SNAPCHAT, false)) {
                sPixelXLProps.forEach(AttestationHooks::setPropValue);
            }
        }
    }

    /**
     * Sets a single {@link Build} field by name via reflection.
     *
     * @param key   the exact field name in {@link Build} (e.g. {@code "MODEL"})
     * @param value the value to assign; will be stringified if the field is not primitive
     */
    private static void setPropValue(String key, Object value) {
        try {
            dlog("Setting prop " + key + " to " + value.toString());
            Field field = Build.class.getDeclaredField(key);
            field.setAccessible(true);
            field.set(null, value);
            field.setAccessible(false);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            Log.e(TAG, "Failed to set prop " + key, e);
        }
    }

    /**
     * Logs {@code msg} at DEBUG level when {@link #DEBUG} is {@code true}.
     *
     * @param msg the message to log; process name is prepended automatically
     */
    public static void dlog(String msg) {
        if (DEBUG) Log.d(TAG, "[" + sProcessName + "] " + msg);
    }
}
