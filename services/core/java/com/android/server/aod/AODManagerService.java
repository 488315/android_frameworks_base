/*
 * Copyright (C) 2024 The LineageOS Project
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

package com.android.server.aod;

import android.app.ActivityManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.PackageManagerInternal;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Bundle;
import android.os.FactoryTest;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Process;
import android.os.RemoteException;
import android.os.ResultReceiver;
import android.os.ShellCallback;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.os.UserManager;
import android.provider.Settings;
import android.util.Log;
import android.util.Slog;
import android.view.Display;

import com.android.server.FgThread;
import com.android.server.LocalServices;
import com.android.server.SystemService;
import com.samsung.android.aod.AODManager;
import com.samsung.android.aod.AODManagerInternal;
import com.samsung.android.aod.AODToast;
import com.samsung.android.aod.IAODCallback;
import com.samsung.android.aod.IAODDozeCallback;
import com.samsung.android.aod.IAODManager;
import com.samsung.android.hardware.secinputdev.SemInputDeviceManager;

import java.io.File;
import java.io.FileDescriptor;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * System service that manages Always-On Display (AOD) state, TSP touch regions,
 * doze wake-locks, and screen-turning-on coordination between the AOD service app
 * and the rest of the framework.
 *
 * <p>Registered as {@code "AODManagerService"} via {@link #publishBinderService} and
 * exposes a local interface via {@link AODManagerInternal}.
 */
public final class AODManagerService extends SystemService {

    private static final String TAG = "AODManagerService";

    /** UID of the Android system server process. */
    private static final int UID_SYSTEM = 1000;
    /** UID granted to ADB shell sessions. */
    private static final int UID_SHELL  = 2000;
    /** UID of the root user. */
    private static final int UID_ROOT   = 0;

    /** Handler message: batch of log strings from the AOD service app. */
    private static final int MSG_LOG_TEXT      = 100;
    /** Handler message: a doze wake-lock was acquired. */
    private static final int MSG_DOZE_ACQUIRED = 1;
    /** Handler message: a doze wake-lock was released. */
    private static final int MSG_DOZE_RELEASED = 2;
    /** Handler message: an AOD toast was requested. */
    private static final int MSG_AOD_TOAST     = 3;

    /** Minimum S Pen USP level to enable wacom AOD state updates. */
    private static final int GREAT_SPEN_USP_LEVEL = 30;

    /** Debug delay (ms) injected before screen-turning-on callback; 0 in production. */
    static final int DEBUG_TURNING_ON_DELAYED =
            SystemProperties.getInt("debug.aod.turningondelay", 0);

    /** AOD is supported on this device. */
    public static final boolean SUPPORT_AOD = true;

    /** AOD live clock is not supported on this device. */
    public static final boolean SUPPORT_AOD_LIVE_CLOCK = false;

    private static final Uri AOD_SETTING_CLOCK_TYPE_URI = Uri.parse(
            "content://com.samsung.android.app.aodservice.provider/settings/aod_clock_type");

    private static final String SYSTEMUI_PACKAGE = "com.android.systemui";
    private static final String AOD_SERVICE_PACKAGE = "com.samsung.android.app.aodservice";
    private static final String SPEN_AOD_ENABLE_PATH = "/sys/class/sec/sec_epen/aod_enable";

    // Settings keys
    private static final String SETTING_AOD_MODE         = "aod_mode";
    private static final String SETTING_AOD_SHOW_STATE   = "aod_show_state";
    private static final String SETTING_AOD_TAP_TO_SHOW  = "aod_tap_to_show_mode";
    private static final String SETTING_AOD_DISPLAY_AUTO = "aod_display_mode_auto";
    private static final String SETTING_AOD_FOR_NEW_NOTI = "aod_show_for_new_noti";
    private static final String SETTING_AOD_START_TIME   = "aod_mode_start_time";
    private static final String SETTING_AOD_END_TIME     = "aod_mode_end_time";
    private static final String SETTING_AOD_CHARGING     = "aod_charging_mode";
    private static final String SETTING_DOZE_ALWAYS_ON   = "doze_always_on";
    private static final String SETTING_FINGER_LOCK      = "fingerprint_screen_lock";
    private static final String SETTING_FINGER_AOD_ICON  = "fingerprint_screen_off_icon_aod";
    private static final String SETTING_EDGE_CONDITION   = "edge_lighting_show_condition";
    private static final String SETTING_LOW_POWER        = "low_power";
    private static final String SETTING_UPSM             = "ultra_powersaving_mode";

    // TSP sysfs node paths
    private static final String TSP_NODE_MAIN = "/sys/class/sec/tsp/input/enabled";
    private static final String TSP_NODE_TSP1 = "/sys/class/sec/tsp1/input/enabled";
    private static final String TSP_NODE_TSP2 = "/sys/class/sec/tsp2/input/enabled";
    private static final String TSP_NODE_SPEN = "/sys/class/sec/sec_epen/input/enabled";

    /** {@link SemInputDeviceManager} device ID for the primary touchscreen. */
    private static final int TSP_DEVID_MAIN  = 1;
    /** {@link SemInputDeviceManager} device ID for the secondary touchscreen (TSP2). */
    private static final int TSP_DEVID_TSP2  = 2;
    /** {@link SemInputDeviceManager} device ID for the S Pen digitiser. */
    private static final int TSP_DEVID_SPEN  = 11;
    /** Touch mode ID: normal multi-touch. */
    private static final int TSP_MODE_NORMAL = 21;
    /** Touch mode ID: single-touch only. */
    private static final int TSP_MODE_SINGLE = 22;

    // -------------------------------------------------------------------------
    // Fields
    // -------------------------------------------------------------------------

    private final Context mContext;
    private Context mContextForUser;
    private final UserManager mUserManager;
    private final DisplayManager mDisplayManager;
    private final AODHandler mAODHandler;
    private final AODLogHandler mAODLogHandler;
    private final AODSettingHelper mAODSettingHelper;
    private final Looper mLooper;

    private final AODLogger mAppLogger;
    private final AODLogger mLiveClockLogger;
    private final AODLogger mTspLogger;

    private final Object mLock             = new Object();
    private final Object mScreenTurningOnLock = new Object();
    private final ArrayList<AODListenerRecord> mListeners    = new ArrayList<>();
    private final ArrayList<AODDozeLock>       mAODDozeLocks = new ArrayList<>();
    private final HashMap<String, Rect>        mTspRects     = new HashMap<>();

    private AODDozeCallbackRecord mAODCallback;
    private AODManager.AODChangeListener mAODChangeListener;
    private ContentObserver mContentObserver;
    private SemInputDeviceManager mInputDeviceManager;

    private boolean mIsAODModeEnabled;
    private boolean mIsAODTapToShow;
    private boolean mIsAODAuto;
    private boolean mIsAODShowForNewNoti;
    private boolean mIsAODStartStop;
    private boolean mIsAODAnalogLiveClock;
    private boolean mIsEdgeShowWhenScreenOff;
    private boolean mIsFingerScreenLock;
    private boolean mIsFingerScreenOffIconAOD;
    private boolean mIsMPSMEnabled;
    private boolean mIsUPSMEnabled;
    private boolean mIsSingleTouchMode;
    boolean requestedReCalToTSP;

    private int mAODStartTime;
    private int mAODEndTime;
    private int mDefaultDisplayState;
    private int mSystemUiUid;
    private int mSpenUspLevel = -1;
    private int mTspX, mTspY, mTspW, mTspH;

    private final Runnable mScreenTurningOnRunnable = () -> {
        synchronized (mScreenTurningOnLock) {
            Log.d(TAG, "screenTurningOn");
            AODManager.AODChangeListener listener = mAODChangeListener;
            if (listener != null) {
                listener.readyToScreenTurningOn();
                mAODChangeListener = null;
            } else {
                Log.d(TAG, "screenTurningOn : Do nothing, There is no Listener");
            }
        }
    };

    private final DisplayManager.DisplayListener mDisplayListener =
            new DisplayManager.DisplayListener() {
        @Override
        public void onDisplayChanged(int displayId) {
            if (mDisplayManager == null || displayId != Display.DEFAULT_DISPLAY) return;
            Display display = mDisplayManager.getDisplay(displayId);
            if (display != null) updateDefaultDisplayState(display.getState());
        }

        @Override public void onDisplayAdded(int displayId) {}
        @Override public void onDisplayRemoved(int displayId) {}
    };

