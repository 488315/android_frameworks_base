/*
 * Copyright (C) 2023 Rising OS Android Project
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

import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Handler;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Slog;

import com.android.internal.R;
import com.android.internal.statusbar.IStatusBarService;

import java.lang.ref.WeakReference;
import java.util.List;

/**
 * Utilities for restarting system components (system server, SystemUI, Settings, etc.).
 *
 * @hide
 */
public class SystemRestartUtils {

    private static final String TAG = "SystemRestartUtils";
    private static final int RESTART_TIMEOUT = 1000;

    /**
     * Shows a confirmation dialog that reboots the system when the user accepts.
     */
    public static void showSystemRestartDialog(Context context) {
        new AlertDialog.Builder(context)
                .setTitle(R.string.system_restart_title)
                .setMessage(R.string.system_restart_message)
                .setPositiveButton(R.string.ok, (dialog, id) -> {
                    Handler handler = new Handler();
                    handler.postDelayed(() -> restartSystem(context), RESTART_TIMEOUT);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /**
     * Initiates a device shutdown via the status bar service on a background thread.
     */
    public static void powerOffSystem(Context context) {
        new Thread(new PowerOffSystemTask(context)).start();
    }

    private static class PowerOffSystemTask implements Runnable {
        private final WeakReference<Context> mContext;

        PowerOffSystemTask(Context context) {
            mContext = new WeakReference<>(context);
        }

        @Override
        public void run() {
            IStatusBarService barService = IStatusBarService.Stub.asInterface(
                    ServiceManager.getService(Context.STATUS_BAR_SERVICE));
            if (barService != null) {
                try {
                    Thread.sleep(RESTART_TIMEOUT);
                    barService.shutdown();
                } catch (RemoteException e) {
                    Slog.e(TAG, "Failed to shut down via IStatusBarService", e);
                } catch (InterruptedException e) {
                    Slog.e(TAG, "Interrupted during shutdown delay", e);
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    /**
     * Initiates a system reboot via the status bar service on a background thread.
     */
    public static void restartSystem(Context context) {
        new Thread(new RestartSystemTask(context)).start();
    }

    private static class RestartSystemTask implements Runnable {
        private final WeakReference<Context> mContext;

        RestartSystemTask(Context context) {
            mContext = new WeakReference<>(context);
        }

        @Override
        public void run() {
            IStatusBarService barService = IStatusBarService.Stub.asInterface(
                    ServiceManager.getService(Context.STATUS_BAR_SERVICE));
            if (barService != null) {
                try {
                    Thread.sleep(RESTART_TIMEOUT);
                    barService.reboot(false, null);
                } catch (RemoteException e) {
                    Slog.e(TAG, "Failed to reboot via IStatusBarService", e);
                } catch (InterruptedException e) {
                    Slog.e(TAG, "Interrupted during reboot delay", e);
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    private static void showRestartDialog(Context context, int title, int message, Runnable action) {
        new AlertDialog.Builder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(R.string.ok, (dialog, id) -> {
                    Handler handler = new Handler();
                    handler.postDelayed(action, RESTART_TIMEOUT);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /**
     * Kills the named process by scanning {@link ActivityManager#getRunningAppProcesses()}.
     */
    public static void restartProcess(Context context, String processName) {
        new Thread(new RestartTask(context, processName)).start();
    }

    private static class RestartTask implements Runnable {
        private final WeakReference<Context> mContext;
        private final String mPackageName;

        RestartTask(Context context, String packageName) {
            mContext = new WeakReference<>(context);
            mPackageName = packageName;
        }

        @Override
        public void run() {
            final Context ctx = mContext.get();
            if (ctx == null) return;
            try {
                ActivityManager am =
                        (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
                if (am != null) {
                    List<ActivityManager.RunningAppProcessInfo> runningProcesses =
                            am.getRunningAppProcesses();
                    for (ActivityManager.RunningAppProcessInfo appProcess : runningProcesses) {
                        if (appProcess.pkgList != null) {
                            for (String pkg : appProcess.pkgList) {
                                if (pkg.equals(mPackageName)) {
                                    Process.killProcess(appProcess.pid);
                                    return;
                                }
                            }
                        }
                    }
                }
            } catch (SecurityException e) {
                Slog.e(TAG, "Failed to kill process: " + mPackageName, e);
            }
        }
    }

    /** Shows a confirmation dialog that restarts the Settings app when accepted. */
    public static void showSettingsRestartDialog(Context context) {
        showRestartDialog(context, R.string.settings_restart_title,
                R.string.settings_restart_message,
                () -> restartProcess(context, "com.android.settings"));
    }

    /** Shows a confirmation dialog that restarts SystemUI when accepted. */
    public static void showSystemUIRestartDialog(Context context) {
        showRestartDialog(context, R.string.systemui_restart_title,
                R.string.systemui_restart_message,
                () -> restartProcess(context, "com.android.systemui"));
    }
}
