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

package com.android.systemui.battery;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.VectorDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.vectordrawable.graphics.drawable.ArgbEvaluator;

import com.android.systemui.res.R;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Samsung-style status bar battery drawable.
 *
 * <p>This is a clean rewrite of the One UI renderer behavior around the status bar icon geometry
 * and glyph placement. It intentionally stays inside the existing SystemUI battery stack rather
 * than depending on Samsung-only framework classes.
 */
public final class SamsungBatteryMeterDrawable extends Drawable {
    private static final float BATTERY_BACKGROUND_ALPHA = 0.35f;
    private static final int BLINKING_INTERVAL_MS = 1000;
    private static final int CHARGING_ANIMATION_FRAME_MS = 16;
    private static final int CHARGING_ANIMATION_WIRED_MS = 900;
    private static final int CHARGING_ANIMATION_WIRELESS_MS = 1400;
    private static final int CHARGING_ANIMATION_DOCK_MS = 1100;
    private static final int CHARGING_ANIMATION_DIRECT_MS = 700;

    private final Context mContext;
    private final AccessibilityManager mAccessibilityManager;
    private final int mHeight;
    private final int mAdditionalWidth;
    private final int mIconGap;
    private final int mBaseFillColor;
    private final int mFixedLowBatteryColor;
    private final float mCornerRadius;
    private final float mFontSize;
    private final float mRoundedFontSize;
    private final boolean mEnableBaselineAdjustment;

    private final Paint mFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mFillBackgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mMaskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mPercentPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGlyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Handler mMainHandler = new Handler(Looper.getMainLooper());

    private SamsungBatteryState mBatteryState = new SamsungBatteryState();
    private boolean mShowPercentSetting = true;
    private boolean mPowerSaveEnabled;
    private boolean mBatteryDefenderEnabled;
    private boolean mIncompatibleCharging;
    private boolean mUseGrayTone;
    private boolean mBlinkingNeeded;
    private boolean mDrawBlinkFrame = true;
    private int mGrayToneColor = Color.WHITE;
    private int mFillColor;
    private int mBackgroundLightColor;
    private int mBackgroundDarkColor;
    private int mOuterLightColor;
    private int mOuterDarkColor;
    private int mTextColor;
    private float mDarkIntensity;
    private int mIntrinsicWidth;
    private int mIntrinsicHeight;
    private float mTextMeasuredWidth;
    private long mChargingAnimationStartMs = -1L;
    private int mChargingAnimationDurationMs = CHARGING_ANIMATION_WIRED_MS;
    private int mAnimatedChargingLevel = -1;

    public SamsungBatteryMeterDrawable(Context context) {
        mContext = context;
        mAccessibilityManager = AccessibilityManager.getInstance(context);

        Resources res = context.getResources();
        mHeight = res.getDimensionPixelSize(R.dimen.samsung_status_bar_battery_icon_height);
        mAdditionalWidth =
                res.getDimensionPixelSize(R.dimen.samsung_status_bar_battery_icon_additional_width);
        mIconGap = res.getDimensionPixelSize(R.dimen.samsung_status_bar_battery_icon_gap);
        mCornerRadius = mHeight * 0.5f;
        mFontSize = mHeight * 0.78f;
        mRoundedFontSize = Math.round(mFontSize);
        mEnableBaselineAdjustment = res.getBoolean(R.bool.config_enableBatteryBaseLineAdjustment);

        mBaseFillColor = res.getColor(R.color.status_bar_battery_frame_light_color, null);
        mFixedLowBatteryColor = res.getColor(R.color.status_bar_battery_fixed_level_color, null);
        mFillColor = mBaseFillColor;
        mBackgroundLightColor =
                res.getColor(R.color.status_bar_battery_level_background_light_color, null);
        mBackgroundDarkColor =
                res.getColor(R.color.status_bar_battery_level_background_dark_color, null);
        mOuterLightColor =
                res.getColor(R.color.status_bar_battery_level_outer_light_color, null);
        mOuterDarkColor =
                res.getColor(R.color.status_bar_battery_level_outer_dark_color, null);
        mTextColor = Color.WHITE;

        mFillPaint.setStyle(Paint.Style.FILL);
        mFillBackgroundPaint.setStyle(Paint.Style.FILL);
        mOuterPaint.setStyle(Paint.Style.FILL);
        mMaskPaint.setColor(Color.WHITE);
        mPercentPaint.setTextAlign(Paint.Align.CENTER);
        mPercentPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        mPercentPaint.setTextSize(mEnableBaselineAdjustment ? mRoundedFontSize : mFontSize);
        mPercentPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
        mGlyphPaint.setFilterBitmap(true);
        mGlyphPaint.setAntiAlias(true);

        resizeDrawable();
        updatePaintColors();
    }