    // -------------------------------------------------------------------------
    // Constructor
    // -------------------------------------------------------------------------

    public AODManagerService(Context context) {
        super(context);
        mContext = context;
        mContextForUser = context;
        mUserManager = UserManager.get(context);

        mAppLogger       = new AODLogger("AODManagerService_App",      1000);
        mLiveClockLogger = new AODLogger("AODManagerService_LiveClock",  150);
        mTspLogger       = new AODLogger("AODManagerService_TSP",        150);

        mAODHandler = new AODHandler(FgThread.get().getLooper());
        mLooper = Looper.getMainLooper();

        HandlerThread logThread = new HandlerThread(
                "AODManagerService.LogThread", Process.THREAD_PRIORITY_BACKGROUND);
        logThread.start();
        mAODLogHandler = new AODLogHandler(logThread.getLooper());

        mInputDeviceManager = (SemInputDeviceManager)
                context.getSystemService("SemInputDeviceManagerService");

        // Settings helper
        ContentResolver resolver = context.getContentResolver();
        mAODSettingHelper = new AODSettingHelper(resolver);

        int currentAodMode = mAODSettingHelper.getSystemIntForUser(
                SETTING_AOD_MODE, -1, UserHandle.USER_CURRENT);
        if (!SUPPORT_AOD) {
            mAODSettingHelper.putSystemIntForUser(SETTING_AOD_MODE, 0, UserHandle.USER_CURRENT);
        } else if (currentAodMode == -1) {
            int defaultMode = (AODConfig.isFactoryBinary
                    || AODConfig.AOD_MODE_DEFAULT_VALUE.contains("OFF")) ? 0 : 1;
            mAODSettingHelper.setDefaultAodSetting(defaultMode);
            mAODSettingHelper.putSystemIntForUser(
                    SETTING_AOD_MODE, defaultMode, UserHandle.USER_CURRENT);
        }

        // Register content observers
        SettingsObserver observer = new SettingsObserver(mAODHandler);
        resolver.registerContentObserver(Settings.System.getUriFor(SETTING_AOD_MODE),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.System.getUriFor(SETTING_AOD_SHOW_STATE),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.System.getUriFor(SETTING_AOD_TAP_TO_SHOW),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.System.getUriFor(SETTING_AOD_DISPLAY_AUTO),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.System.getUriFor(SETTING_AOD_FOR_NEW_NOTI),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.System.getUriFor(SETTING_AOD_START_TIME),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.System.getUriFor(SETTING_AOD_END_TIME),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.Secure.getUriFor(SETTING_FINGER_LOCK),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.Secure.getUriFor(SETTING_FINGER_AOD_ICON),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.System.getUriFor(SETTING_EDGE_CONDITION),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.Secure.getUriFor(SETTING_DOZE_ALWAYS_ON),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.Global.getUriFor(SETTING_LOW_POWER),
                false, observer, UserHandle.USER_ALL);
        resolver.registerContentObserver(Settings.System.getUriFor(SETTING_UPSM),
                false, observer, UserHandle.USER_ALL);

        addAODTspLog("observe");
        updateSettings();

        mDisplayManager = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
        if (mDisplayManager != null) {
            mDisplayManager.registerDisplayListener(mDisplayListener, null);
            Display defaultDisplay = mDisplayManager.getDisplay(Display.DEFAULT_DISPLAY);
            if (defaultDisplay != null) {
                updateDefaultDisplayState(defaultDisplay.getState());
            }
        }

        Log.d(TAG, "AOD_SCREEN_TURNING_ON_TIMEOUT : 0");
    }

