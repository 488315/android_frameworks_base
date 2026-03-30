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

package com.google.android.systemui.assist;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.util.ArraySet;
import android.util.Property;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.Nullable;

import com.android.systemui.Dependency;
import com.android.systemui.LauncherProxyService;
import com.android.systemui.navigationbar.views.buttons.ButtonInterface;
import com.android.systemui.navigationbar.views.buttons.KeyButtonView;
import com.android.systemui.res.R;
import com.google.android.systemui.elmyra.feedback.FeedbackEffect;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.ArrayList;

/** Google OPA navigation button animation surface. */
public class OpaLayout extends FrameLayout implements ButtonInterface, FeedbackEffect {

    public final Interpolator HOME_DISAPPEAR_INTERPOLATOR;
    public final ArrayList<View> mAnimatedViews;
    public int mAnimationState;
    public View mBlue;
    public View mBottom;
    public final ArraySet<Animator> mCurrentAnimators;
    public final Runnable mDiamondAnimation;
    public boolean mDiamondAnimationDelayed;
    public final Interpolator mDiamondInterpolator;
    public long mGestureAnimationSetDuration;
    public AnimatorSet mGestureAnimatorSet;
    public AnimatorSet mGestureLineSet;
    public int mGestureState;
    public View mGreen;
    public ImageView mHalo;
    public KeyButtonView mHome;
    public int mHomeDiameter;
    public boolean mIsPressed;
    public boolean mIsVertical;
    public final LauncherProxyService.LauncherProxyListener mLauncherProxyListener;
    public LauncherProxyService mLauncherProxyService;
    public View mLeft;
    public boolean mOpaEnabled;
    public boolean mOpaEnabledNeedsUpdate;
    public View mRed;
    public Resources mResources;
    public final Runnable mRetract;
    public View mRight;
    public long mStartTime;
    public View mTop;
    public int mTouchDownX;
    public int mTouchDownY;
    public ImageView mWhite;
    public ImageView mWhiteCutout;
    public boolean mWindowVisible;
    public View mYellow;

    private final class AnimationListener extends AnimatorListenerAdapter {
        private final int mType;

        AnimationListener(int type) {
            mType = type;
        }

        @Override
        public void onAnimationEnd(Animator animator) {
            if (mType == 0) {
                mCurrentAnimators.clear();
                if (allowAnimations()) {
                    startCollapseAnimation();
                } else {
                    skipToStartingValue();
                }
            } else if (mType == 1) {
                mCurrentAnimators.clear();
                skipToStartingValue();
            } else if (mType == 2) {
                mCurrentAnimators.clear();
                skipToStartingValue();
            }
        }
    }

    public OpaLayout(Context context) {
        this(context, null);
    }

    public OpaLayout(Context context, @Nullable android.util.AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public OpaLayout(Context context, @Nullable android.util.AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public OpaLayout(Context context, @Nullable android.util.AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        HOME_DISAPPEAR_INTERPOLATOR = new PathInterpolator(0.65f, 0.0f, 1.0f, 1.0f);
        mDiamondInterpolator = new PathInterpolator(0.2f, 0.0f, 0.2f, 1.0f);
        mCurrentAnimators = new ArraySet<>();
        mAnimatedViews = new ArrayList<>();
        mAnimationState = 0;
        mGestureState = 0;
        mRetract = this::startRetractAnimation;
        mLauncherProxyListener = new LauncherProxyService.LauncherProxyListener() {
            @Override
            public void onConnectionChanged(boolean isConnected) {
                updateOpaLayout();
            }
        };
        mDiamondAnimation = this::startDiamondAnimation;
    }

    public static Animator getLongestAnim(ArraySet<Animator> animators) {
        long longest = Long.MIN_VALUE;
        Animator result = null;
        for (int i = animators.size() - 1; i >= 0; i--) {
            Animator animator = animators.valueAt(i);
            if (animator.getTotalDuration() > longest) {
                longest = animator.getTotalDuration();
                result = animator;
            }
        }
        return result;
    }

    public static Animator getPropertyAnimator(View view, Property property, float value,
            int duration, Interpolator interpolator) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, property, value);
        animator.setDuration(duration);
        animator.setInterpolator(interpolator);
        return animator;
    }

    @Override
    public void abortCurrentGesture() {
        mHome.abortCurrentGesture();
        mIsPressed = false;
        mDiamondAnimationDelayed = false;
        removeCallbacks(mDiamondAnimation);
        cancelCurrentAnimation("retract");
    }

    public boolean allowAnimations() {
        return isAttachedToWindow() && mWindowVisible;
    }