    public void setDarkIntensity(float darkIntensity) {
        if (mDarkIntensity == darkIntensity) {
            return;
        }
        mDarkIntensity = darkIntensity;
        updatePaintColors();
        invalidateSoon();
    }

    public void setShowPercentSetting(boolean showPercent) {
        if (mShowPercentSetting == showPercent) {
            return;
        }
        mShowPercentSetting = showPercent;
        resizeDrawable();
        invalidateSoon();
    }

    public void setPowerSaveEnabled(boolean powerSaveEnabled) {
        if (mPowerSaveEnabled == powerSaveEnabled) {
            return;
        }
        mPowerSaveEnabled = powerSaveEnabled;
        invalidateSoon();
    }

    public void setBatteryDefenderEnabled(boolean batteryDefenderEnabled) {
        if (mBatteryDefenderEnabled == batteryDefenderEnabled) {
            return;
        }
        mBatteryDefenderEnabled = batteryDefenderEnabled;
        invalidateSoon();
    }

    public void setIncompatibleCharging(boolean incompatibleCharging) {
        if (mIncompatibleCharging == incompatibleCharging) {
            return;
        }
        mIncompatibleCharging = incompatibleCharging;
        invalidateSoon();
    }

    public void setColors(int fillColor, int backgroundColor, int textColor, boolean useGrayTone) {
        mFillColor = fillColor;
        mBackgroundLightColor = backgroundColor;
        mBackgroundDarkColor = backgroundColor;
        mOuterLightColor = backgroundColor;
        mOuterDarkColor = backgroundColor;
        mTextColor = textColor;
        mUseGrayTone = useGrayTone;
        mGrayToneColor = textColor;
        updatePaintColors();
        invalidateSoon();
    }

    public void onBatteryLevelChanged(@NonNull SamsungBatteryState batteryState) {
        final boolean shouldStartChargingAnimation =
                shouldStartChargingAnimation(mBatteryState, batteryState);
        if (statesEqual(mBatteryState, batteryState)) {
            return;
        }
        mBatteryState = batteryState;
        if (shouldStartChargingAnimation) {
            startChargingAnimation(batteryState);
        }
        resizeDrawable();
        invalidateSoon();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        updateBlinkState();
        if (mBlinkingNeeded && !mDrawBlinkFrame) {
            scheduleBlinkFrame();
            return;
        }

        final int level = getDisplayedLevel();
        if (level < 0) {
            return;
        }

        final boolean showWarningText = level <= 4 && !shouldDrawOverlayGlyph();
        final float chargingAnimationProgress = getChargingAnimationProgress();
        final Bitmap bitmap =
                Bitmap.createBitmap(mIntrinsicWidth, mIntrinsicHeight, Bitmap.Config.ARGB_8888);
        final Canvas workCanvas = new Canvas(bitmap);

        drawBatteryBody(workCanvas, level, showWarningText, chargingAnimationProgress);
        if (mShowPercentSetting) {
            drawPercent(workCanvas, level);
        }
        if (shouldDrawOverlayGlyph() || showWarningText) {
            drawOverlayGlyph(workCanvas, showWarningText, chargingAnimationProgress);
        }

        canvas.drawBitmap(bitmap, 0f, 0f, null);
        bitmap.recycle();
        scheduleAnimationFrameIfNeeded(chargingAnimationProgress);
    }

    @Override
    public void setAlpha(int alpha) {}

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {}

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public int getIntrinsicWidth() {
        return mIntrinsicWidth;
    }

