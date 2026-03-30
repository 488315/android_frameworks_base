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
import android.content.Context;
import android.content.res.Resources;
import android.util.ArraySet;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

import com.android.systemui.res.R;
import com.google.android.systemui.elmyra.feedback.FeedbackEffect;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.ArrayList;

/** Lock screen variant of the OPA animation view. */
public class LockscreenOpaLayout extends FrameLayout implements FeedbackEffect {

    public final Interpolator INTERPOLATOR_5_100;
    public final ArrayList<View> mAnimatedViews;
    public View mBlue;
    public AnimatorSet mCannedAnimatorSet;
    public final ArraySet<Animator> mCurrentAnimators;
    public AnimatorSet mGestureAnimatorSet;
    public int mGestureState;
    public View mGreen;
    public AnimatorSet mLineAnimatorSet;
    public View mRed;
    public Resources mResources;
    public View mYellow;

    private final class AnimationListener extends AnimatorListenerAdapter {
        private final int mType;
        private final Object mTarget;

        AnimationListener(int type, Object target) {
            mType = type;
            mTarget = target;
        }

        @Override
        public void onAnimationEnd(Animator animator) {
            LockscreenOpaLayout layout = (LockscreenOpaLayout) mTarget;
            switch (mType) {
                case 0:
                    layout.mGestureState = 1;
                    layout.mGestureAnimatorSet = layout.getLineAnimatorSet();
                    layout.mGestureAnimatorSet.setCurrentPlayTime(0L);
                    break;
                case 1:
                    layout.mCurrentAnimators.clear();
                    layout.skipToStartingValue();
                    layout.mGestureState = 0;
                    layout.mGestureAnimatorSet = null;
                    break;
                case 2:
                    layout.mCurrentAnimators.clear();
                    layout.mGestureAnimatorSet = null;
                    layout.mGestureState = 0;
                    layout.skipToStartingValue();
                    break;
                case 3:
                    layout.startRetractAnimation();
                    break;
                default:
                    startCollapseAnimation(layout);
                    break;
            }
        }
    }

    public LockscreenOpaLayout(Context context) {
        this(context, null);
    }

    public LockscreenOpaLayout(Context context, android.util.AttributeSet attrs) {
        super(context, attrs);
        INTERPOLATOR_5_100 = new PathInterpolator(1.0f, 0.0f, 0.95f, 1.0f);
        mGestureState = 0;
        mCurrentAnimators = new ArraySet<>();
        mAnimatedViews = new ArrayList<>();
    }

    public LockscreenOpaLayout(Context context, android.util.AttributeSet attrs, int defStyleAttr) {
        this(context, attrs);
    }

    public LockscreenOpaLayout(Context context, android.util.AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        this(context, attrs);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        mResources = getResources();
        mBlue = findViewById(R.id.blue);
        mRed = findViewById(R.id.red);
        mYellow = findViewById(R.id.yellow);
        mGreen = findViewById(R.id.green);
        mAnimatedViews.add(mBlue);
        mAnimatedViews.add(mRed);
        mAnimatedViews.add(mYellow);
        mAnimatedViews.add(mGreen);
    }

    @Override
    public void onProgress(float progress, int stage) {
        if (mGestureState == 2 || progress == 0f) {
            if (progress == 0f) {
                mGestureState = 0;
                skipToStartingValue();
            }
            return;
        }
        if (!isAttachedToWindow()) {
            skipToStartingValue();
            return;
        }
        float offset = Math.max(0f, progress * 30f);
        mRed.setTranslationX(-offset);
        mBlue.setTranslationX(-offset / 2f);
        mYellow.setTranslationX(offset / 2f);
        mGreen.setTranslationX(offset);
        mRed.setAlpha(progress);
        mBlue.setAlpha(progress);
        mYellow.setAlpha(progress);
        mGreen.setAlpha(progress);
        mGestureState = 1;
    }

    @Override
    public void onRelease() {
        if (mGestureState == 1) {
            startRetractAnimation();
        }
    }

    @Override
    public void onResolve(DetectionProperties detectionProperties) {
        if (mGestureState == 2) {
            return;
        }
        startCollapseAnimation(this);
    }

    private AnimatorSet getLineAnimatorSet() {
        if (mLineAnimatorSet == null) {
            mLineAnimatorSet = new AnimatorSet();
        }
        return mLineAnimatorSet;
    }

    private static void startCollapseAnimation(LockscreenOpaLayout layout) {
        if (!layout.isAttachedToWindow()) {
            layout.skipToStartingValue();
            return;
        }
        layout.mCurrentAnimators.clear();
        layout.mGestureState = 2;
        layout.mGestureAnimatorSet = layout.getLineAnimatorSet();
        layout.mGestureAnimatorSet.removeAllListeners();
        layout.mGestureAnimatorSet.addListener(layout.new AnimationListener(2, layout));
        layout.mGestureAnimatorSet.start();
    }

    public void skipToStartingValue() {
        for (int i = 0; i < mAnimatedViews.size(); i++) {
            View view = mAnimatedViews.get(i);
            view.setAlpha(0f);
            view.setTranslationX(0f);
        }
    }

    public void startRetractAnimation() {
        skipToStartingValue();
        mGestureState = 0;
    }
}