    public void cancelCurrentAnimation(String reason) {
        if (!mCurrentAnimators.isEmpty()) {
            for (int i = mCurrentAnimators.size() - 1; i >= 0; i--) {
                Animator animator = mCurrentAnimators.valueAt(i);
                animator.removeAllListeners();
                animator.cancel();
            }
            mCurrentAnimators.clear();
            mAnimationState = 0;
        }
        if (mGestureAnimatorSet != null) {
            mGestureAnimatorSet.cancel();
            mGestureState = 0;
        }
    }

    public void endCurrentAnimation(String reason) {
        if (!mCurrentAnimators.isEmpty()) {
            for (int i = mCurrentAnimators.size() - 1; i >= 0; i--) {
                Animator animator = mCurrentAnimators.valueAt(i);
                animator.removeAllListeners();
                animator.end();
            }
            mCurrentAnimators.clear();
        }
        mAnimationState = 0;
    }

    public boolean getOpaEnabled() {
        if (mOpaEnabledNeedsUpdate) {
            AssistManagerGoogle manager = Dependency.get(AssistManagerGoogle.class);
            if (manager != null && manager.mOpaEnabledReceiver != null) {
                manager.mOpaEnabledReceiver.dispatchOpaEnabledState(getContext());
            }
            mOpaEnabledNeedsUpdate = false;
        }
        return mOpaEnabled;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (mLauncherProxyService != null) {
            mLauncherProxyService.addCallback(mLauncherProxyListener);
        }
        mOpaEnabledNeedsUpdate = true;
        post(mDiamondAnimation);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (mLauncherProxyService != null) {
            mLauncherProxyService.removeCallback(mLauncherProxyListener);
        }
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mResources = getResources();
        mBlue = findViewById(R.id.blue);
        mRed = findViewById(R.id.red);
        mYellow = findViewById(R.id.yellow);
        mGreen = findViewById(R.id.green);
        mWhite = findViewById(R.id.white);
        mWhiteCutout = findViewById(R.id.white_cutout);
        mHalo = findViewById(R.id.halo);
        mHome = findViewById(R.id.home_button);
        mAnimatedViews.add(mBlue);
        mAnimatedViews.add(mRed);
        mAnimatedViews.add(mYellow);
        mAnimatedViews.add(mGreen);
        mAnimatedViews.add(mWhite);
        mAnimatedViews.add(mWhiteCutout);
        mAnimatedViews.add(mHalo);
        mLauncherProxyService = Dependency.get(LauncherProxyService.class);
        updateOpaLayout();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        if (!getOpaEnabled() || !android.animation.ValueAnimator.areAnimatorsEnabled()
                || mGestureState != 0) {
            return false;
        }
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                mTouchDownX = (int) event.getRawX();
                mTouchDownY = (int) event.getRawY();
                mIsPressed = true;
                mStartTime = android.os.SystemClock.elapsedRealtime();
                removeCallbacks(mRetract);
                removeCallbacks(mDiamondAnimation);
                mDiamondAnimationDelayed = false;
                startDiamondAnimation();
                break;
            case MotionEvent.ACTION_MOVE:
                float slop = ViewConfiguration.get(getContext()).getScaledTouchSlop() * 3f;
                if (Math.abs(event.getRawX() - mTouchDownX) > slop
                        || Math.abs(event.getRawY() - mTouchDownY) > slop) {
                    abortCurrentGesture();
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (mIsPressed) {
                    mRetract.run();
                }
                mIsPressed = false;
                break;
            default:
                break;
        }
        return false;
    }

    @Override
    public void onProgress(float progress, int stage) {
        if (mGestureState == 2 || !allowAnimations()) {
            return;
        }
        if (mAnimationState == 2) {
            endCurrentAnimation("progress=" + progress);
        }
        if (progress == 0f) {
            skipToStartingValue();
            mGestureState = 0;
            return;
        }
        if (mGestureAnimatorSet == null) {
            mGestureLineSet = new AnimatorSet();
            ArraySet<Animator> animators = new ArraySet<>();
            animators.add(getPropertyAnimator(mRed, View.ALPHA, 1f, 100,
                    OpaUtils.INTERPOLATOR_40_OUT));
            animators.add(getPropertyAnimator(mBlue, View.ALPHA, 1f, 100,
                    OpaUtils.INTERPOLATOR_40_OUT));
            animators.add(getPropertyAnimator(mYellow, View.ALPHA, 1f, 100,
                    OpaUtils.INTERPOLATOR_40_OUT));
            animators.add(getPropertyAnimator(mGreen, View.ALPHA, 1f, 100,
                    OpaUtils.INTERPOLATOR_40_OUT));
            mGestureAnimationSetDuration = 100L;
            mGestureAnimatorSet = mGestureLineSet;
        }
        mGestureState = 1;
        mRed.setAlpha(progress);
        mBlue.setAlpha(progress);
        mYellow.setAlpha(progress);
        mGreen.setAlpha(progress);
    }