    @Override
    public int getIntrinsicHeight() {
        return mIntrinsicHeight;
    }

    public int getBatteryWidthResId() {
        if (!mShowPercentSetting) {
            return R.dimen.samsung_status_bar_battery_icon_width;
        }

        final int level = getDisplayedLevel();
        if (!shouldDrawOverlayGlyph()) {
            return level == 100
                    ? R.dimen.samsung_status_bar_battery_icon_max_width
                    : R.dimen.samsung_status_bar_battery_icon_width;
        }

        if (level == 100) {
            return R.dimen.samsung_status_bar_battery_icon_max_width_extended;
        }

        return level < 10
                        || level >= 100
                ? R.dimen.samsung_status_bar_battery_icon_width
                : R.dimen.samsung_status_bar_battery_icon_width_extended;
    }

    private void drawBatteryBody(
            Canvas canvas, int level, boolean showWarningText, float chargingAnimationProgress) {
        final float width = mIntrinsicWidth;
        final float height = mIntrinsicHeight;
        final float radius = mCornerRadius;

        if (mShowPercentSetting || showWarningText) {
            canvas.drawRoundRect(0f, 0f, width, height, radius, radius, mFillBackgroundPaint);
        } else {
            canvas.drawRoundRect(0f, 0f, width, height, radius, radius, mOuterPaint);
        }

        final int fillWidth = getFillWidth(level, chargingAnimationProgress);
        // Always clip drawLevelRect to the pill boundary so the fill corners don't bleed
        // outside the rounded shape. For percent-off mode, inset by 1dp to preserve the
        // visible outer stroke; for percent-on mode, clip flush to the pill edge.
        final Path clip = new Path();
        if (!mShowPercentSetting && !showWarningText) {
            final float inset = Math.max(1f, mContext.getResources().getDisplayMetrics().density);
            clip.addRoundRect(
                    inset,
                    inset,
                    width - inset,
                    height - inset,
                    radius,
                    radius,
                    Path.Direction.CW);
        } else {
            clip.addRoundRect(0f, 0f, width, height, radius, radius, Path.Direction.CW);
        }
        canvas.save();
        canvas.clipPath(clip);
        drawLevelRect(canvas, fillWidth, height, level);
        canvas.restore();
    }

    private void drawLevelRect(Canvas canvas, int fillWidth, float height, int level) {
        final Paint fillPaint = mFillPaint;
        if (mUseGrayTone && (level <= 4 || level >= 16)) {
            fillPaint.setColor(mGrayToneColor);
        } else if (level > 4 && level < 16 && !mBatteryState.charging) {
            fillPaint.setColor(mFixedLowBatteryColor);
        } else {
            fillPaint.setColor(getColorForLevel(level));
        }

        if (isRtl()) {
            canvas.drawRect(mIntrinsicWidth - fillWidth, 0f, mIntrinsicWidth, height, fillPaint);
        } else {
            canvas.drawRect(0f, 0f, fillWidth, height, fillPaint);
        }
    }

    private void drawPercent(Canvas canvas, int level) {
        final String text = NumberFormat.getIntegerInstance(Locale.getDefault()).format(level);
        final Rect textBounds = new Rect();
        mPercentPaint.getTextBounds(text, 0, text.length(), textBounds);
        mTextMeasuredWidth = mPercentPaint.measureText(text);

        final float baseline;
        if (mEnableBaselineAdjustment) {
            baseline = (mIntrinsicHeight / 2f) + (textBounds.height() / 2f);
        } else {
            baseline = (mIntrinsicHeight / 2f) + (textBounds.height() / 2f) - textBounds.bottom;
        }

        final float textCenterX;
        if (!shouldDrawOverlayGlyph()) {
            textCenterX = mIntrinsicWidth / 2f;
        } else if (isRtl()) {
            final int iconWidth =
                    mContext.getResources()
                            .getDimensionPixelSize(R.dimen.drawable_icon_width_battery_percent_on);
            textCenterX = (mIntrinsicWidth - iconWidth) / 2f;
        } else {
            textCenterX =
                    (mIntrinsicWidth / 2f)
                            + mAdditionalWidth
                            + mIconGap
                            + (textBounds.left / 2f);
        }

        final boolean highContrast = mAccessibilityManager.isHighContrastTextEnabled();
        if (highContrast) {
            android.view.ThreadedRenderer.setHighContrastText(false);
        }
        canvas.drawText(text, textCenterX, baseline, mPercentPaint);
        if (highContrast) {
            android.view.ThreadedRenderer.setHighContrastText(true);
        }
    }

