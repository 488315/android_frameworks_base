/*
 * Copyright (C) 2017-2024 crDroid Android Project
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
import android.content.pm.PackageInfo;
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

    private Utils() {
        // Utility class
    }

    /**
     * Kills the named application process on a background thread.
     *
     * <p>Note: this only kills the process. It does not guarantee a full relaunch unless
     * the system or app lifecycle causes it to start again.</p>
     *
     * @param appName the process name to restart, matched against
     *                {@link ActivityManager.RunningAppProcessInfo#processName}
     * @param context a {@link Context} used to obtain the {@link ActivityManager}
     */
    public static void restartApp(@NonNull String appName, @NonNull Context context) {
        new Thread(() -> {
            try {
                final ActivityManager am =
                        (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
                if (am == null) {
                    Slog.e(TAG, "ActivityManager is null, cannot restart app: " + appName);
                    return;
                }

                final List<ActivityManager.RunningAppProcessInfo> apps =
                        am.getRunningAppProcesses();
                if (apps == null) {
                    Slog.e(TAG, "Running app process list is null, cannot restart app: " + appName);
                    return;
                }

                final IActivityManager ams = ActivityManager.getService();
                for (ActivityManager.RunningAppProcessInfo app : apps) {
                    if (appName.equals(app.processName)) {
                        ams.killApplicationProcess(app.processName, app.uid);
                        return;
                    }
                }

                Slog.w(TAG, "Process not found: " + appName);
            } catch (RemoteException e) {
                Slog.e(TAG, "Failed to restart app: " + appName, e);
            } catch (Exception e) {
                Slog.e(TAG, "Unexpected error while restarting app: " + appName, e);
            }
        }, "UtilsRestartApp").start();
    }

    /**
     * Returns whether the supplied package exists.
     *
     * <p>For compatibility with existing callers, a {@code null} package name is treated
     * as installed.</p>
     *
     * @param context the context used to obtain the {@link PackageManager}
     * @param packageName the package name to check
     * @param ignoreState whether to ignore the app enabled state and only check existence
     * @return {@code true} if the package exists, or if {@code packageName} is {@code null};
     *         otherwise {@code false}
     */
    public static boolean isPackageInstalled(@NonNull Context context,
            @Nullable String packageName, boolean ignoreState) {
        if (packageName == null) {
            return true;
        }

        try {
            final PackageInfo pi = context.getPackageManager().getPackageInfo(packageName, 0);
            return ignoreState || pi.applicationInfo.enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /**
     * Returns whether the supplied package exists, ignoring its enabled state.
     *
     * @param context the context used to obtain the {@link PackageManager}
     * @param packageName the package name to check
     * @return {@code true} if the package exists, otherwise {@code false}
     */
    public static boolean isPackageInstalled(@NonNull Context context,
            @Nullable String packageName) {
        return isPackageInstalled(context, packageName, true);
    }

    /**
     * Returns whether the supplied package is enabled.
     *
     * @param context the context used to obtain the {@link PackageManager}
     * @param packageName the package name to check
     * @return {@code true} if the package exists and is enabled, otherwise {@code false}
     */
    public static boolean isPackageEnabled(@NonNull Context context,
            @Nullable String packageName) {
        if (packageName == null) {
            return false;
        }

        try {
            final PackageInfo pi = context.getPackageManager().getPackageInfo(packageName, 0);
            return pi.applicationInfo.enabled;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /**
     * Turns the screen off immediately.
     *
     * <p>Requires privileged/system context to work.</p>
     *
     * @param context the context used to obtain the {@link PowerManager}
     */
    public static void switchScreenOff(@NonNull Context context) {
        final PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        if (pm != null) {
            pm.goToSleep(SystemClock.uptimeMillis());
        } else {
            Slog.e(TAG, "PowerManager is null, cannot switch screen off");
        }
    }

    /**
     * Returns whether the device reports camera flash support.
     *
     * @param context the context used to obtain the {@link PackageManager}
     * @return {@code true} if flashlight hardware is present, otherwise {@code false}
     */
    public static boolean deviceHasFlashlight(@NonNull Context context) {
        return context.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH);
    }

    /**
     * Returns whether the navigation bar should be shown by default on this device.
     *
     * <p>This honors the resource configuration and the emulator/system property override
     * exposed through {@code qemu.hw.mainkeys}.</p>
     *
     * @param context the context used to obtain resources
     * @return {@code true} if the navigation bar should be shown by default
     */
    public static boolean hasNavbarByDefault(@NonNull Context context) {
        boolean needsNav = context.getResources().getBoolean(
                com.android.internal.R.bool.config_showNavigationBar);
        final String navBarOverride = SystemProperties.get(NAV_BAR_MODE_OVERRIDE);

        if ("1".equals(navBarOverride)) {
            needsNav = false;
        } else if ("0".equals(navBarOverride)) {
            needsNav = true;
        }

        return needsNav;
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
