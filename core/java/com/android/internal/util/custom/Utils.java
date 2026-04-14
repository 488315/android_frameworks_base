/*
 * Copyright (C) 2026 The Android Open Source Project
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

import android.annotation.NonNull;
import android.annotation.Nullable;
import android.app.ActivityManager;
import android.app.IActivityManager;
import android.content.Context;
import android.content.om.OverlayIdentifier;
import android.content.om.OverlayInfo;
import android.content.om.OverlayManager;
import android.content.om.OverlayManagerTransaction;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.PowerManager;
import android.os.RemoteException;
import android.os.SystemClock;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.util.Slog;

import java.util.List;

/**
 * Miscellaneous internal compatibility helpers.
 *
 * @hide
 */
public final class Utils {
    private static final String TAG = "Utils";
    private static final String NAV_BAR_MODE_OVERRIDE = "qemu.hw.mainkeys";

    private Utils() {}

    /**
     * Kills and restarts the named application process on a background thread.
     *
     * @param appName the process name to restart (matched against
     *                {@link ActivityManager.RunningAppProcessInfo#processName})
     * @param context a {@link Context} used to obtain the {@link ActivityManager}
     */
    public static void restartApp(@NonNull String appName, @NonNull Context context) {
        new Thread(() -> {
            try {
                final ActivityManager am =
                        (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
                final IActivityManager ams = ActivityManager.getService();
                for (ActivityManager.RunningAppProcessInfo app : am.getRunningAppProcesses()) {
                    if (appName.equals(app.processName)) {
                        ams.killApplicationProcess(app.processName, app.uid);
                        break;
                    }
                }
            } catch (RemoteException e) {
                Slog.e(TAG, "Failed to restart app: " + appName, e);
            }
        }).start();
    }

    /**
     * Returns whether the supplied package exists. For compatibility with existing callers, a
     * {@code null} package name is treated as installed.
     */
    public static boolean isPackageInstalled(@NonNull Context context, @Nullable String packageName,
            boolean ignoreState) {
        if (packageName == null) {
            return true;
        }

        final ApplicationInfo applicationInfo;
        try {
            applicationInfo = context.getPackageManager().getApplicationInfo(
                    packageName, PackageManager.ApplicationInfoFlags.of(0));
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }

        return ignoreState || applicationInfo.enabled;
    }

    public static boolean isPackageInstalled(@NonNull Context context, @Nullable String packageName) {
        return isPackageInstalled(context, packageName, true);
    }

    public static boolean isPackageEnabled(@NonNull Context context, @NonNull String packageName) {
        try {
            return context.getPackageManager().getApplicationInfo(
                    packageName, PackageManager.ApplicationInfoFlags.of(0)).enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static void switchScreenOff(@NonNull Context context) {
        final PowerManager powerManager = context.getSystemService(PowerManager.class);
        if (powerManager != null) {
            powerManager.goToSleep(SystemClock.uptimeMillis());
        }
    }

    public static boolean deviceHasFlashlight(@NonNull Context context) {
        return context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH);
    }

    /**
     * Returns the default navigation bar state, including the emulator override used by framework
     * policy code.
     */
    public static boolean hasNavbarByDefault(@NonNull Context context) {
        boolean hasNavigationBar = context.getResources().getBoolean(
                com.android.internal.R.bool.config_showNavigationBar);
        final String override = SystemProperties.get(NAV_BAR_MODE_OVERRIDE);
        if ("1".equals(override)) {
            hasNavigationBar = false;
        } else if ("0".equals(override)) {
            hasNavigationBar = true;
        }
        return hasNavigationBar;
    }

    /**
     * Enables or disables the named overlay for the current user.
     *
     * @param context     context used to obtain {@link OverlayManager}
     * @param overlayName package name, or {@code "target:overlayName"} for a named overlay
     * @param enable      {@code true} to enable, {@code false} to disable
     */
    public static void toggleOverlay(@NonNull Context context, @NonNull String overlayName,
            boolean enable) {
        final OverlayManager overlayManager = context.getSystemService(OverlayManager.class);
        if (overlayManager == null) {
            Slog.e(TAG, "OverlayManager is not available");
            return;
        }
        final OverlayIdentifier overlayId = getOverlayID(overlayManager, overlayName);
        if (overlayId == null) {
            Slog.e(TAG, "Overlay ID not found for " + overlayName);
            return;
        }
        final OverlayManagerTransaction.Builder transaction =
                new OverlayManagerTransaction.Builder();
        transaction.setEnabled(overlayId, enable, UserHandle.USER_CURRENT);
        try {
            overlayManager.commit(transaction.build());
        } catch (SecurityException e) {
            Slog.e(TAG, "Permission denied toggling overlay: " + overlayName, e);
        }
    }

    private static OverlayIdentifier getOverlayID(OverlayManager overlayManager, String name) {
        try {
            if (name.contains(":")) {
                final String[] parts = name.split(":", 2);
                final List<OverlayInfo> infos =
                        overlayManager.getOverlayInfosForTarget(parts[0], UserHandle.CURRENT);
                for (OverlayInfo info : infos) {
                    if (parts[1].equals(info.getOverlayName())) {
                        return info.getOverlayIdentifier();
                    }
                }
            } else {
                final OverlayInfo info =
                        overlayManager.getOverlayInfo(name, UserHandle.CURRENT);
                if (info != null) return info.getOverlayIdentifier();
            }
        } catch (SecurityException e) {
            Slog.e(TAG, "Permission denied retrieving overlay ID: " + name, e);
        }
        return null;
    }
}