    private void drawOverlayGlyph(
            Canvas canvas, boolean showWarningText, float chargingAnimationProgress) {
        final int resId;
        if (mIncompatibleCharging) {
            resId =
                    mShowPercentSetting
                            ? R.drawable.stat_sys_battery_charging_error
                            : R.drawable.stat_sys_battery_charging_error_percentage_off;
        } else if (mBatteryDefenderEnabled) {
            resId =
                    mShowPercentSetting
                            ? R.drawable.stat_sys_battery_protection
                            : R.drawable.stat_sys_battery_protection_percentage_off;
        } else if (mBatteryState.chargingType == SamsungBatteryState.CHARGING_TYPE_WIRELESS
                || mBatteryState.chargingType == SamsungBatteryState.CHARGING_TYPE_DIRECT) {
            resId = R.drawable.stat_sys_battery_charging_vi;
        } else if (mBatteryState.shouldShowChargingIcon()) {
            if (getDisplayedLevel() >= 100) {
                return; // hide bolt when battery is full
            }
            resId =
                    mShowPercentSetting
                            ? R.drawable.stat_sys_battery_charging
                            : R.drawable.stat_sys_battery_charging_percentage_off;
        } else if (showWarningText) {
            resId =
                    mShowPercentSetting
                            ? R.drawable.stat_sys_battery_warning
                            : R.drawable.stat_sys_battery_warning_percentage_off;
        } else {
            resId =
                    mShowPercentSetting
                            ? R.drawable.stat_sys_power_saving_mode
                            : R.drawable.stat_sys_power_saving_mode_percentage_off;
        }

        final Drawable drawable = mContext.getDrawable(resId);
        if (!(drawable instanceof VectorDrawable) && drawable == null) {
            return;
        }
        if (drawable == null) {
            return;
        }

        drawable.setTint(showWarningText ? mFixedLowBatteryColor : mTextColor);
        final Rect iconBounds = getChargingIconBounds();
        final float scale = getChargingGlyphScale(chargingAnimationProgress);
        final int saveCount = canvas.save();
        if (scale != 1f) {
            canvas.scale(scale, scale, iconBounds.exactCenterX(), iconBounds.exactCenterY());
        }
        final int alpha =
                Math.round(
                        255
                                * (mBatteryState.shouldShowChargingIcon()
                                                ? getChargingGlyphAlpha(chargingAnimationProgress)
                                                : 1f));
        drawable.setAlpha(alpha);
        drawable.setBounds(iconBounds);
        drawable.draw(canvas);
        canvas.restoreToCount(saveCount);
    }

    private Rect getChargingIconBounds() {
        final Resources res = mContext.getResources();
        final int widthRes =
                mShowPercentSetting
                        ? R.dimen.drawable_icon_width_battery_percent_on
                        : R.dimen.drawable_icon_width_battery_percent_off;
        final int heightRes =
                mShowPercentSetting
                        ? R.dimen.drawable_icon_height_battery_percent_on
                        : R.dimen.drawable_icon_height_battery_percent_off;
        final int glyphWidth = res.getDimensionPixelSize(widthRes);
        final int glyphHeight = res.getDimensionPixelSize(heightRes);

        int left;
        if (!mShowPercentSetting) {
            left = (mIntrinsicWidth - glyphWidth) / 2;
        } else if (isRtl()) {
            left =
                    (((mIntrinsicWidth - glyphWidth) + Math.round(mTextMeasuredWidth)) + mIconGap
                                    + mAdditionalWidth)
                            / 2;
        } else {
            left =
                    ((((mIntrinsicWidth - glyphWidth) - mIconGap) - mAdditionalWidth)
                                    - Math.round(mTextMeasuredWidth))
                            / 2;
        }
        final int top =
                mEnableBaselineAdjustment
                        ? Math.round((mIntrinsicHeight - glyphHeight) / 2f)
                        : (mIntrinsicHeight - glyphHeight) / 2;
        return new Rect(left, top, left + glyphWidth, top + glyphHeight);
    }

