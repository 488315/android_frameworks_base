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

package com.android.systemui.biometrics;

import android.annotation.Nullable;
import android.content.Context;
import android.graphics.PixelFormat;
import android.os.FileObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;

import com.android.systemui.res.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Samsung optical UDFPS display mode controller for the Galaxy Tab S9 Wi-Fi (gts9wifi).
 *
 * <p>The hardware light source (green illumination circle) is written by the AIDL fingerprint HAL
 * directly to {@code /sys/class/lcd/panel/fp_green_circle} in {@code Session::onPointerDown} and
 * {@code Session::onPointerUp}. This controller handles only the framework-side responsibilities:
 *
 * <ol>
 *   <li>Writes {@code /sys/class/lcd/panel/mask_brightness} to boost the panel mask area to the
 *       optical sensor target nits (319 nits, from HAL {@code semGetSensorData("brightness")}) so
 *       the sensor receives adequate illumination during capture.
 *   <li>Watches {@code /sys/class/lcd/panel/actual_mask_brightness} (read-only panel feedback) to
 *       confirm when the hardware HBM boost is active and extend the wake lock if needed.
 *   <li>A full-screen dimming mask overlay whose alpha is computed from the current backlight
 *       brightness using the same formula as Samsung's {@code UdfpsMaskWindow}. This prevents the
 *       optical camera from being overexposed by ambient panel light during capture.
 *   <li>A {@link PowerManager.WakeLock} held during capture to prevent the display from dimming
 *       or turning off mid-authentication.
 * </ol>
 *
 * <p>Alpha formula (reverse-engineered from Samsung's {@code UdfpsMaskWindow.updateBackgroundColor}):
 * <pre>
 *   nits  = 1.644 * bl − (bl ≤ 128 ? 0.23*bl − 2.0 : (255 − bl) * 0.215)
 *   alpha = clamp(1 − pow(nits / SENSOR_NITS, 0.5405), 0, MAX_MASK_ALPHA)
 * </pre>
 * where {@code bl} is the raw 0-255 backlight value and {@code SENSOR_NITS} is read from
 * {@code config_udfpsSensorNits} (device overlay, e.g. 525 for gts9wifi).
 */
public class SamsungOpticalUdfpsController implements UdfpsDisplayModeProvider {

    private static final String TAG = "SamsungOpticalUdfps";

    // Maximum mask alpha, capped to avoid fully blocking the sensor channel.
    private static final float MAX_MASK_ALPHA = 0.93f;

    // QCOM backlight sysfs path (DisplayBrightnessMonitor, Build.HARDWARE == "qcom" branch).
    private static final String BACKLIGHT_PATH =
            "/sys/class/backlight/panel0-backlight/brightness";

    // SM8550 / Q5_S6E3XA2 panel: MAX_BL_PF_LEVEL = 255 (direct 0-255 range, no scaling needed).
    private static final int BACKLIGHT_DEFAULT = 127;

    // WakeLock timeout covers one capture cycle (~300 ms) with headroom.
    private static final long WAKE_LOCK_TIMEOUT_MS = 600L;

    // Panel sysfs node: write target nits (from config_udfpsMaskBrightnessNits overlay) to boost
    // the mask area for optical capture. Write "0" on disable.
    private static final String MASK_BRIGHTNESS_PATH =
            "/sys/class/lcd/panel/mask_brightness";
    private static final String MASK_BRIGHTNESS_OFF = "0";

    // Read-only panel feedback node: non-zero when panel HBM boost is active.
    // Mirrors Samsung's DisplayStateManager FileObserver on actual_mask_brightness.
    private static final String ACTUAL_MASK_BRIGHTNESS_PATH =
            "/sys/class/lcd/panel/actual_mask_brightness";

    private final Handler mMainHandler = new Handler(Looper.getMainLooper());
    private final WindowManager mWindowManager;
    private final PowerManager mPowerManager;
    private final Context mContext;
    private final boolean mMaskBrightnessSupported;
    private final boolean mActualMaskBrightnessSupported;

    // Read from device overlay at construction time.
    private final int mMaskBrightnessNits;   // config_udfpsMaskBrightnessNits  (e.g. 319)
    private final float mSensorNits;         // config_udfpsSensorNits           (e.g. 525)

    @Nullable private View mMaskView;
    @Nullable private FileObserver mBrightnessObserver;
    @Nullable private FileObserver mActualMaskObserver;
    @Nullable private PowerManager.WakeLock mWakeLock;

    private int mCurrentBrightness = BACKLIGHT_DEFAULT;
    private boolean mEnabled = false;

    public SamsungOpticalUdfpsController(Context context) {
        mContext = context;
        mWindowManager = context.getSystemService(WindowManager.class);
        mPowerManager = context.getSystemService(PowerManager.class);
        mMaskBrightnessNits = context.getResources().getInteger(
                R.integer.config_udfpsMaskBrightnessNits);
        mSensorNits = context.getResources().getInteger(
                R.integer.config_udfpsSensorNits);
        mMaskBrightnessSupported = mMaskBrightnessNits > 0
                && new File(MASK_BRIGHTNESS_PATH).exists();
        mActualMaskBrightnessSupported = new File(ACTUAL_MASK_BRIGHTNESS_PATH).exists();
        Log.d(TAG, "mask_brightness=" + mMaskBrightnessSupported
                + " maskNits=" + mMaskBrightnessNits
                + " sensorNits=" + mSensorNits
                + " actual_mask_brightness=" + mActualMaskBrightnessSupported);
    }

    @Override
    public void enable(@Nullable Runnable onEnabled) {
        mEnabled = true;
        writeMaskBrightness(String.valueOf(mMaskBrightnessNits));
        mCurrentBrightness = readBacklight();
        startBrightnessObserver();
        startActualMaskObserver();
        showMaskView();
        acquireWakeLock();
        if (onEnabled != null) {
            onEnabled.run();
        }
    }

    @Override
    public void disable(@Nullable Runnable onDisabled) {
        mEnabled = false;
        stopBrightnessObserver();
        stopActualMaskObserver();
        removeMaskView();
        releaseWakeLock();
        writeMaskBrightness(MASK_BRIGHTNESS_OFF);
        if (onDisabled != null) {
            onDisabled.run();
        }
    }

    // -------------------------------------------------------------------------
    // Backlight monitoring
    // -------------------------------------------------------------------------

    private int readBacklight() {
        try {
            byte[] data = Files.readAllBytes(new File(BACKLIGHT_PATH).toPath());
            return Integer.parseInt(new String(data, StandardCharsets.UTF_8).trim());
        } catch (IOException | NumberFormatException e) {
            Log.w(TAG, "readBacklight failed: " + e.getMessage());
            return BACKLIGHT_DEFAULT;
        }
    }

    private void startBrightnessObserver() {
        mBrightnessObserver = new FileObserver(new File(BACKLIGHT_PATH), FileObserver.MODIFY) {
            @Override
            public void onEvent(int event, @Nullable String path) {
                final int brightness = readBacklight();
                mMainHandler.post(() -> updateMaskAlpha(brightness));
            }
        };
        mBrightnessObserver.startWatching();
    }

    private void stopBrightnessObserver() {
        if (mBrightnessObserver != null) {
            mBrightnessObserver.stopWatching();
            mBrightnessObserver = null;
        }
    }

    // -------------------------------------------------------------------------
    // actual_mask_brightness – hardware HBM feedback
    // -------------------------------------------------------------------------

    /**
     * Watches {@code actual_mask_brightness} (read-only, written by the panel driver) for MODIFY
     * events. A non-zero value confirms HBM is active on the sensor area. Mirrors Samsung's
     * {@code DisplayStateManager} FileObserver logic.
     */
    private void startActualMaskObserver() {
        if (!mActualMaskBrightnessSupported || mActualMaskObserver != null) return;
        mActualMaskObserver = new FileObserver(
                new File(ACTUAL_MASK_BRIGHTNESS_PATH), FileObserver.MODIFY) {
            @Override
            public void onEvent(int event, @Nullable String path) {
                final boolean hbmActive = isHbmActive();
                mMainHandler.post(() -> onActualMaskBrightnessChanged(hbmActive));
            }
        };
        mActualMaskObserver.startWatching();
    }

    private void stopActualMaskObserver() {
        if (mActualMaskObserver != null) {
            mActualMaskObserver.stopWatching();
            mActualMaskObserver = null;
        }
    }

    private boolean isHbmActive() {
        try {
            byte[] data = Files.readAllBytes(new File(ACTUAL_MASK_BRIGHTNESS_PATH).toPath());
            String val = new String(data, StandardCharsets.UTF_8).trim();
            return !val.isEmpty() && !val.equals("0");
        } catch (IOException e) {
            Log.w(TAG, "isHbmActive: " + e.getMessage());
            return false;
        }
    }

    private void onActualMaskBrightnessChanged(boolean hbmActive) {
        Log.d(TAG, "onActualMaskBrightnessChanged: hbmActive=" + hbmActive);
        if (!mEnabled) return;
        if (hbmActive) {
            // Panel confirmed HBM boost is active – extend wake lock to cover capture.
            acquireWakeLock();
        }
    }

    // -------------------------------------------------------------------------
    // mask_brightness – panel HBM boost control
    // -------------------------------------------------------------------------

    private void writeMaskBrightness(String value) {
        if (!mMaskBrightnessSupported) return;
        try (FileOutputStream fos = new FileOutputStream(MASK_BRIGHTNESS_PATH)) {
            fos.write(value.getBytes(StandardCharsets.UTF_8));
            Log.d(TAG, "writeMaskBrightness: " + value);
        } catch (IOException e) {
            Log.e(TAG, "writeMaskBrightness failed: " + e.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Mask overlay window
    // -------------------------------------------------------------------------

    private void showMaskView() {
        if (mMaskView != null) return;

        mMaskView = new View(mContext);
        updateMaskAlpha(mCurrentBrightness);

        final WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT);
        // Extend into display cutout regions so the mask covers the full panel area.
        lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        lp.setFitInsetsTypes(0);
        lp.setTitle("SamsungOpticalFpMask");

        try {
            mWindowManager.addView(mMaskView, lp);
        } catch (Exception e) {
            Log.e(TAG, "showMaskView: failed to add window", e);
            mMaskView = null;
        }
    }

    private void removeMaskView() {
        if (mMaskView != null) {
            try {
                mWindowManager.removeViewImmediate(mMaskView);
            } catch (Exception e) {
                Log.w(TAG, "removeMaskView: " + e.getMessage());
            }
            mMaskView = null;
        }
    }

    /**
     * Compute and apply the brightness-dependent mask alpha.
     *
     * <p>Formula from Samsung {@code UdfpsMaskWindow.updateBackgroundColor}:
     * <pre>
     *   nits  = 1.644*bl − correction
     *   correction = bl ≤ 128 ? (0.23*bl − 2.0) : (255 − bl) * 0.215
     *   alpha = 1 − pow(nits / SENSOR_NITS, 0.5405), clamped to [0, MAX_MASK_ALPHA]
     * </pre>
     */
    private void updateMaskAlpha(int brightness) {
        if (mMaskView == null) return;
        mCurrentBrightness = brightness;

        final float bl = brightness;
        final float correction = (bl <= 128f)
                ? (0.23f * bl - 2.0f)
                : (255f - bl) * 0.215f;
        final float nits = 1.644f * bl - correction;

        float alpha;
        if (nits <= 0f) {
            alpha = MAX_MASK_ALPHA;
        } else if (mSensorNits <= 0f || nits >= mSensorNits) {
            alpha = 0f;
        } else {
            alpha = 1.0f - (float) Math.pow(nits / mSensorNits, 0.5405);
            alpha = Math.min(MAX_MASK_ALPHA, Math.max(0f, alpha));
        }

        // Black overlay: alpha channel only, no RGB component.
        final int argb = ((int) (255f * alpha)) << 24;
        mMaskView.setBackgroundColor(argb);

        Log.d(TAG, "updateMaskAlpha: bl=" + brightness
                + " nits=" + nits + " alpha=" + alpha
                + " argb=0x" + Integer.toHexString(argb));
    }

    // -------------------------------------------------------------------------
    // WakeLock – keeps the display from dimming during capture
    // -------------------------------------------------------------------------

    private void acquireWakeLock() {
        if (mWakeLock == null) {
            mWakeLock = mPowerManager.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ON_AFTER_RELEASE,
                    TAG + ":capture");
            mWakeLock.setReferenceCounted(false);
        }
        if (!mWakeLock.isHeld()) {
            mWakeLock.acquire(WAKE_LOCK_TIMEOUT_MS);
        }
    }

    private void releaseWakeLock() {
        if (mWakeLock != null && mWakeLock.isHeld()) {
            mWakeLock.release();
        }
    }
}