    // -------------------------------------------------------------------------
    // SystemService lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void onStart() {
        int sysUiUid = ((PackageManagerInternal) LocalServices.getService(
                PackageManagerInternal.class))
                .getPackageUid(SYSTEMUI_PACKAGE, PackageManager.MATCH_UNINSTALLED_PACKAGES, 0);
        mSystemUiUid = sysUiUid;
        if (sysUiUid <= 0) {
            Slog.wtf(TAG, "SysUI package not found!");
        }
        publishBinderService("AODManagerService", new BinderService());
        publishLocalService(AODManagerInternal.class, new LocalService());
    }

    @Override
    public void onBootPhase(int phase) {
        super.onBootPhase(phase);
        if (phase == PHASE_SYSTEM_SERVICES_READY && mInputDeviceManager == null) {
            mInputDeviceManager = (SemInputDeviceManager)
                    mContext.getSystemService("SemInputDeviceManagerService");
            if (mInputDeviceManager == null) {
                Slog.e(TAG, "onBootPhase() mInputDeviceManager is null");
            }
        }
    }

    @Override
    public void onUserSwitching(TargetUser from, TargetUser to) {
        addAODTspLog("onUserSwitching from=" + from + " to=" + to);
        mContextForUser = mContext.createContextAsUser(to.getUserHandle(), 0);
        if (SUPPORT_AOD_LIVE_CLOCK) {
            mIsAODAnalogLiveClock = false;
            if (mUserManager.isUserUnlocked(to.getUserIdentifier())) {
                registerAODClockContentObserver();
            }
        }
        updateSettings();
    }

    @Override
    public void onUserUnlocked(TargetUser user) {
        Log.i(TAG, "onUserUnlocked: user=" + user);
        if (SUPPORT_AOD_LIVE_CLOCK) {
            registerAODClockContentObserver();
        }
    }

    // -------------------------------------------------------------------------
    // Security helpers
    // -------------------------------------------------------------------------

    /**
     * Throws {@link SecurityException} unless the caller is the system server (UID 1000).
     */
    private static void checkSystemUid() {
        if (Binder.getCallingUid() == UID_SYSTEM) return;
        throw new SecurityException("Disallowed call for uid " + Binder.getCallingUid());
    }

    /**
     * Throws {@link SecurityException} unless the caller is the system server or SystemUI.
     */
    private void checkSystemUidOrSystemUiUid() {
        int callingUid = Binder.getCallingUid();
        if (callingUid == UID_SYSTEM || UserHandle.isSameApp(callingUid, mSystemUiUid)) return;
        throw new SecurityException("Disallowed call for uid " + callingUid);
    }

    /**
     * Throws {@link SecurityException} unless the caller is the system server, SystemUI,
     * or any package with the {@link ApplicationInfo#FLAG_SYSTEM} or
     * {@link ApplicationInfo#FLAG_UPDATED_SYSTEM_APP} flag.
     */
    private void checkSystemUidOrSystemUiUidOrSystemApp() {
        int callingUid = Binder.getCallingUid();
        if (callingUid == UID_SYSTEM || UserHandle.isSameApp(callingUid, mSystemUiUid)) return;
        PackageManager pm = mContext.getPackageManager();
        long identity = Binder.clearCallingIdentity();
        try {
            String[] packages = pm.getPackagesForUid(callingUid);
            if (packages == null) {
                Slog.w(TAG, "No known packages with uid " + callingUid);
                throw new SecurityException("Disallowed call for uid " + callingUid);
            }
            for (String pkg : packages) {
                try {
                    PackageInfo info = pm.getPackageInfo(pkg, 0);
                    if (info != null && (info.applicationInfo.flags
                            & (ApplicationInfo.FLAG_SYSTEM
                               | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0) {
                        return;
                    }
                } catch (PackageManager.NameNotFoundException e) {
                    Log.w(TAG, "Could not find package [" + pkg + "]", e);
                }
            }
            throw new SecurityException("Disallowed call for uid " + callingUid);
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    // -------------------------------------------------------------------------
    // Internal implementations
    // -------------------------------------------------------------------------

    /**
     * Acquires a doze wake-lock on behalf of the caller. If this is the first lock,
     * the registered doze callback receives {@link IAODDozeCallback#onDozeAcquired()}.
     *
     * @param token       client-supplied binder token uniquely identifying this lock
     * @param tag         human-readable label for debugging
     * @param packageName package that owns the lock
     * @param callerUid   UID of the calling process
     * @param callerPid   PID of the calling process
     */
    private void acquireDozeInternal(IBinder token, String tag, String packageName,
            int callerUid, int callerPid) {
        synchronized (mAODDozeLocks) {
            Log.d(TAG, "acquireDozeInternal: mAODCallback "
                    + (mAODCallback != null ? "existed" : "null")
                    + ", display = " + mDefaultDisplayState);
            if (mDefaultDisplayState == Display.STATE_ON) return;

            for (AODDozeLock existing : mAODDozeLocks) {
                if (existing.mLock == token) {
                    Log.d(TAG, "acquireDozeInternal: already acquired");
                    return;
                }
            }
            AODDozeLock dozeLock = new AODDozeLock(token, tag, packageName, callerUid, callerPid);
            try {
                token.linkToDeath(dozeLock, 0);
            } catch (RemoteException e) {
                throw new IllegalArgumentException("AOD doze lock is already dead.");
            }
            boolean wasEmpty = mAODDozeLocks.isEmpty();
            mAODDozeLocks.add(dozeLock);
            if (wasEmpty) {
                int state = mDefaultDisplayState;
                if ((state == Display.STATE_OFF
                        || state == Display.STATE_DOZE
                        || state == Display.STATE_DOZE_SUSPEND)
                        && mAODCallback != null) {
                    if (mAODCallback.token == null) {
                        Slog.w(TAG, "onAODDozeAcquired : token is null");
                    } else {
                        mAODCallback.mHandler.sendMessage(
                                mAODCallback.mHandler.obtainMessage(MSG_DOZE_ACQUIRED));
                    }
                }
            }
        }
    }

    /**
     * Releases a previously acquired doze wake-lock. If the lock list becomes empty,
     * the registered doze callback receives {@link IAODDozeCallback#onDozeReleased()}.
     *
     * @param token the same binder token passed to {@link #acquireDozeInternal}
     */
    private void releaseDozeInternal(IBinder token) {
        synchronized (mAODDozeLocks) {
            Log.d(TAG, "releaseDozeInternal: mAODCallback "
                    + (mAODCallback != null ? "existed" : "null")
                    + ", display = " + mDefaultDisplayState);
            int state = mDefaultDisplayState;
            if (state == Display.STATE_ON || state == Display.STATE_OFF) return;

            int index = -1;
            for (int i = 0; i < mAODDozeLocks.size(); i++) {
                if (mAODDozeLocks.get(i).mLock == token) {
                    index = i;
                    break;
                }
            }
            if (index < 0) {
                Log.d(TAG, "releaseDozeInternal: cannot find");
                return;
            }
            AODDozeLock dozeLock = mAODDozeLocks.get(index);
            dozeLock.mLock.unlinkToDeath(dozeLock, 0);
            mAODDozeLocks.remove(index);
            if (mAODDozeLocks.isEmpty() && mAODCallback != null) {
                if (mAODCallback.token == null) {
                    Slog.w(TAG, "onAODDozeReleased : token is null");
                } else {
                    mAODCallback.mHandler.sendMessage(
                            mAODCallback.mHandler.obtainMessage(MSG_DOZE_RELEASED));
                }
            }
        }
    }

    /**
     * Registers a single doze-event callback. Only one callback may be active at a time.
     *
     * @param binder binder for the {@link IAODDozeCallback} implementation
     */
    private void registerAODDozeCallbackInternal(IBinder binder) {
        synchronized (mAODDozeLocks) {
            if (mAODCallback == null) {
                Log.d(TAG, "registerAODDozeCallbackInternal");
                mAODCallback = new AODDozeCallbackRecord(binder,
                        Binder.getCallingPid(), Binder.getCallingUid());
            } else {
                Log.w(TAG, "registerAODDozeCallbackInternal : already registered");
            }
        }
    }

    /**
     * Unregisters the previously registered doze-event callback.
     *
     * @param binder binder previously passed to {@link #registerAODDozeCallbackInternal}
     */
    private void unregisterAODDozeCallbackInternal(IBinder binder) {
        synchronized (mAODDozeLocks) {
            if (mAODCallback == null || !binder.equals(mAODCallback.token)) {
                Log.w(TAG, "unregisterAODDozeCallbackInternal : cannot find matched callback");
                return;
            }
            Log.d(TAG, "unregisterAODDozeCallbackInternal");
            binder.unlinkToDeath(mAODCallback, 0);
            mAODCallback = null;
        }
    }

    /**
     * Registers an {@link IAODCallback} listener. The listener receives
     * {@link IAODCallback#onScreenTurningOn()} events while the display transitions out of doze.
     *
     * @param binder binder for the {@link IAODCallback} implementation
     */
    private void registerAODListenerInternal(IBinder binder) {
        synchronized (mListeners) {
            for (AODListenerRecord record : mListeners) {
                if (record != null && binder.equals(record.token)) {
                    Log.w(TAG, "registerAODListenerInternal : already registered");
                    return;
                }
            }
            mListeners.add(new AODListenerRecord(binder,
                    Binder.getCallingPid(), Binder.getCallingUid()));
        }
    }

    /**
     * Unregisters a previously registered {@link IAODCallback} listener.
     *
     * @param binder binder previously passed to {@link #registerAODListenerInternal}
     */
    private void unregisterAODListenerInternal(IBinder binder) {
        synchronized (mListeners) {
            AODListenerRecord found = null;
            for (AODListenerRecord record : mListeners) {
                if (record != null && binder.equals(record.token)) {
                    found = record;
                    break;
                }
            }
            if (found == null) {
                Log.e(TAG, "unregisterAODListenerInternal : cannot find the matched host");
                return;
            }
            mListeners.remove(found);
            binder.unlinkToDeath(found, 0);
        }
    }

    /**
     * Forwards an {@link AODToast} to the registered doze callback.
     *
     * @param toast the toast descriptor to deliver
     */
    private void requestAODToastInternal(AODToast toast) {
        synchronized (mAODDozeLocks) {
            Log.d(TAG, "requestAODToastInternal: mAODCallback "
                    + (mAODCallback != null ? "existed" : "null")
                    + ", toast: " + toast);
            if (mAODCallback == null) return;
            if (mAODCallback.token == null) {
                Slog.w(TAG, "requestAODToastInternal : token is null");
                return;
            }
            Message msg = mAODCallback.mHandler.obtainMessage(MSG_AOD_TOAST);
            msg.obj = toast;
            mAODCallback.mHandler.sendMessage(msg);
        }
    }

    /**
     * Called by the AOD service app to signal it is ready for the screen to finish turning on.
     * Invokes the pending {@link AODManager.AODChangeListener#readyToScreenTurningOn()} callback
     * and cancels the timeout runnable.
     */
    private void readyToScreenTurningOnInternal() {
        checkSystemUid();
        if (!AODConfig.SEC_FLOATING_FEATURE_FRAMEWORK_SUPPORT_AOD_DOZE_SERVICE) {
            Log.w(TAG, "readyToScreenTurningOn : Not allowed");
            return;
        }
        synchronized (mScreenTurningOnLock) {
            Log.d(TAG, "readyToScreenTurningOn");
            if (mAODChangeListener != null) {
                mAODChangeListener.readyToScreenTurningOn();
                mAODChangeListener = null;
                mAODHandler.removeCallbacks(mScreenTurningOnRunnable);
            } else {
                Log.e(TAG, "readyToScreenTurningOn : Do nothing, There is no Listener");
            }
        }
    }

    /**
     * Writes AOD service state to {@code pw} for {@code dumpsys AODManagerService}.
     *
     * @param pw destination writer
     */
    private void dumpInternal(PrintWriter pw) {
        pw.println("AODMANAGER (dumpsys AODManagerService)");
        pw.println();
        pw.println(" AOD Config");
        pw.println("  - isAODTouchDisabled=" + AODConfig.isAODTouchDisabled);
        pw.println("  - isAODDefaultOn="
                + (!AODConfig.isFactoryBinary
                   && !AODConfig.AOD_MODE_DEFAULT_VALUE.contains("OFF")));
        pw.println("ActivityManager.getCurrentUser()=" + ActivityManager.getCurrentUser());
        pw.println();

        synchronized (mAODDozeLocks) {
            pw.println("mAODCallback= " + mAODCallback);
            for (AODDozeLock lock : mAODDozeLocks) {
                pw.println("AODDozeLock= " + lock);
            }
        }

        pw.println();
        pw.println("----- Regarding AOD TSP -----");
        pw.println("mIsAODModeEnabled(tsp.cmd aod_enable)=" + mIsAODModeEnabled);
        pw.println("mIsSingleTouchMode(tsp.input.enabled)=" + mIsSingleTouchMode);

        synchronized (mTspRects) {
            for (Map.Entry<String, Rect> entry : mTspRects.entrySet()) {
                pw.println("tsp touch rect(uid :" + entry.getKey() + "), " + entry.getValue());
            }
        }
        pw.println("tsp touch : x=" + mTspX + ", y=" + mTspY
                + ", w=" + mTspW + ", h=" + mTspH);
        pw.println("live clock image info : null");
        pw.println("Self Icon image info : null");
        mAppLogger.dump(pw);
        mLiveClockLogger.dump(pw);
        mTspLogger.dump(pw);
    }

    /**
     * Writes {@code value} to the sysfs node at {@code path} using UTF-8 encoding.
     * Silently no-ops if the file does not exist or is not writable.
     *
     * @param path  absolute path to the sysfs node
     * @param value string to write
     */
    private static void writeAODCommandInternal(String path, String value) {
        checkSystemUid();
        File file = new File(path);
        if (!file.exists() || !file.canWrite()) {
            Log.d(TAG, "writeAODCommandInternal file.exists()=" + file.exists()
                    + " , file.canWrite()=" + file.canWrite());
            return;
        }
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(file);
            fos.write(value.getBytes("UTF-8"));
            fos.flush();
        } catch (FileNotFoundException e) {
            Log.d(TAG, "writeAODCommandInternal FileNotFoundException : " + e);
            e.printStackTrace();
        } catch (IOException e) {
            Log.d(TAG, "writeAODCommandInternal IOException : " + e);
            e.printStackTrace();
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e) {
                    Log.d(TAG, "writeAODCommandInternal finally Exception : " + e);
                }
            }
        }
    }

    /**
     * Updates the TSP touch region registered by {@code packageName} for the main AOD surface
     * and recalculates the union rect pushed to {@link SemInputDeviceManager#setAodRect}.
     * Pass all-negative values to remove the registration for {@code packageName}.
     *
     * @param width       width of the rect (pixels)
     * @param height      height of the rect (pixels)
     * @param x           left edge of the rect (pixels)
     * @param y           top edge of the rect (pixels)
     * @param packageName owning package identifier used as the map key
     */
    private void updateAODTspRectInternal(int width, int height, int x, int y,
            String packageName) {
        checkSystemUid();
        synchronized (mTspRects) {
            if (x >= 0 || y >= 0 || width >= 0 || height >= 0) {
                Rect rect = mTspRects.get(packageName);
                if (rect == null) {
                    mTspRects.put(packageName, new Rect(x, y, x + width, y + height));
                } else {
                    rect.left   = x;
                    rect.top    = y;
                    rect.right  = x + width;
                    rect.bottom = y + height;
                }
            } else {
                mTspRects.remove(packageName);
            }
            recalculateTspUnion(false /* isNoti */);
        }
    }

    /**
     * Updates the TSP touch region registered by {@code packageName} for the AOD notification
     * overlay and recalculates the union rect pushed to
     * {@link SemInputDeviceManager#setAodNotiRect}.
     * Pass all-negative values to remove the registration for {@code packageName}.
     *
     * @param width       width of the rect (pixels)
     * @param height      height of the rect (pixels)
     * @param x           left edge of the rect (pixels)
     * @param y           top edge of the rect (pixels)
     * @param packageName owning package identifier used as the map key
     */
    private void updateAODNotiTspRectInternal(int width, int height, int x, int y,
            String packageName) {
        checkSystemUid();
        synchronized (mTspRects) {
            if (x >= 0 || y >= 0 || width >= 0 || height >= 0) {
                Rect rect = mTspRects.get(packageName);
                if (rect == null) {
                    mTspRects.put(packageName, new Rect(x, y, x + width, y + height));
                } else {
                    rect.left   = x;
                    rect.top    = y;
                    rect.right  = x + width;
                    rect.bottom = y + height;
                }
            } else {
                mTspRects.remove(packageName);
            }
            recalculateTspUnion(true /* isNoti */);
        }
    }

    /**
     * Recalculates the union of all registered TSP rects and pushes it to the input device.
     * Must be called with {@link #mTspRects} held.
     */
    private void recalculateTspUnion(boolean isNoti) {
        if (mTspRects.isEmpty()) return;
        Rect union = new Rect();
        for (Map.Entry<String, Rect> entry : mTspRects.entrySet()) {
            union.union(entry.getValue());
            Slog.i(TAG, "recalculateTspUnion: key=" + entry.getKey() + " union=" + union);
        }
        mTspX = union.left;
        mTspY = union.top;
        mTspW = union.right  - union.left;
        mTspH = union.bottom - union.top;
        if (mInputDeviceManager != null) {
            if (isNoti) {
                mInputDeviceManager.setAodNotiRect(mTspW, mTspH, mTspX, mTspY);
            } else {
                mInputDeviceManager.setAodRect(mTspW, mTspH, mTspX, mTspY);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Public / package helpers
    // -------------------------------------------------------------------------

    /**
     * Appends a timestamped entry to the TSP log buffer and also emits it via {@link Log#d}.
     *
     * @param msg the log message
     */
    public void addAODTspLog(String msg) {
        Log.d(TAG, msg);
        mTspLogger.add(msg, true);
    }

    /**
     * Queries the AOD service content provider for the current clock type code.
     *
     * @return the clock type integer, or {@code -1} if unavailable
     */
    private int getAODClockType() {
        try (Cursor cursor = mContextForUser.getContentResolver()
                .query(AOD_SETTING_CLOCK_TYPE_URI, null, null, null, null)) {
            if (cursor != null && cursor.getCount() > 0) {
                cursor.moveToFirst();
                return cursor.getInt(0);
            }
            return -1;
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }

    /**
     * Registers a {@link ContentObserver} for the AOD clock-type URI and initialises
     * {@link #mIsAODAnalogLiveClock} from the current value. Any previously registered
     * observer is unregistered first.
     */
    public void registerAODClockContentObserver() {
        ContentResolver resolver = mContext.getContentResolver();
        if (mContentObserver != null) {
            Log.i(TAG, "registerAODClockContentObserver unregister before ContentObserver");
            resolver.unregisterContentObserver(mContentObserver);
            mContentObserver = null;
        }
        mIsAODAnalogLiveClock = getAODClockType() / 10000 == 1;
        Log.i(TAG, "registerAODClockContentObserver: mIsAODAnalogLiveClock : "
                + mIsAODAnalogLiveClock);
        mContentObserver = new ContentObserver(mAODHandler) {
            @Override
            public void onChange(boolean selfChange, Uri uri) {
                if (uri != null && AOD_SETTING_CLOCK_TYPE_URI.equals(uri)) {
                    mIsAODAnalogLiveClock = getAODClockType() / 10000 == 1;
                    Log.d(TAG, "onChange: mIsAODAnalogLiveClock : " + mIsAODAnalogLiveClock);
                }
            }
        };
        resolver.registerContentObserver(AOD_SETTING_CLOCK_TYPE_URI, false,
                mContentObserver, UserHandle.USER_CURRENT);
    }

    /**
     * Called when the default display changes state. Clears stale doze locks on
     * display-on transitions and resets the AOD show state when the screen fully turns on.
     *
     * @param newState one of the {@link Display#STATE_*} constants
     */
    public void updateDefaultDisplayState(int newState) {
        int previousState = mDefaultDisplayState;
        mDefaultDisplayState = newState;
        synchronized (mAODDozeLocks) {
            if (newState == Display.STATE_OFF) {
                mAODDozeLocks.clear();
            } else if (newState == Display.STATE_ON && previousState != newState) {
                Log.d(TAG, "requestReCalToTSP IsSingleTouchMode=" + mIsSingleTouchMode
                        + " requestedReCalToTSP=" + requestedReCalToTSP
                        + " / previousDisplayState=" + displayStateToString(previousState));
                if (requestedReCalToTSP
                        && (previousState == Display.STATE_DOZE
                            || previousState == Display.STATE_DOZE_SUSPEND)) {
                    if (mInputDeviceManager != null) {
                        mInputDeviceManager.setSyncChanged(1);
                    }
                    requestedReCalToTSP = false;
                }
                boolean isAodActive = mAODSettingHelper.isSystemEnabledForUser(
                        SETTING_AOD_SHOW_STATE, 0, UserHandle.USER_CURRENT);
                if (isAodActive) {
                    mAODSettingHelper.putSystemIntForUser(
                            SETTING_AOD_SHOW_STATE, 0, UserHandle.USER_CURRENT);
                    Log.d(TAG, "updateDefaultDisplayState clear aod_show_state, "
                            + "previousDisplayState=" + displayStateToString(previousState));
                }
            }
        }
    }

    /**
     * Re-reads all AOD-related settings and pushes updated state to the input device manager.
     * Compares each value against the cached state and only reacts to actual changes,
     * distinguishing between display/tap changes and power-saving/timing-only changes.
     */
    public void updateSettings() {
        synchronized (mLock) {
            AODSettingHelper helper = mAODSettingHelper;
            boolean aodMode = helper.isSystemEnabledForUser(
                    SETTING_AOD_MODE, helper.getDefaultAodSetting(), UserHandle.USER_CURRENT);
            boolean tapToShow = !AODConfig.isTapToShowDisabled
                    && helper.isSystemEnabledForUser(
                    SETTING_AOD_TAP_TO_SHOW, 1, UserHandle.USER_CURRENT);
            boolean fingerLock = helper.isSecureEnabledForUser(
                    SETTING_FINGER_LOCK, 0, UserHandle.USER_CURRENT);
            boolean fingerAodIcon = helper.isSecureEnabledForUser(
                    SETTING_FINGER_AOD_ICON, -1, UserHandle.USER_CURRENT);
            boolean edgeShow = helper.getSystemIntForUser(
                    SETTING_EDGE_CONDITION, 0, UserHandle.USER_CURRENT) != 1;
            boolean mpsm = helper.getGlobalInt(SETTING_LOW_POWER, 0) == 1;
            boolean upsm = helper.isSystemEnabledForUser(
                    SETTING_UPSM, 0, UserHandle.USER_CURRENT);
            boolean aodAuto = helper.isSystemEnabledForUser(
                    SETTING_AOD_DISPLAY_AUTO, 0, UserHandle.USER_CURRENT);
            boolean forNewNoti = helper.isSystemEnabledForUser(
                    SETTING_AOD_FOR_NEW_NOTI, 0, UserHandle.USER_CURRENT);
            int startTime = helper.getSystemIntForUser(
                    SETTING_AOD_START_TIME, 0, UserHandle.USER_CURRENT);
            int endTime = helper.getSystemIntForUser(
                    SETTING_AOD_END_TIME, 0, UserHandle.USER_CURRENT);

            boolean displayTapChanged = mIsAODModeEnabled != aodMode
                    || mIsAODTapToShow != tapToShow
                    || mIsFingerScreenLock != fingerLock
                    || mIsFingerScreenOffIconAOD != fingerAodIcon
                    || mIsEdgeShowWhenScreenOff != edgeShow;

            boolean powerTimingOnlyChanged = !displayTapChanged
                    && (mIsMPSMEnabled != mpsm || mIsUPSMEnabled != upsm
                        || mIsAODAuto != aodAuto || mIsAODShowForNewNoti != forNewNoti
                        || mAODStartTime != startTime || mAODEndTime != endTime);

            if (displayTapChanged) {
                if (mIsAODModeEnabled != aodMode || mIsEdgeShowWhenScreenOff != edgeShow) {
                    mIsAODModeEnabled       = aodMode;
                    mIsEdgeShowWhenScreenOff = edgeShow;
                    updateAODTspState();
                    // Sync aod_charging_mode if doze_always_on diverges from aod_mode
                    try {
                        boolean dozeAlwaysOn = helper.isSecureEnabledForUser(
                                SETTING_DOZE_ALWAYS_ON, UserHandle.USER_CURRENT);
                        if (dozeAlwaysOn != aodMode) {
                            boolean chargingMode = helper.isSystemEnabledForUser(
                                    SETTING_AOD_CHARGING, 1, UserHandle.USER_CURRENT);
                            if (!chargingMode) {
                                helper.putSystemIntForUser(
                                        SETTING_AOD_CHARGING, 1, UserHandle.USER_CURRENT);
                                addAODTspLog("updateAODChargingMode: aodChargingMode = true");
                            }
                        }
                    } catch (Settings.SettingNotFoundException e) {
                        Log.d(TAG, "updateAODChargingMode : doze_always_on doesn't exist. " + e);
                    }
                }
                mIsAODTapToShow       = tapToShow;
                mIsFingerScreenLock   = fingerLock;
                mIsFingerScreenOffIconAOD = fingerAodIcon;
                mIsMPSMEnabled        = mpsm;
                mIsUPSMEnabled        = upsm;
                mIsAODAuto            = aodAuto;
                mIsAODShowForNewNoti  = forNewNoti;
                mAODStartTime         = startTime;
                mAODEndTime           = endTime;

                boolean singletapEnable = (mIsAODModeEnabled && tapToShow)
                        || (fingerLock && fingerAodIcon);
                String logMsg = "updateSettings: singletap_enable[" + (singletapEnable ? 1 : 0)
                        + "] AODMode[" + mIsAODModeEnabled + "] TapToShow[" + mIsAODTapToShow
                        + "] FingerScreenLock[" + mIsFingerScreenLock
                        + "] FingerScreenOffIconAOD[" + mIsFingerScreenOffIconAOD
                        + "] MPSMEnabled[" + mIsMPSMEnabled + "] UPSMEnabled[" + mIsUPSMEnabled
                        + "] Auto[" + mIsAODAuto + "] ForNewNoti[" + mIsAODShowForNewNoti
                        + "] StartTime[" + mAODStartTime + "] EndTime[" + mAODEndTime + "]";
                addAODTspLog(logMsg);
                if (mInputDeviceManager != null) {
                    mInputDeviceManager.setSingletapEnable(singletapEnable ? 1 : 0);
                }
            }

            if (powerTimingOnlyChanged) {
                mIsMPSMEnabled       = mpsm;
                mIsUPSMEnabled       = upsm;
                mIsAODAuto           = aodAuto;
                mIsAODShowForNewNoti = forNewNoti;
                mAODStartTime        = startTime;
                mAODEndTime          = endTime;
                addAODTspLog("updateSettings: changePowerSavingModeAndOthers"
                        + " AODMode[" + mIsAODModeEnabled + "] TapToShow[" + mIsAODTapToShow
                        + "] FingerScreenLock[" + mIsFingerScreenLock
                        + "] FingerScreenOffIconAOD[" + mIsFingerScreenOffIconAOD
                        + "] MPSMEnabled[" + mIsMPSMEnabled + "] UPSMEnabled[" + mIsUPSMEnabled
                        + "] Auto[" + mIsAODAuto + "] ForNewNoti[" + mIsAODShowForNewNoti
                        + "] StartTime[" + mAODStartTime + "] EndTime[" + mAODEndTime + "]");
            }
        }
    }

    /**
     * Pushes the current AOD enable state to the touchscreen and, when the device has a
     * high-USP S Pen, to the wacom digitiser as well. No-ops in factory binary mode or on
     * devices that do not support AOD.
     */
    public void updateAODTspState() {
        if (FactoryTest.isFactoryBinary()) {
            addAODTspLog("updateAODTspState: [Factory Binary Mode] NOT update TSP state");
            return;
        }
        if (!SUPPORT_AOD) {
            addAODTspLog("updateAODTspState: [Not support AOD model] NOT update TSP state");
            return;
        }
        addAODTspLog("updateAODTspState: mIsAODModeEnabled=" + mIsAODModeEnabled
                + ", mIsEdgeShowEnabled=" + mIsEdgeShowWhenScreenOff);

        int aodEnable = (mIsAODModeEnabled || mIsEdgeShowWhenScreenOff) ? 1 : 0;
        checkSystemUid();

        if (AODConfig.isAODTouchDisabled) {
            addAODTspLog("updateAODTspState skip -- AOD TSP");
        } else {
            if (aodEnable == 0) {
                synchronized (mTspRects) {
                    Rect existing = mTspRects.get(AOD_SERVICE_PACKAGE);
                    if (existing != null && !existing.isEmpty()) {
                        updateAODTspRectInternal(0, 0, 0, 0, AOD_SERVICE_PACKAGE);
                    }
                }
            }
            if (mInputDeviceManager != null) {
                mInputDeviceManager.setAodEnable(aodEnable);
            }
        }

        // Lazy-init S Pen USP level
        if (mSpenUspLevel == -1) {
            // No SemFloatingFeature available; treat as no high-level S Pen USP.
            mSpenUspLevel = 0;
            Log.d(TAG, "updateAODTspState: mSpenUspLevel = " + mSpenUspLevel);
        }
        if (mSpenUspLevel < GREAT_SPEN_USP_LEVEL) return;

        // Update wacom AOD enable state for high-USP S Pen devices
        addAODTspLog("updateAODWacomState");
        boolean wacomEnable = mIsAODModeEnabled || mIsEdgeShowWhenScreenOff;
        checkSystemUid();
        if (AODConfig.isAODTouchDisabled) {
            addAODTspLog("updateAODWacomState skip -- AOD Wacom");
            return;
        }
        FileOutputStream fos = null;
        try {
            File file = new File(SPEN_AOD_ENABLE_PATH);
            if (!file.exists() || !file.canWrite()) return;
            fos = new FileOutputStream(file);
            fos.write((wacomEnable ? "1" : "0").getBytes("UTF-8"));
            fos.flush();
        } catch (FileNotFoundException e) {
            e.printStackTrace();
            addAODTspLog("updateAODWacomState -- FileNotFoundException");
        } catch (IOException e) {
            e.printStackTrace();
            addAODTspLog("updateAODWacomState -- IOException");
        } finally {
            if (fos != null) {
                try {
                    fos.close();
                } catch (IOException e) {
                    addAODTspLog("updateAODWacomState -- " + e);
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Static utilities
    // -------------------------------------------------------------------------

    /**
     * Returns a human-readable name for a {@link Display} state constant.
     *
     * @param state one of the {@link Display#STATE_*} constants
     * @return display state name, or the raw integer as a string if unknown
     */
    public static String displayStateToString(int state) {
        switch (state) {
            case Display.STATE_OFF:          return "OFF";
            case Display.STATE_ON:           return "ON";
            case Display.STATE_DOZE:         return "DOZE";
            case Display.STATE_DOZE_SUSPEND: return "DOZE_SUSPEND";
            case Display.STATE_ON_SUSPEND:   return "ON_SUSPEND";
            default:                         return String.valueOf(state);
        }
    }

    // -------------------------------------------------------------------------
    // Native methods (live clock / self-move display driver interface)
    // -------------------------------------------------------------------------

    public static native int setActiveImage(int type, byte[] data);
    public static native int setAnalogClockInfo(int a, int b, int c, int d);
    public static native int setAnalogClockInfoV4(int a, int b, int c, int d, int e, int f);
    public static native int setCurrentTime(int a, int b, int c, int d, int e, int f);
    public static native int setDigitalClockInfo(int a, int b, int c, int d, int e, int f,
            int g, int h, int i, int j, int k, int l, int m, int n, int o, int p, int q,
            int r, int s, int t);
    public static native int setDigitalClockInfoV4(int a, int b, int c, int d, int e, int f,
            int g, int h, int i, int j, int k, int l, int m, int n, int o, int p);
    public static native int setLiveClockCommand(int a, int b, int c, int[] args);
    public static native int setLiveClockImage(int type, int size, byte[] data);
    public static native int setLiveClockInfo(long a, long b, long c, long d,
            long e, long f, long g, long h, long i);
    public static native void setLiveClockNeedle(byte[] data);
    public static native int setSelfGridInfo(int a, int b, int c, int d, int e);
    public static native int setSelfIconInfo(int a, int b, int c, int d, int e, int f);
    public static native int setSelfPartialHLPMScan(int a, int b, int c, int d, int e,
            int f, int g, int h, int i);
    public static native int turnOnSelfMove();
    public static native int turnOffSelfMove();

    // =========================================================================
    // Inner classes
    // =========================================================================

    /** Handler running on the foreground thread ({@link FgThread}) for AOD events. */
    private final class AODHandler extends Handler {
        AODHandler(Looper looper) {
            super(looper);
        }
    }

    /**
     * Handler running on a dedicated background thread that serialises log entries
     * received from the AOD service app into {@link #mAppLogger}.
     */
    private final class AODLogHandler extends Handler {
        AODLogHandler(Looper looper) {
            super(looper);
        }

        @Override
        public void handleMessage(Message msg) {
            if (msg.what == MSG_LOG_TEXT) {
                ArrayList<String> lines = msg.getData().getStringArrayList("logs");
                if (lines != null) {
                    for (String line : lines) {
                        mAppLogger.add(line, false);
                    }
                }
            } else {
                super.handleMessage(msg);
            }
        }
    }

    // -------------------------------------------------------------------------

    /**
     * Tracks a registered doze-event callback and its associated handler.
     * Automatically cleans up when the remote process dies.
     */
    final class AODDozeCallbackRecord implements IBinder.DeathRecipient {
        final IBinder token;
        final int pid;
        final int uid;
        final DozeCallbackHandler mHandler;

        AODDozeCallbackRecord(IBinder binder, int callerPid, int callerUid) {
            token = binder;
            pid   = callerPid;
            uid   = callerUid;
            mHandler = new DozeCallbackHandler(mLooper);
            if (binder != null) {
                try {
                    binder.linkToDeath(this, 0);
                } catch (RemoteException e) {
                    Slog.e(TAG, "AODDozeCallbackRecord : linkToDeath error");
                }
            }
        }

        @Override
        public void binderDied() {
            Slog.v(TAG, "AODDozeCallbackRecord binderDied");
            mHandler.removeCallbacksAndMessages(null);
            synchronized (mAODDozeLocks) {
                mAODCallback = null;
            }
            token.unlinkToDeath(this, 0);
        }

        @Override
        public String toString() {
            return "[callback: pid:(" + pid + ") uid:(" + uid + ")]";
        }

        /**
         * Dispatches doze-event messages to the registered {@link IAODDozeCallback} on the
         * main looper so callers always receive callbacks on the main thread.
         */
        private final class DozeCallbackHandler extends Handler {
            DozeCallbackHandler(Looper looper) {
                super(looper);
            }

            @Override
            public void handleMessage(Message msg) {
                IAODDozeCallback callback =
                        IAODDozeCallback.Stub.asInterface(AODDozeCallbackRecord.this.token);
                try {
                    switch (msg.what) {
                        case MSG_DOZE_ACQUIRED:
                            if (callback != null) callback.onDozeAcquired();
                            break;
                        case MSG_DOZE_RELEASED:
                            if (callback != null) callback.onDozeReleased();
                            break;
                        case MSG_AOD_TOAST:
                            if (callback != null) callback.onAODToastRequested((AODToast) msg.obj);
                            break;
                        default:
                            super.handleMessage(msg);
                    }
                } catch (RemoteException e) {
                    Slog.e(TAG, "DozeCallbackHandler : RemoteException : ", e);
                }
            }
        }
    }

    // -------------------------------------------------------------------------

    /**
     * Represents one active doze wake-lock held by a client process.
     * Automatically released via {@link IBinder.DeathRecipient} if the client dies.
     */
    final class AODDozeLock implements IBinder.DeathRecipient {
        final IBinder mLock;
        final String mTag;
        final String mPackageName;
        final int mOwnerUid;
        final int mOwnerPid;

        AODDozeLock(IBinder binder, String tag, String packageName, int ownerUid, int ownerPid) {
            mLock        = binder;
            mTag         = tag;
            mPackageName = packageName;
            mOwnerUid    = ownerUid;
            mOwnerPid    = ownerPid;
        }

        @Override
        public void binderDied() {
            Slog.v(TAG, "AODDozeLock : binderDied");
            synchronized (mAODDozeLocks) {
                mAODDozeLocks.remove(this);
            }
            mLock.unlinkToDeath(this, 0);
        }

        @Override
        public String toString() {
            return "[AODDozeLock: tag:(" + mTag + ") packageName:(" + mPackageName
                    + ") uid:(" + mOwnerUid + ") pid:(" + mOwnerPid + ")]";
        }
    }

    // -------------------------------------------------------------------------

    /**
     * Tracks a registered {@link IAODCallback} listener.
     * Automatically removed when the client process dies.
     */
    final class AODListenerRecord implements IBinder.DeathRecipient {
        final IBinder token;
        final int pid;
        final int uid;

        AODListenerRecord(IBinder binder, int callerPid, int callerUid) {
            token = binder;
            pid   = callerPid;
            uid   = callerUid;
            if (binder != null) {
                try {
                    binder.linkToDeath(this, 0);
                } catch (RemoteException e) {
                    Slog.e(TAG, "AODListenerRecord : linkToDeath error");
                }
            }
        }

        @Override
        public void binderDied() {
            Slog.v(TAG, "AODListenerRecord binderDied");
            synchronized (mListeners) {
                mListeners.remove(this);
            }
            token.unlinkToDeath(this, 0);
        }

        @Override
        public String toString() {
            return "  [Listener: pid:(" + pid + ") uid:(" + uid + ")]";
        }
    }

    // =========================================================================
    // BinderService
    // =========================================================================

    /**
     * Binder implementation of {@link IAODManager}. All methods enforce caller identity before
     * clearing the calling identity and delegating to internal methods.
     */
    private final class BinderService extends IAODManager.Stub {

        @Override
        public boolean isAODState() {
            long identity = Binder.clearCallingIdentity();
            try {
                return mAODSettingHelper.isSystemEnabledForUser(
                        SETTING_AOD_SHOW_STATE, 0, UserHandle.USER_CURRENT);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void updateAODTspRect(int width, int height, int x, int y, String packageName) {
            checkSystemUidOrSystemUiUidOrSystemApp();
            long identity = Binder.clearCallingIdentity();
            try {
                updateAODTspRectInternal(width, height, x, y, packageName);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void updateAODNotiTspRect(int width, int height, int x, int y,
                String packageName) {
            checkSystemUidOrSystemUiUidOrSystemApp();
            long identity = Binder.clearCallingIdentity();
            try {
                updateAODNotiTspRectInternal(width, height, x, y, packageName);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void writeAODCommand(String path, String value, String c, String d, String e) {
            checkSystemUidOrSystemUiUid();
            long identity = Binder.clearCallingIdentity();
            try {
                if (TSP_NODE_MAIN.equals(path) || TSP_NODE_SPEN.equals(path)
                        || TSP_NODE_TSP1.equals(path) || TSP_NODE_TSP2.equals(path)) {
                    mIsSingleTouchMode = "1".equals(value);
                    if (setTspEnabled(path, value)) return;
                }
                writeAODCommandInternal(path, value);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void addLogText(List<String> lines) {
            checkSystemUidOrSystemUiUid();
            long identity = Binder.clearCallingIdentity();
            try {
                checkSystemUid();
                Message msg = mAODLogHandler.obtainMessage(MSG_LOG_TEXT);
                Bundle data = new Bundle();
                data.putStringArrayList("logs", new ArrayList<>(lines));
                msg.setData(data);
                mAODLogHandler.sendMessage(msg);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public int setLiveClockInfo(int type, long a, long b, long c, long d,
                long e, long f, long g, long h) {
            long identity = Binder.clearCallingIdentity();
            try {
                checkSystemUid();
                return -1;
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void setLiveClockNeedle(byte[] data) {
            long identity = Binder.clearCallingIdentity();
            try {
                checkSystemUid();
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public String getActiveImageInfo() {
            long identity = Binder.clearCallingIdentity();
            try {
                checkSystemUid();
                return null;
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void readyToScreenTurningOn() {
            checkSystemUidOrSystemUiUid();
            long identity = Binder.clearCallingIdentity();
            try {
                readyToScreenTurningOnInternal();
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void registerAODListener(IBinder binder) {
            checkSystemUidOrSystemUiUid();
            long identity = Binder.clearCallingIdentity();
            try {
                registerAODListenerInternal(binder);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void unregisterAODListener(IBinder binder) {
            checkSystemUidOrSystemUiUid();
            long identity = Binder.clearCallingIdentity();
            try {
                unregisterAODListenerInternal(binder);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void registerAODDozeCallback(IBinder binder) {
            checkSystemUidOrSystemUiUid();
            long identity = Binder.clearCallingIdentity();
            try {
                registerAODDozeCallbackInternal(binder);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void unregisterAODDozeCallback(IBinder binder) {
            checkSystemUidOrSystemUiUid();
            long identity = Binder.clearCallingIdentity();
            try {
                unregisterAODDozeCallbackInternal(binder);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void acquireDoze(IBinder token, String tag, String packageName) {
            checkSystemUidOrSystemUiUidOrSystemApp();
            int callerUid = Binder.getCallingUid();
            int callerPid = Binder.getCallingPid();
            long identity = Binder.clearCallingIdentity();
            try {
                acquireDozeInternal(token, tag, packageName, callerUid, callerPid);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void releaseDoze(IBinder token) {
            checkSystemUidOrSystemUiUidOrSystemApp();
            long identity = Binder.clearCallingIdentity();
            try {
                releaseDozeInternal(token);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void requestAODToast(String packageName, AODToast toast) {
            checkSystemUidOrSystemUiUidOrSystemApp();
            long identity = Binder.clearCallingIdentity();
            try {
                requestAODToastInternal(toast);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public boolean isSViewCoverBrightnessHigh() {
            checkSystemUidOrSystemUiUid();
            Binder.restoreCallingIdentity(Binder.clearCallingIdentity());
            return false;
        }

        @Override
        public int setLiveClockImage(int type, int size, byte[] data, String tag) {
            long identity = Binder.clearCallingIdentity();
            try {
                if (data == null) {
                    Slog.e(TAG, "setLiveClockImage img_buf is null");
                    return -1;
                }
                checkSystemUid();
                Log.e(TAG, "AODConfig.SUPPORT_ACTIVE_CLOCK is FALSE");
                return -1;
            } catch (Exception e) {
                Slog.e(TAG, "failed setLiveClockImage = " + e);
                return -1;
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public int setLiveClockCommand(int a, int b, int c, int[] args) {
            long identity = Binder.clearCallingIdentity();
            try {
                if (args == null) {
                    Slog.e(TAG, "setLiveClockCommand dataArray is null");
                    return -1;
                }
                checkSystemUid();
                Log.e(TAG, "AODConfig.SUPPORT_ACTIVE_CLOCK is FALSE");
                return -1;
            } catch (Exception e) {
                Slog.e(TAG, "failed setLiveClockCommand = " + e);
                return -1;
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public String getAodActiveArea(boolean isSubDisplay) {
            checkSystemUidOrSystemUiUidOrSystemApp();
            long identity = Binder.clearCallingIdentity();
            int devId = isSubDisplay ? 2 : 1;
            try {
                Log.i(TAG, "getAodActiveArea isSubDisplay=" + isSubDisplay + " devid=" + devId);
                return mInputDeviceManager != null
                        ? mInputDeviceManager.getAodActiveArea(devId) : "NG";
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void setGripData(String data) {
            checkSystemUidOrSystemUiUidOrSystemApp();
            long identity = Binder.clearCallingIdentity();
            try {
                if (mInputDeviceManager != null) {
                    mInputDeviceManager.setGripData(data);
                }
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void dump(FileDescriptor fd, PrintWriter pw, String[] args) {
            if (mContext.checkCallingOrSelfPermission(android.Manifest.permission.DUMP)
                    != PackageManager.PERMISSION_GRANTED) {
                pw.println("Permission Denial: can't dump AODManagerService from pid="
                        + Binder.getCallingPid() + ", uid=" + Binder.getCallingUid()
                        + " without permission android.permission.DUMP");
                return;
            }
            long identity = Binder.clearCallingIdentity();
            try {
                dumpInternal(pw);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        @Override
        public void onShellCommand(FileDescriptor in, FileDescriptor out, FileDescriptor err,
                String[] args, ShellCallback callback, ResultReceiver resultReceiver) {
            int callingUid = Binder.getCallingUid();
            if (callingUid != UID_SHELL && callingUid != UID_ROOT) {
                throw new SecurityException("Caller must be shell");
            }
            long identity = Binder.clearCallingIdentity();
            try {
                AODManagerShellCommand cmd = new AODManagerShellCommand();
                cmd.mContext = mContext;
                cmd.exec(this, in, out, err, args, callback, resultReceiver);
            } finally {
                Binder.restoreCallingIdentity(identity);
            }
        }

        /**
         * Routes a TSP or S Pen enable/disable command to the appropriate
         * {@link SemInputDeviceManager} call based on the sysfs {@code path}.
         *
         * @param path  sysfs node path (one of the {@code TSP_NODE_*} constants)
         * @param value {@code "1"} to enable, {@code "0"} to disable
         * @return {@code true} if the command was handled here; {@code false} if the caller
         *         should fall through to {@link #writeAODCommandInternal}
         */
        private boolean setTspEnabled(String path, String value) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                Slog.i(TAG, "setTSPEnabled: First SDK version is less than S OS");
                return false;
            }
            if (mInputDeviceManager == null) {
                Slog.i(TAG, "setTSPEnabled: mInputDeviceManager is null");
                return false;
            }
            int mode  = mIsSingleTouchMode ? TSP_MODE_SINGLE : TSP_MODE_NORMAL;
            int devId;
            if (TSP_NODE_SPEN.equals(path)) {
                devId = TSP_DEVID_SPEN;
                mInputDeviceManager.setSpenEnabled(devId, mode, false);
            } else {
                devId = TSP_NODE_TSP2.equals(path) ? TSP_DEVID_TSP2 : TSP_DEVID_MAIN;
                mInputDeviceManager.setTspEnabled(devId, mode, false);
            }
            requestedReCalToTSP = mIsSingleTouchMode;
            Log.d(TAG, "setTspEnabled: location=" + path + ", cmd=" + value
                    + ", devid=" + devId + ", mode=" + mode
                    + ", mIsSingleTouchMode=" + mIsSingleTouchMode);
            return true;
        }
    }

    // =========================================================================
    // LocalService
    // =========================================================================

    /**
     * Local (in-process) implementation of {@link AODManagerInternal} published via
     * {@link LocalServices}. Used by WindowManager to coordinate screen-turning-on timing.
     */
    private final class LocalService extends AODManagerInternal {

        @Override
        public boolean isAODAnalogLiveClock() {
            Log.d(TAG, "isAODAnalogLiveClock: mIsAODAnalogLiveClock : " + mIsAODAnalogLiveClock);
            return mIsAODAnalogLiveClock;
        }

        @Override
        public void screenTurningOn(AODManager.AODChangeListener changeListener) {
            if (!AODConfig.SEC_FLOATING_FEATURE_FRAMEWORK_SUPPORT_AOD_DOZE_SERVICE
                    || DEBUG_TURNING_ON_DELAYED == 0) {
                Log.d(TAG, "screenTurningOn directly");
                if (changeListener != null) {
                    changeListener.readyToScreenTurningOn();
                } else {
                    Log.d(TAG, "screenTurningOn : Do nothing, There is no Listener");
                }
                return;
            }

            if (mAODHandler.hasCallbacks(mScreenTurningOnRunnable)) {
                mAODHandler.removeCallbacks(mScreenTurningOnRunnable);
            }
            Log.d(TAG, "screenTurningOn post");
            if (DEBUG_TURNING_ON_DELAYED != 0) {
                Log.d(TAG, "screenTurningOn post - add delay +" + DEBUG_TURNING_ON_DELAYED);
            }
            synchronized (mScreenTurningOnLock) {
                mAODChangeListener = changeListener;
            }
            mAODHandler.postDelayed(mScreenTurningOnRunnable, DEBUG_TURNING_ON_DELAYED);

            // Notify all registered AOD listeners
            checkSystemUid();
            synchronized (mListeners) {
                for (AODListenerRecord record : mListeners) {
                    if (record == null) continue;
                    if (record.token == null) {
                        Slog.w(TAG, "onScreenTurningOn : token is null");
                        continue;
                    }
                    try {
                        IAODCallback callback = IAODCallback.Stub.asInterface(record.token);
                        if (callback != null) callback.onScreenTurningOn();
                    } catch (RemoteException e) {
                        Slog.e(TAG, "_onScreenTurningOn : RemoteException : ", e);
                    }
                }
            }
        }
    }

    // =========================================================================
    // SettingsObserver
    // =========================================================================

    /**
     * Observes all AOD-related {@link Settings} URIs and propagates changes to
     * {@link #updateSettings()} or the appropriate targeted handler.
     */
    private final class SettingsObserver extends ContentObserver {
        private final Uri mAODShowStateUri;
        private final Uri mDozeAlwaysOnUri;
        private final Uri mAODLowPowerUri;
        private final Uri mAODPowerSavingModeUri;

        SettingsObserver(Handler handler) {
            super(handler);
            mAODShowStateUri     = Settings.System.getUriFor(SETTING_AOD_SHOW_STATE);
            mDozeAlwaysOnUri     = Settings.Secure.getUriFor(SETTING_DOZE_ALWAYS_ON);
            mAODLowPowerUri      = Settings.Global.getUriFor(SETTING_LOW_POWER);
            mAODPowerSavingModeUri = Settings.System.getUriFor(SETTING_UPSM);
        }

        @Override
        public void onChange(boolean selfChange, Uri uri) {
            // URIs from Settings.System/Global that don't embed a caller package
            boolean hasCallerPackage = !mAODShowStateUri.equals(uri)
                    && !mAODLowPowerUri.equals(uri)
                    && !mAODPowerSavingModeUri.equals(uri);

            String callerPackage = null;
            if (hasCallerPackage) {
                try (Cursor cursor = mContext.getContentResolver()
                        .query(uri, new String[]{"package"}, null, null, null)) {
                    if (cursor != null && cursor.getCount() > 0 && cursor.moveToFirst()) {
                        callerPackage = cursor.getString(cursor.getColumnIndex("package"));
                    }
                } catch (Exception e) {
                    Log.e(TAG, e.toString());
                }
            }

            if (mAODShowStateUri.equals(uri)) {
                boolean isAodActive = mAODSettingHelper.isSystemEnabledForUser(
                        SETTING_AOD_SHOW_STATE, 0, UserHandle.USER_CURRENT);
                if (mIsAODStartStop != isAodActive) {
                    mIsAODStartStop = isAodActive;
                }
                return;
            }

            String logMsg = hasCallerPackage
                    ? "onChange : " + uri + " , called by package : " + callerPackage
                    : "onChange : " + uri;
            addAODTspLog(logMsg);

            if (mDozeAlwaysOnUri.equals(uri)) {
                updateDozeAlwaysOn();
                return;
            }

            updateSettings();
        }

        /**
         * Synchronises {@code aod_mode} and {@code aod_charging_mode} settings with the
         * current value of {@code doze_always_on}. Called when the doze-always-on setting
         * changes.
         */
        private void updateDozeAlwaysOn() {
            synchronized (mLock) {
                try {
                    boolean dozeAlwaysOn = mAODSettingHelper.isSecureEnabledForUser(
                            SETTING_DOZE_ALWAYS_ON, UserHandle.USER_CURRENT);
                    addAODTspLog("updateDozeAlwaysOn: dozeAlwaysOn = " + dozeAlwaysOn);

                    AODSettingHelper helper = mAODSettingHelper;
                    boolean aodMode = helper.isSystemEnabledForUser(
                            SETTING_AOD_MODE, helper.getDefaultAodSetting(),
                            UserHandle.USER_CURRENT);
                    if (dozeAlwaysOn != aodMode) {
                        helper.putSystemIntForUser(
                                SETTING_AOD_MODE, dozeAlwaysOn ? 1 : 0, UserHandle.USER_CURRENT);
                    }
                    boolean chargingMode = helper.isSystemEnabledForUser(
                            SETTING_AOD_CHARGING, 1, UserHandle.USER_CURRENT);
                    if (dozeAlwaysOn != chargingMode) {
                        helper.putSystemIntForUser(
                                SETTING_AOD_CHARGING, dozeAlwaysOn ? 1 : 0, UserHandle.USER_CURRENT);
                    }
                } catch (Settings.SettingNotFoundException e) {
                    addAODTspLog("updateDozeAlwaysOn : doze_always_on doesn't exist. " + e);
                }
            }
        }
    }
}
