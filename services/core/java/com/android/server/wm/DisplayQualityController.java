/*
 * Copyright (C) 2024 The LineageOS Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.server.wm;

import android.content.ContentResolver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.provider.Settings;
import android.util.Slog;
import android.view.WindowManager;

import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Controls Samsung MDNIE (Mobile Digital Natural Image Engine) display quality parameters
 * for the gts9wifi via sysfs nodes under /sys/class/mdnie/mdnie/.
 *
 * Manages night mode (reading filter), anti-flicker (AFC/DC dimming), white balance
 * (whiteRGB offset), content-aware scenario switching, accessibility color modes,
 * and color lens overlays. All state is persisted via Settings.System keys so user
 * preferences survive reboots.
 *
 * Runs sysfs I/O on a dedicated HandlerThread to avoid blocking the WM lock.
 * Gated behind setAwake(false) when the display is off.
 */
final class DisplayQualityController {

    private static final String TAG = "DisplayQualityController";

    // --- Sysfs nodes ---
    private static final String MDNIE_BASE          = "/sys/class/mdnie/mdnie/";
    private static final String NODE_NIGHT_MODE      = MDNIE_BASE + "night_mode";
    private static final String NODE_AFC             = MDNIE_BASE + "afc";
    private static final String NODE_WHITE_BALANCE   = MDNIE_BASE + "whiteRGB";
    private static final String NODE_SCENARIO        = MDNIE_BASE + "scenario";
    private static final String NODE_ACCESSIBILITY   = MDNIE_BASE + "accessibility";
    private static final String NODE_COLOR_LENS      = MDNIE_BASE + "color_lens";

    // --- Settings keys ---
    /**
     * Night mode level: 0 = off; 1–6 maps to IC levels 0–5.
     * Written as "<enable> <level>" where enable=1, level=value-1.
     */
    static final String KEY_NIGHT_MODE    = "gts9_display_night_mode";
    /** Anti-flicker (AFC/DC dimming): 0 = off, 1 = on. */
    static final String KEY_ANTI_FLICKER  = "gts9_display_anti_flicker";
    /** White balance offset string: "<r> <g> <b>", each −40 to 0. */
    static final String KEY_WHITE_BALANCE = "gts9_display_white_balance";
    /**
     * Display scenario: −1 = auto (per focused app); 0–16 = locked to a specific
     * MDNIE scenario. See SCENARIO_* constants below.
     */
    static final String KEY_SCENARIO      = "gts9_display_scenario";
    /** Accessibility color mode: 0=off, 1=negative, 4=grayscale (see ACCESSIBILITY_* values). */
    static final String KEY_ACCESSIBILITY = "gts9_display_accessibility";
    /** Color lens: "<enable> <color 0-11> <level 0-8>". "0 0 0" = off. */
    static final String KEY_COLOR_LENS    = "gts9_display_color_lens";

    // --- MDNIE scenario IDs ---
    private static final int SCENARIO_UI               = 0;
    private static final int SCENARIO_CAMERA           = 4;
    private static final int SCENARIO_BROWSER          = 8;
    private static final int SCENARIO_VIDEO_ENHANCER   = 14;

    // --- Default AFC ROI values ---
    private static final String AFC_OFF = "0 255 255 255 255 255 255 255 255 255 255 255 255";
    private static final String AFC_ON  = "1 128 128 128 128 128 128 128 128 128 128 128 128";

    // --- Known camera package prefixes ---
    private static final String[] CAMERA_PACKAGES = {
            "com.sec.android.app.camera",
            "com.android.camera2",
            "com.google.android.GoogleCamera",
            "org.lineageos.aperture",
    };

    // --- Known browser package prefixes ---
    private static final String[] BROWSER_PACKAGES = {
            "com.android.chrome",
            "org.chromium.chrome",
            "com.sec.android.app.sbrowser",
            "org.mozilla.firefox",
            "com.microsoft.emmx",
            "com.brave.browser",
    };

    private static final int MSG_SETTINGS_CHANGED    = 1;
    private static final int MSG_UPDATE_WINDOW       = 2;