    @Override
    public void onRelease() {
        if (mAnimationState == 0 && mGestureState == 1) {
            if (mGestureAnimatorSet != null) {
                mGestureAnimatorSet.cancel();
            }
            mGestureState = 0;
            startRetractAnimation();
        }
    }

    @Override
    public void onResolve(DetectionProperties detectionProperties) {
        if (mAnimationState != 0) {
            return;
        }
        if (mGestureState == 1 && mGestureAnimatorSet != null && !mGestureAnimatorSet.isStarted()) {
            mGestureAnimatorSet.start();
            mGestureState = 2;
        } else {
            skipToStartingValue();
        }
    }

    @Override
    public void setAccessibilityDelegate(View.AccessibilityDelegate delegate) {
        super.setAccessibilityDelegate(delegate);
        if (mHome != null) {
            mHome.setAccessibilityDelegate(delegate);
        }
    }

    @Override
    public void setDarkIntensity(float intensity) {
        if (mWhite != null) {
            mWhite.setAlpha(intensity);
        }
        if (mHalo != null) {
            mHalo.setAlpha(intensity);
        }
        if (mHome != null) {
            mHome.setDarkIntensity(intensity);
        }
    }

    @Override
    public void setDelayTouchFeedback(boolean shouldDelay) {
        mDiamondAnimationDelayed = shouldDelay;
    }

    @Override
    public void setImageDrawable(@Nullable Drawable drawable) {
        if (mWhite != null) mWhite.setImageDrawable(drawable);
        if (mWhiteCutout != null) mWhiteCutout.setImageDrawable(drawable);
    }

    @Override
    public void setOnLongClickListener(@Nullable OnLongClickListener listener) {
        if (mHome != null) {
            mHome.setLongClickable(listener != null);
            mHome.setOnLongClickListener(listener);
        }
    }

    @Override
    public void setOnTouchListener(@Nullable OnTouchListener listener) {
        if (mHome != null) {
            mHome.setOnTouchListener(listener);
        }
    }

    @Override
    public void setVertical(boolean vertical) {
        mIsVertical = vertical;
        if (vertical) {
            mTop = mGreen;
            mBottom = mBlue;
            mRight = mYellow;
            mLeft = mRed;
        } else {
            mTop = mRed;
            mBottom = mYellow;
            mLeft = mBlue;
            mRight = mGreen;
        }
    }

    public void skipToStartingValue() {
        for (int i = 0; i < mAnimatedViews.size(); i++) {
            View view = mAnimatedViews.get(i);
            if (view != null) {
                view.setScaleX(1f);
                view.setScaleY(1f);
                view.setTranslationX(0f);
                view.setTranslationY(0f);
                view.setAlpha(0f);
            }
        }
        if (mHalo != null) mHalo.setAlpha(1f);
        if (mWhite != null) mWhite.setAlpha(1f);
        if (mWhiteCutout != null) mWhiteCutout.setAlpha(1f);
        mAnimationState = 0;
        mGestureState = 0;
    }

    public void startDiamondAnimation() {
        if (!allowAnimations()) {
            skipToStartingValue();
            return;
        }
        mAnimationState = 1;
        for (int i = 0; i < mAnimatedViews.size(); i++) {
            View view = mAnimatedViews.get(i);
            if (view != null) {
                view.setAlpha(1f);
            }
        }
    }

    public void startCollapseAnimation() {
        if (!allowAnimations()) {
            skipToStartingValue();
            return;
        }
        mAnimationState = 2;
        skipToStartingValue();
    }

    public void startRetractAnimation() {
        if (!allowAnimations()) {
            skipToStartingValue();
            return;
        }
        mAnimationState = 0;
        skipToStartingValue();
    }

    public void updateOpaLayout() {
        if (mLauncherProxyService == null || mHalo == null) {
            return;
        }
        boolean showSwipeUpUi = mLauncherProxyService.shouldShowSwipeUpUI();
        boolean showOpa = mOpaEnabled && !showSwipeUpUi;
        mHalo.setVisibility(showOpa ? VISIBLE : INVISIBLE);
        int size = showOpa || showSwipeUpUi ? -1 : mHomeDiameter;
        FrameLayout.LayoutParams layoutParams = (FrameLayout.LayoutParams) mHalo.getLayoutParams();
        if (layoutParams != null) {
            layoutParams.width = size;
            layoutParams.height = size;
            mWhite.setLayoutParams(layoutParams);
            mWhiteCutout.setLayoutParams(layoutParams);
        }
    }
}