    private int getColorForLevel(int level) {
        if (mBatteryState.pluggedIn && mBatteryState.charging) {
            return mFillColor;
        }
        if (level <= 15) {
            return mFixedLowBatteryColor;
        }
        return mFillColor;
    }

    private int getDisplayedLevel() {
        if (mBatteryState.level < 0) {
            return -1;
        }
        return mBatteryState.isDirectPowerMode ? 100 : mBatteryState.level;
    }

    private int getFillWidth(int level, float chargingAnimationProgress) {
        if (isChargingAnimationActive()) {
            int animatedLevel =
                    Math.round(
                            mAnimatedChargingLevel
                                    + ((level - mAnimatedChargingLevel) * chargingAnimationProgress));
            level = Math.max(0, Math.min(100, animatedLevel));
        }
        if (level >= 96) {
            return mIntrinsicWidth;
        }
        if (level <= 4) {
            return 0;
        }
        return Math.round(mIntrinsicWidth * (level / 100f));
    }

    private boolean shouldDrawOverlayGlyph() {
        if (mBatteryDefenderEnabled) {
            return true;
        }
        if (mIncompatibleCharging) {
            return true;
        }
        if (mBatteryState.shouldShowChargingIcon()) {
            return true;
        }
        return mPowerSaveEnabled && getDisplayedLevel() > 4;
    }

    private void resizeDrawable() {
        mIntrinsicWidth = mContext.getResources().getDimensionPixelSize(getBatteryWidthResId());
        mIntrinsicHeight = mHeight;
        setBounds(0, 0, mIntrinsicWidth, mIntrinsicHeight);
    }

    private void updatePaintColors() {
        final int backgroundColor =
                colorForDarkIntensity(mBackgroundLightColor, mBackgroundDarkColor, mDarkIntensity);
        final int outerColor =
                colorForDarkIntensity(mOuterLightColor, mOuterDarkColor, mDarkIntensity);
        mFillBackgroundPaint.setColor(backgroundColor);
        mOuterPaint.setColor(outerColor);
        mMaskPaint.setColor(Color.WHITE);
    }

    private void invalidateSoon() {
        mMainHandler.removeCallbacks(mInvalidateRunnable);
        mMainHandler.post(mInvalidateRunnable);
    }

    private void updateBlinkState() {
        final boolean shouldBlink =
                !mBatteryState.isDirectPowerMode
                        && mBatteryState.batteryStatus == android.os.BatteryManager.BATTERY_STATUS_NOT_CHARGING
                        && (mBatteryState.batteryHealth == android.os.BatteryManager.BATTERY_HEALTH_OVERHEAT
                                || mBatteryState.batteryHealth
                                        == android.os.BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE
                                || mBatteryState.batteryHealth
                                        == SamsungBatteryState.BATTERY_HEALTH_OVERHEAT_LIMIT
                                || mBatteryState.batteryHealth == 6);
        if (!shouldBlink) {
            mBlinkingNeeded = false;
            mDrawBlinkFrame = true;
            mMainHandler.removeCallbacks(mBlinkRunnable);
            return;
        }
        mBlinkingNeeded = true;
    }

    private void scheduleBlinkFrame() {
        if (!mBlinkingNeeded) {
            return;
        }
        mMainHandler.removeCallbacks(mBlinkRunnable);
        mMainHandler.postDelayed(mBlinkRunnable, BLINKING_INTERVAL_MS);
    }

