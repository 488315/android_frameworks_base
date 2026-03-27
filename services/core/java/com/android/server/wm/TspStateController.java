/*
 * Copyright (C) 2024 The LineageOS Project
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.server.wm;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Message;
import android.util.Slog;
import android.view.Surface;

import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Controls Samsung TSP (touchscreen) grip/deadzone parameters for the gts9wifi.
 *
 * Programs the STMicro touch IC via /sys/class/sec/tsp/cmd to suppress
 * accidental edge touches when the tablet is held. Handles orientation
 * switching (portrait/landscape) and adjusts grip zones based on whether
 * the focused window belongs to a first-party or third-party app.
 *
 * Ported from Samsung's TspStateController in com.android.server.wm,
 * stripped of Samsung-private dependencies.
 */
final class TspStateController {

    private static final String TAG = "TspStateController";
    private static final String TSP_CMD_NODE = "/sys/class/sec/tsp/cmd";

    // --- Tablet-default grip commands for gts9wifi (2560x1600 panel) ---
    // Device is landscape-primary: ROTATION_0 = landscape, ROTATION_90/270 = portrait.
    // "Portrait" from the IC's perspective = device rotated to portrait orientation
    //   (physical: 1600px wide x 2560px tall).
    // "Landscape" = natural state (physical: 2560px wide x 1600px tall).
    //
    // Parameter derivation from Samsung TspGripCommand case 3 (tablet default):
    //   "0.35%,0.35%,0,0,2.11%,0,0.22%,0.22%,1.32%,1.32%"
    //   edge_range=34 (2.11% of 1600w), up_x=dn_x=6 (0.35% of 1600w)
    //   land_top/bot deadzone=4 (0.22% of 1600h), land_top/bot grip=21 (1.32% of 1600h)

    /** Portrait grip zone params — stored in IC at boot, persist across orientation switches. */
    private static final String CMD_PORTRAIT_PARAMS =
            "set_grip_data,1,34,6,6,0,6,2560";
    /** Clear landscape mode → IC uses stored portrait params. */
    private static final String CMD_PORTRAIT_ACTIVE =
            "set_grip_data,2,0";
    /** Enable landscape grip mode. */
    private static final String CMD_LANDSCAPE_ACTIVE =
            "set_grip_data,2,1,0,0,4,4,21,21";
    /** Disable directional edge handler — not used on tablets. */
    private static final String CMD_EDGE_CLEAR =
            "set_grip_data,0,0,0,0";
    /** Palm rejection for S Pen drawing — always enabled on gts9wifi. */
    private static final String CMD_NOTE_MODE_ON =
            "set_note_mode,1";

    // Third-party app grips — smaller zones (TspGripCommand case 6, tablet).
    // Derived from "0.35%,0.35%,0,0,1.41%,0,0.22%,0.22%,0.88%,0.88%":
    //   edge_range=23 (1.41% of 1600w), land_top/bot grip=14 (0.88% of 1600h)
    private static final String CMD_3P_PORTRAIT_PARAMS =
            "set_grip_data,1,23,6,6,0,6,2560";
    private static final String CMD_3P_LANDSCAPE_ACTIVE =
            "set_grip_data,2,1,0,0,4,4,14,14";

    private static final int MSG_UPDATE_WINDOW   = 1;
    private static final int MSG_SET_ORIENTATION = 2;

    /** Debounce window focus updates (matches Samsung's 500 ms delay). */
    private static final long WINDOW_POLICY_DEBOUNCE_MS = 500;

    private final Handler mHandler;

    boolean mAwake = true;
    /** Current IC orientation state (false = landscape = natural for gts9wifi). */
    boolean mIsPortrait = false;
    /** Whether the current focused window is a third-party app. */
    boolean mIs3rdParty = false;
    /** True once portrait params have been written to the IC. */
    boolean mPortraitParamsWritten = false;

