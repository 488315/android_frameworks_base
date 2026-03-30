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

package com.google.android.systemui.assist.uihints;

import android.annotation.Nullable;
import android.content.Context;
import android.graphics.Point;
import android.graphics.Rect;
import android.graphics.Region;
import android.metrics.LogMaker;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;
import android.util.MathUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.ViewTreeObserver.InternalInsetsInfo;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;

import com.android.internal.logging.MetricsLogger;
import com.android.systemui.assist.AssistLogger;
import com.android.systemui.assist.AssistManager;
import com.android.systemui.assist.AssistantSessionEvent;
import com.android.systemui.dagger.SysUISingleton;
import com.android.systemui.plugins.statusbar.StatusBarStateController;
import com.android.systemui.res.R;
import com.android.systemui.topwindoweffects.data.repository.SqueezeEffectRepositoryImpl;

import dagger.Lazy;

import java.util.Locale;

import javax.inject.Inject;

/** Primary NGA overlay UiController. */
@SysUISingleton
public final class NgaUiController implements AssistManager.UiController,
        ViewTreeObserver.OnComputeInternalInsetsListener,
        StatusBarStateController.StateListener {
    public static final boolean VERBOSE;
    public static final PathInterpolator mProgressInterpolator;

    public AssistLogger mAssistLogger;
    public Lazy<AssistManager> mAssistManager;
    public long mColorMonitoringStart;
    public Context mContext;
    public FlingVelocityWrapper mFlingVelocity;
    public boolean mHasDarkBackground;
    public SqueezeEffectRepositoryImpl mInvocationEffectGestureController;
    public boolean mInvocationInProgress;
    public AssistantInvocationLightsView mInvocationLightsView;
    public boolean mIsMonitoringColor;
    public long mLastInvocationStartTime;
    public LightnessProvider mLightnessProvider;
    public NavBarFadeController mNavBarFadeController;
    public PromptView mPromptView;
    public ScrimController mScrimController;
    public boolean mShouldKeepWakeLock;
    public boolean mShowingAssistUi;
    public Handler mUiHandler;
    public OverlayUiHost mUiHost;
    public PowerManager.WakeLock mWakeLock;

    static {
        String buildType = android.os.Build.TYPE;
        Locale locale = Locale.ROOT;
        VERBOSE = buildType.toLowerCase(locale).contains("debug")
                || buildType.toLowerCase(locale).equals("eng");
        mProgressInterpolator = new PathInterpolator(0.83f, 0.0f, 0.84f, 1.0f);
    }

    @Inject
    public NgaUiController(Context context, TouchInsideHandler touchInsideHandler,
            OverlayUiHost uiHost, LightnessProvider lightnessProvider, ScrimController scrimController,
            StatusBarStateController statusBarStateController, Lazy<AssistManager> assistManager,
            FlingVelocityWrapper flingVelocity, NavBarFadeController navBarFadeController,
            AssistLogger assistLogger, SqueezeEffectRepositoryImpl invocationEffectGestureController) {
        mUiHandler = new Handler(Looper.getMainLooper());
        mHasDarkBackground = false;
        mIsMonitoringColor = false;
        mInvocationInProgress = false;
        mShowingAssistUi = false;
        mShouldKeepWakeLock = false;
        mLastInvocationStartTime = 0L;
        mColorMonitoringStart = 0L;
        mContext = context;
        mAssistLogger = assistLogger;
        mUiHost = uiHost;
        mScrimController = scrimController;
        mLightnessProvider = lightnessProvider;
        mAssistManager = assistManager;
        mFlingVelocity = flingVelocity;
        mNavBarFadeController = navBarFadeController;
        mInvocationEffectGestureController = invocationEffectGestureController;
        mWakeLock = ((PowerManager) context.getSystemService(Context.POWER_SERVICE))
                .newWakeLock(805306378, "Assist (NGA)");
        mInvocationLightsView = (AssistantInvocationLightsView) uiHost.mRoot
                .findViewById(R.id.invocation_lights);
        mPromptView = (PromptView) uiHost.mRoot.findViewById(R.id.prompt);
        mInvocationLightsView.mUseNavBarColor = false;
        mInvocationLightsView.mAssistInvocationLights.get(0).setColor(
                mInvocationLightsView.mColorBlue);
        mInvocationLightsView.mAssistInvocationLights.get(1).setColor(
                mInvocationLightsView.mColorRed);
        mInvocationLightsView.mAssistInvocationLights.get(2).setColor(
                mInvocationLightsView.mColorYellow);
        mInvocationLightsView.mAssistInvocationLights.get(3).setColor(
                mInvocationLightsView.mColorGreen);
        if (mHasDarkBackground != mPromptView.mHasDarkBackground) {
            mPromptView.setTextColor(mHasDarkBackground
                    ? mPromptView.mTextColorDark : mPromptView.mTextColorLight);
            mPromptView.mHasDarkBackground = mHasDarkBackground;
        }
        touchInsideHandler.mFallback = this::hide;
        mScrimController.mVisibilityListener = this::refresh;
        mLightnessProvider.mListener = this::onLightnessChanged;
        statusBarStateController.addCallback(this);
        refresh();
    }

    @Override
    public void hide() {
        mInvocationInProgress = false;
        mPromptView.mEnabled = false;
        mPromptView.setVisibility(View.GONE);
        refresh();
    }

    @Override
    public void onGestureCompletion(float velocity) {
        if (isGestureEffectEnabled()) {
            return;
        }
        mFlingVelocity.getClass();
        setProgress(0.0f, 1);
        mInvocationInProgress = false;
        mInvocationLightsView.hide();
        if (mScrimController.mInvocationProgress != 0.0f) {
            mScrimController.mInvocationProgress = 0.0f;
            mScrimController.refresh();
        }
        refresh();
        logInvocationProgressMetrics(1.0f, 1, mInvocationInProgress);
    }

    @Override
    public void onInvocationProgress(int type, float progress) {
        if (type == 1 && isGestureEffectEnabled()) {
            return;
        }
        boolean invocationWasInProgress = mInvocationInProgress;
        if (progress < 1.0f) {
            boolean inProgress = progress > 0.0f;
            mInvocationInProgress = inProgress;
            if (!invocationWasInProgress && inProgress) {
                mLastInvocationStartTime = SystemClock.uptimeMillis();
            }
            if (!mInvocationInProgress) {
                mPromptView.mEnabled = false;
                mPromptView.setVisibility(View.GONE);
            } else if (progress < 0.9f
                    && SystemClock.uptimeMillis() - mLastInvocationStartTime > 200) {
                mPromptView.mEnabled = true;
            }
            setProgress(type == 2 ? 0.95f * progress : mProgressInterpolator.getInterpolation(
                    0.8f * progress), type);
        } else {
            animateInvocationCompletion(type, 0.0f);
        }
        logInvocationProgressMetrics(progress, type, invocationWasInProgress);
    }

    @Override
    public void onDozingChanged(boolean isDozing) {
        if (Looper.myLooper() != mUiHandler.getLooper()) {
            mUiHandler.post(() -> onDozingChanged(isDozing));
            return;
        }
        mScrimController.mIsDozing = isDozing;
        mScrimController.refresh();
        if (isDozing && mShowingAssistUi) {
            com.android.systemui.DejankUtils.whitelistIpcs(this::hide);
        }
    }

    @Override
    public void onComputeInternalInsets(InternalInsetsInfo info) {
        info.setTouchableInsets(InternalInsetsInfo.TOUCHABLE_INSETS_REGION);
        Region touchableRegion = new Region();
        if (mScrimController.mScrimView.getVisibility() == View.VISIBLE) {
            Rect rect = new Rect();
            mScrimController.mScrimView.getHitRect(rect);
            rect.top = rect.bottom - mScrimController.mScrimView.getResources()
                    .getDimensionPixelSize(R.dimen.scrim_touchable_height);
            touchableRegion.set(rect);
        }
        info.touchableRegion.set(touchableRegion);
    }

    public void onLightnessChanged(float lightness) {
        if (mColorMonitoringStart > 0) {
            long elapsedMs = SystemClock.elapsedRealtime() - mColorMonitoringStart;
            if (VERBOSE) {
                Log.d("NgaUiController", "Got lightness update (" + lightness + ") after "
                        + elapsedMs + " ms");
            }
            mColorMonitoringStart = 0L;
        }
        mScrimController.mHaveAccurateLightness = true;
        mScrimController.mMedianLightness = lightness;
        mScrimController.refresh();
        boolean hasDarkBackground = lightness <= 0.4f;
        if (mHasDarkBackground != hasDarkBackground) {
            mHasDarkBackground = hasDarkBackground;
            if (mPromptView.mHasDarkBackground != hasDarkBackground) {
                mPromptView.setTextColor(hasDarkBackground
                        ? mPromptView.mTextColorDark : mPromptView.mTextColorLight);
                mPromptView.mHasDarkBackground = hasDarkBackground;
            }
        }
        refresh();
    }

    public void refresh() {
        boolean shouldShow = mScrimController.mScrimView.getVisibility() == View.VISIBLE
                || mInvocationInProgress;
        if (mIsMonitoringColor != shouldShow) {
            mIsMonitoringColor = shouldShow;
            if (shouldShow) {
                WindowManager windowManager =
                        (WindowManager) mContext.getSystemService(Context.WINDOW_SERVICE);
                Point displaySize = new Point();
                windowManager.getDefaultDisplay().getRealSize(displaySize);
                int bottom = displaySize.y - mContext.getResources().getDimensionPixelSize(
                        R.dimen.transcription_space_bottom_margin)
                        - (int) android.util.TypedValue.applyDimension(
                                android.util.TypedValue.COMPLEX_UNIT_DIP, 20.0f,
                                mContext.getResources().getDisplayMetrics());
                int top = bottom - (int) Math.ceil(160.0f
                        * mContext.getResources().getDisplayMetrics().density);
                Rect samplingArea = new Rect(0, top, displaySize.x, bottom);
                mColorMonitoringStart = SystemClock.elapsedRealtime();
                android.view.SurfaceControl surfaceControl = mScrimController.mScrimView
                        .getViewRootImpl() != null
                        ? mScrimController.mScrimView.getViewRootImpl().getSurfaceControl() : null;
                if (!mLightnessProvider.mIsMonitoringColor) {
                    mLightnessProvider.mIsMonitoringColor = true;
                    android.view.CompositionSamplingListener.register(
                            mLightnessProvider.mColorMonitor, 0, surfaceControl, samplingArea);
                }
            } else {
                if (mLightnessProvider.mIsMonitoringColor) {
                    mLightnessProvider.mIsMonitoringColor = false;
                    android.view.CompositionSamplingListener.unregister(
                            mLightnessProvider.mColorMonitor);
                }
                mScrimController.mHaveAccurateLightness = false;
                mScrimController.refresh();
            }
        }

        if (mShowingAssistUi != shouldShow) {
            mShowingAssistUi = shouldShow;
            if (shouldShow && !mUiHost.mAttached) {
                WindowManager.LayoutParams layoutParams = new WindowManager.LayoutParams(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT,
                        0, 0, 2024, 262952, -3);
                layoutParams.gravity = Gravity.BOTTOM;
                layoutParams.privateFlags = 64;
                layoutParams.setFitInsetsTypes(0);
                layoutParams.setTitle("Assist");
                mUiHost.mLayoutParams = layoutParams;
                mUiHost.mWindowManager.addView(mUiHost.mRoot, layoutParams);
                mUiHost.mAttached = true;
                mUiHost.mRoot.getViewTreeObserver().addOnComputeInternalInsetsListener(this);
            } else if (!shouldShow && mUiHost.mAttached) {
                mUiHost.mRoot.getViewTreeObserver().removeOnComputeInternalInsetsListener(this);
                mUiHost.mWindowManager.removeViewImmediate(mUiHost.mRoot);
                mUiHost.mAttached = false;
            } else if (shouldShow) {
                mUiHost.mRoot.getViewTreeObserver().addOnComputeInternalInsetsListener(this);
            }
        }

        if (mShouldKeepWakeLock != shouldShow) {
            mShouldKeepWakeLock = shouldShow;
            if (shouldShow) {
                mWakeLock.acquire(2000L);
            } else {
                mWakeLock.release();
            }
        }

        mNavBarFadeController.systemVisible = !mInvocationInProgress;
        mNavBarFadeController.update();
    }

    public void refresh$1() {
        refresh();
    }

    public void setProgress(float progress, int type) {
        mInvocationLightsView.onInvocationProgress(progress);
        float constrainedProgress = MathUtils.constrain(progress, 0.0f, 1.0f);
        if (mScrimController.mInvocationProgress != constrainedProgress) {
            mScrimController.mInvocationProgress = constrainedProgress;
            mScrimController.refresh();
        }
        if (progress > 1.0f) {
            return;
        }
        if (progress == 0.0f) {
            mPromptView.setVisibility(View.GONE);
            mPromptView.setAlpha(0.0f);
            mPromptView.setTranslationY(0.0f);
            mPromptView.mLastInvocationType = 0;
            return;
        }
        if (!mPromptView.mEnabled) {
            return;
        }
        if (type == 2) {
            if (mPromptView.mLastInvocationType != type) {
                mPromptView.mLastInvocationType = type;
                mPromptView.setText(mPromptView.mSqueezeString);
                mPromptView.announceForAccessibility(mPromptView.mSqueezeString);
            }
        } else if (type == 1 && mPromptView.mLastInvocationType != type) {
            mPromptView.mLastInvocationType = type;
            mPromptView.setText(mPromptView.mHandleString);
            mPromptView.announceForAccessibility(mPromptView.mHandleString);
        } else if (type != 1 && type != 2) {
            mPromptView.mLastInvocationType = 0;
            mPromptView.setText("");
        }
        mPromptView.setVisibility(View.VISIBLE);
        mPromptView.setTranslationY((-mPromptView.mRiseDistance) * progress);
        if (type != 2 && progress > 0.8f) {
            mPromptView.setAlpha(0.0f);
        } else if (progress > 0.32000002f) {
            mPromptView.setAlpha(1.0f);
        } else {
            mPromptView.setAlpha(mPromptView.mDecelerateInterpolator.getInterpolation(
                    progress / 0.32000002f));
        }
        refresh();
    }

    private void animateInvocationCompletion(int type, float velocity) {
        android.animation.ValueAnimator animator =
                android.animation.ValueAnimator.ofFloat(0.0f, 1.0f);
        animator.setStartDelay(1L);
        animator.setDuration(200L);
        animator.addUpdateListener(animation -> setProgress(
                ((Float) animation.getAnimatedValue()).floatValue(), type));
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                mInvocationInProgress = false;
                mLastInvocationStartTime = 0L;
                hide();
            }
        });
        animator.start();
    }

    private boolean isGestureEffectEnabled() {
        return false;
    }

    private void logInvocationProgressMetrics(float progress, int type,
            boolean invocationWasInProgress) {
        if (progress <= 0.0f || invocationWasInProgress) {
            return;
        }
        mAssistLogger.reportAssistantInvocationEventFromLegacy(type, false, null, null);
        MetricsLogger.action(new LogMaker(1716).setType(4)
                .setSubtype(mAssistManager.get().toLoggingSubType(type)));
    }
}