    private static final long WINDOW_DEBOUNCE_MS = 500;

    private final Context mContext;
    private final Handler mHandler;

    boolean mAwake = true;
    /** Current scenario written to IC; used to suppress no-op writes. */
    private int mCurrentScenario = SCENARIO_UI;

    DisplayQualityController(Context context) {
        mContext = context;
        HandlerThread ht = new HandlerThread("DisplayQualityManager");
        ht.start();
        mHandler = new Handler(ht.getLooper()) {
            @Override
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case MSG_SETTINGS_CHANGED:
                        handleSettingsChanged();
                        break;
                    case MSG_UPDATE_WINDOW:
                        handleUpdateWindow((WindowState) msg.obj);
                        break;
                }
            }
        };
        mHandler.post(() -> {
            applyAllSettings();
            registerSettingsObserver();
        });
    }

    /**
     * Called when the focused window changes. Debounced to avoid rapid IC writes
     * during app-launch sequences. Only triggers scenario switching when the user
     * has not locked to a specific scenario (KEY_SCENARIO == -1).
     */
    void updateWindowPolicy(WindowState w) {
        mHandler.removeMessages(MSG_UPDATE_WINDOW);
        mHandler.sendMessageDelayed(
                mHandler.obtainMessage(MSG_UPDATE_WINDOW, w), WINDOW_DEBOUNCE_MS);
    }

    /** Gates all sysfs writes while the display is off. */
    void setAwake(boolean awake) {
        mAwake = awake;
        if (awake) {
            // Re-apply full state on screen-on to recover from any OEM resets.
            mHandler.post(this::applyAllSettings);
        }
    }

    // -------------------------------------------------------------------------
    // Handler-thread methods
    // -------------------------------------------------------------------------

    private void applyAllSettings() {
        handleApplyNightMode();
        handleApplyAfc();
        handleApplyWhiteBalance();
        handleApplyAccessibility();
        handleApplyColorLens();
        // Scenario: apply current auto-detected or locked value
        final int locked = Settings.System.getInt(
                mContext.getContentResolver(), KEY_SCENARIO, -1);
        int scenario = (locked >= 0 && locked <= 16) ? locked : SCENARIO_UI;
        handleApplyScenario(scenario);
    }

    private void handleApplyNightMode() {
        final int value = Settings.System.getInt(
                mContext.getContentResolver(), KEY_NIGHT_MODE, 0);
        final String cmd;
        if (value <= 0) {
            cmd = "0 0";
        } else {
            final int level = Math.min(value - 1, 5); // value 1–6 → level 0–5
            cmd = "1 " + level;
        }
        Slog.d(TAG, "night_mode: " + cmd);
        writeCmdInternal(NODE_NIGHT_MODE, cmd);
    }

    private void handleApplyAfc() {
        final int enabled = Settings.System.getInt(
                mContext.getContentResolver(), KEY_ANTI_FLICKER, 0);
        final String cmd = (enabled != 0) ? AFC_ON : AFC_OFF;
        Slog.d(TAG, "afc: " + cmd);
        writeCmdInternal(NODE_AFC, cmd);
    }

    private void handleApplyWhiteBalance() {
        String value = Settings.System.getString(
                mContext.getContentResolver(), KEY_WHITE_BALANCE);
        if (value == null || value.isEmpty()) {
            value = "0 0 0";
        }
        // Validate: must be 3 integers in [-40, 0]
        if (isValidWhiteBalance(value)) {
            Slog.d(TAG, "whiteRGB: " + value);
            writeCmdInternal(NODE_WHITE_BALANCE, value);
        } else {
            Slog.w(TAG, "whiteRGB: invalid value '" + value + "', resetting to 0 0 0");
            Settings.System.putString(mContext.getContentResolver(), KEY_WHITE_BALANCE, "0 0 0");
            writeCmdInternal(NODE_WHITE_BALANCE, "0 0 0");
        }
    }

    private void handleApplyScenario(int scenario) {
        if (mCurrentScenario == scenario) return;
        mCurrentScenario = scenario;
        Slog.d(TAG, "scenario: " + scenario);
        writeCmdInternal(NODE_SCENARIO, String.valueOf(scenario));
    }

    private void handleApplyAccessibility() {
        final int mode = Settings.System.getInt(
                mContext.getContentResolver(), KEY_ACCESSIBILITY, 0);
        final int clamped = Math.max(0, Math.min(mode, 6));
        Slog.d(TAG, "accessibility: " + clamped);
        writeCmdInternal(NODE_ACCESSIBILITY, String.valueOf(clamped));
    }

    private void handleApplyColorLens() {
        String value = Settings.System.getString(
                mContext.getContentResolver(), KEY_COLOR_LENS);
        if (value == null || value.isEmpty()) {
            value = "0 0 0";
        }
        Slog.d(TAG, "color_lens: " + value);
        writeCmdInternal(NODE_COLOR_LENS, value);
    }

    private void handleSettingsChanged() {
        applyAllSettings();
    }

    private void handleUpdateWindow(WindowState w) {
        if (w == null) return;
        final int locked = Settings.System.getInt(
                mContext.getContentResolver(), KEY_SCENARIO, -1);
        if (locked >= 0 && locked <= 16) {
            // User has locked a specific scenario — don't auto-switch.
            return;
        }
        final int scenario = detectScenario(w);
        handleApplyScenario(scenario);
    }

    // -------------------------------------------------------------------------
    // Scenario detection
    // -------------------------------------------------------------------------

    private int detectScenario(WindowState w) {
        final String pkg = w.mAttrs.packageName;

        if (pkg != null) {
            for (String prefix : CAMERA_PACKAGES) {
                if (pkg.startsWith(prefix)) return SCENARIO_CAMERA;
            }
            for (String prefix : BROWSER_PACKAGES) {
                if (pkg.startsWith(prefix)) return SCENARIO_BROWSER;
            }
        }

        // Video: full-screen window keeping the display on (media players, streaming apps).
        final int flags = w.mAttrs.flags;
        final boolean keepsScreenOn =
                (flags & WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0;
        if (keepsScreenOn && w.getWindowingMode() ==
                android.app.WindowConfiguration.WINDOWING_MODE_FULLSCREEN) {
            return SCENARIO_VIDEO_ENHANCER;
        }

        return SCENARIO_UI;
    }

    // -------------------------------------------------------------------------
    // Settings observer
    // -------------------------------------------------------------------------

    private void registerSettingsObserver() {
        final ContentResolver cr = mContext.getContentResolver();
        final ContentObserver observer = new ContentObserver(mHandler) {
            @Override
            public void onChange(boolean selfChange, Uri uri) {
                mHandler.removeMessages(MSG_SETTINGS_CHANGED);
                mHandler.sendEmptyMessage(MSG_SETTINGS_CHANGED);
            }
        };
        for (String key : new String[]{
                KEY_NIGHT_MODE, KEY_ANTI_FLICKER, KEY_WHITE_BALANCE,
                KEY_SCENARIO, KEY_ACCESSIBILITY, KEY_COLOR_LENS}) {
            cr.registerContentObserver(
                    Settings.System.getUriFor(key), false, observer);
        }
    }

    // -------------------------------------------------------------------------
    // Sysfs write helper
    // -------------------------------------------------------------------------

    private void writeCmdInternal(String path, String value) {
        if (!mAwake) return;
        try (FileOutputStream fos = new FileOutputStream(path)) {
            fos.write(value.getBytes());
            fos.flush();
            Slog.v(TAG, "wrote [" + path + "]: " + value);
        } catch (IOException e) {
            Slog.w(TAG, "write failed [" + path + "]: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Validation helpers
    // -------------------------------------------------------------------------

    private static boolean isValidWhiteBalance(String value) {
        try {
            final String[] parts = value.split(" ");
            if (parts.length != 3) return false;
            for (String part : parts) {
                final int v = Integer.parseInt(part.trim());
                if (v < -40 || v > 0) return false;
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