    private void startChargingAnimation(SamsungBatteryState batteryState) {
        mChargingAnimationStartMs = android.os.SystemClock.uptimeMillis();
        switch (batteryState.chargingType) {
            case SamsungBatteryState.CHARGING_TYPE_WIRELESS:
                mChargingAnimationDurationMs = CHARGING_ANIMATION_WIRELESS_MS;
                mAnimatedChargingLevel = 0;
                break;
            case SamsungBatteryState.CHARGING_TYPE_DOCK:
                mChargingAnimationDurationMs = CHARGING_ANIMATION_DOCK_MS;
                mAnimatedChargingLevel = Math.max(0, batteryState.level - 35);
                break;
            case SamsungBatteryState.CHARGING_TYPE_DIRECT:
                mChargingAnimationDurationMs = CHARGING_ANIMATION_DIRECT_MS;
                mAnimatedChargingLevel = 0;
                break;
            default:
                mChargingAnimationDurationMs = CHARGING_ANIMATION_WIRED_MS;
                mAnimatedChargingLevel = Math.max(0, batteryState.level - 20);
                break;
        }
    }

    private boolean shouldStartChargingAnimation(
            SamsungBatteryState previousState, SamsungBatteryState nextState) {
        return (!previousState.shouldShowChargingIcon() && nextState.shouldShowChargingIcon())
                || (previousState.shouldShowChargingIcon()
                        && nextState.shouldShowChargingIcon()
                        && previousState.chargingType != nextState.chargingType);
    }

    private boolean isChargingAnimationActive() {
        return mChargingAnimationStartMs >= 0 && getChargingAnimationProgress() < 1f;
    }

    private float getChargingAnimationProgress() {
        if (mChargingAnimationStartMs < 0) {
            return 1f;
        }
        long elapsed = android.os.SystemClock.uptimeMillis() - mChargingAnimationStartMs;
        if (elapsed >= mChargingAnimationDurationMs) {
            mChargingAnimationStartMs = -1L;
            return 1f;
        }
        return elapsed / (float) mChargingAnimationDurationMs;
    }

    private float getChargingGlyphScale(float progress) {
        if (!isChargingAnimationActive()) {
            return 1f;
        }
        float amplitude =
                mBatteryState.chargingType == SamsungBatteryState.CHARGING_TYPE_WIRELESS ? 0.16f : 0.10f;
        return 1f + (float) Math.sin(progress * Math.PI) * amplitude;
    }

    private float getChargingGlyphAlpha(float progress) {
        if (!isChargingAnimationActive()) {
            return 1f;
        }
        float floor =
                mBatteryState.chargingType == SamsungBatteryState.CHARGING_TYPE_DIRECT ? 0.75f : 0.55f;
        return floor + ((1f - floor) * progress);
    }

    private void scheduleAnimationFrameIfNeeded(float progress) {
        if (!mBlinkingNeeded && progress >= 1f) {
            return;
        }
        mMainHandler.removeCallbacks(mInvalidateRunnable);
        mMainHandler.postDelayed(mInvalidateRunnable, CHARGING_ANIMATION_FRAME_MS);
    }

    private boolean isRtl() {
        return mContext.getResources().getConfiguration().getLayoutDirection() == 1;
    }

    private static int colorForDarkIntensity(int lightColor, int darkColor, float intensity) {
        return (int)
                ArgbEvaluator.getInstance()
                        .evaluate(intensity, Integer.valueOf(lightColor), Integer.valueOf(darkColor));
    }

    private static boolean statesEqual(SamsungBatteryState first, SamsungBatteryState second) {
        return first.level == second.level
                && first.pluggedIn == second.pluggedIn
                && first.charging == second.charging
                && first.batteryStatus == second.batteryStatus
                && first.batteryHealth == second.batteryHealth
                && first.batteryOnline == second.batteryOnline
                && first.isDirectPowerMode == second.isDirectPowerMode
                && first.miscEvent == second.miscEvent
                && first.chargingType == second.chargingType;
    }

    private final Runnable mInvalidateRunnable = this::invalidateSelf;
    private final Runnable mBlinkRunnable =
            () -> {
                if (!mBlinkingNeeded) {
                    mDrawBlinkFrame = true;
                    return;
                }
                mDrawBlinkFrame = !mDrawBlinkFrame;
                invalidateSelf();
                scheduleBlinkFrame();
            };
}