    TspStateController(Context context) {
        HandlerThread ht = new HandlerThread("TspStateManager");
        ht.start();
        mHandler = new Handler(ht.getLooper()) {
            @Override
            public void handleMessage(Message msg) {
                switch (msg.what) {
                    case MSG_UPDATE_WINDOW:
                        handleUpdateWindow((WindowState) msg.obj);
                        break;
                    case MSG_SET_ORIENTATION:
                        handleSetOrientation(msg.arg1 == 1);
                        break;
                }
            }
        };
        // Program portrait params into IC at startup.
        // These persist across landscape/portrait switches until next boot or explicit overwrite.
        mHandler.post(() -> {
            writeCmdInternal(CMD_PORTRAIT_PARAMS);
            writeCmdInternal(CMD_EDGE_CLEAR);
            writeCmdInternal(CMD_NOTE_MODE_ON);
            mPortraitParamsWritten = true;
            // Apply initial orientation — gts9wifi starts in landscape.
            handleSetOrientation(false);
        });
    }

    /**
     * Called when the display rotation changes.
     * @param isPortrait true when the device is rotated to portrait orientation
     *                   (ROTATION_90 or ROTATION_270 on gts9wifi).
     */
    void setOrientation(boolean isPortrait) {
        mHandler.removeMessages(MSG_SET_ORIENTATION);
        mHandler.sendMessage(
                mHandler.obtainMessage(MSG_SET_ORIENTATION, isPortrait ? 1 : 0, 0));
    }

    /**
     * Called when the focused window changes. Debounced to avoid rapid IC writes
     * during app launch sequences.
     */
    void updateWindowPolicy(WindowState w) {
        mHandler.removeMessages(MSG_UPDATE_WINDOW);
        mHandler.sendMessageDelayed(
                mHandler.obtainMessage(MSG_UPDATE_WINDOW, w), WINDOW_POLICY_DEBOUNCE_MS);
    }

    /** Called on screen on/off to gate sysfs writes while the display is off. */
    void setAwake(boolean awake) {
        mAwake = awake;
    }

    private void handleSetOrientation(boolean isPortrait) {
        if (mIsPortrait == isPortrait) return;
        mIsPortrait = isPortrait;
        Slog.d(TAG, "setOrientation portrait=" + isPortrait + " 3rdParty=" + mIs3rdParty);
        if (isPortrait) {
            writeCmdInternal(CMD_PORTRAIT_ACTIVE);
        } else {
            writeCmdInternal(mIs3rdParty ? CMD_3P_LANDSCAPE_ACTIVE : CMD_LANDSCAPE_ACTIVE);
        }
    }

    private void handleUpdateWindow(WindowState w) {
        if (w == null) return;
        // Third-party apps: uid >= FIRST_APPLICATION_UID (10000).
        // System apps (uid < 10000) get the full tablet grip zone.
        final boolean is3p = w.mOwnerUid >= 10000;
        if (is3p == mIs3rdParty) return;
        mIs3rdParty = is3p;
        Slog.d(TAG, "updateWindowPolicy 3rdParty=" + is3p + " portrait=" + mIsPortrait);
        if (mIsPortrait) {
            if (mPortraitParamsWritten) {
                writeCmdInternal(is3p ? CMD_3P_PORTRAIT_PARAMS : CMD_PORTRAIT_PARAMS);
                writeCmdInternal(CMD_PORTRAIT_ACTIVE);
            }
        } else {
            writeCmdInternal(is3p ? CMD_3P_LANDSCAPE_ACTIVE : CMD_LANDSCAPE_ACTIVE);
        }
    }

    /**
     * Write a command to the TSP sysfs cmd node.
     * Must be called on the handler thread only.
     * Each sysfs write requires a fresh open/write/close cycle to trigger the kernel
     * store callback.
     */
    private void writeCmdInternal(String cmd) {
        if (!mAwake) return;
        try (FileOutputStream fos = new FileOutputStream(TSP_CMD_NODE)) {
            fos.write(cmd.getBytes());
            fos.flush();
            Slog.v(TAG, "wrote: " + cmd);
        } catch (IOException e) {
            Slog.w(TAG, "write failed [" + cmd + "]: " + e.getMessage());
        }
    }
}
