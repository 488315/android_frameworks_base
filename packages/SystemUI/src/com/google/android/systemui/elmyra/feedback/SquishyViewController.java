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

package com.google.android.systemui.elmyra.feedback;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.view.IRotationWatcher;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

/** Animates the navigation bar buttons with a squishy translation effect. */
public final class SquishyViewController implements FeedbackEffect {

    public static final Interpolator SQUISH_TRANSLATION_MAP =
            new PathInterpolator(0.4f, 0.0f, 0.6f, 1.0f);

    public AnimatorSet mAnimatorSet;
    public float mLastPressure;
    public List<View> mLeftViews;
    public float mPressure;
    public List<View> mRightViews;
    public RotationWatcher mRotationWatcher;
    public int mScreenRotation;
    public float mSquishTranslationMax;

    @Inject
    public SquishyViewController() {
        mAnimatorSet = null;
        mLastPressure = 0.0f;
        mLeftViews = new ArrayList<>();
        mPressure = 0.0f;
        mRightViews = new ArrayList<>();
        mRotationWatcher = new RotationWatcher(this);
        mScreenRotation = 0;
        mSquishTranslationMax = 0.0f;
    }

    public static final class RotationWatcher extends IRotationWatcher.Stub {
        private final SquishyViewController mViewController;

        RotationWatcher(SquishyViewController viewController) {
            mViewController = viewController;
        }

        @Override
        public void onRotationChanged(int rotation) {
            mViewController.mScreenRotation = rotation;
        }
    }

    private static final class SpringInterpolator implements Interpolator {
        private final float mBounce;

        SpringInterpolator(float bounce) {
            mBounce = bounce;
        }

        @Override
        public float getInterpolation(float input) {
            return (float) (-(Math.cos(input * mBounce) * Math.exp(-(input / 0.31f))) + 1.0d);
        }
    }

    public static AnimatorSet createSpringbackAnimatorSet(View view) {
        ObjectAnimator translationX =
                ObjectAnimator.ofFloat(
                        view, View.TRANSLATION_X, view.getTranslationX(), 0.0f);
        ObjectAnimator translationY =
                ObjectAnimator.ofFloat(
                        view, View.TRANSLATION_Y, view.getTranslationY(), 0.0f);
        translationX.setDuration(250L);
        translationY.setDuration(250L);
        float bounce =
                Math.max(
                                Math.abs(view.getTranslationX()) / 8.0f,
                                Math.abs(view.getTranslationY()) / 8.0f)
                        * 3.1f;
        translationX.setInterpolator(new SpringInterpolator(bounce));
        translationY.setInterpolator(new SpringInterpolator(bounce));
        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(translationX, translationY);
        animatorSet.setStartDelay(50L);
        return animatorSet;
    }

    @Override
    public void onProgress(float progress, int stage) {
        mPressure = Math.min(progress, 1.0f);
        AnimatorSet animatorSet = mAnimatorSet;
        if (animatorSet == null || !animatorSet.isRunning()) {
            if (mPressure - mLastPressure < -0.1f) {
                AnimatorSet springbackAnimatorSet = new AnimatorSet();
                for (View view : mLeftViews) {
                    springbackAnimatorSet.play(createSpringbackAnimatorSet(view));
                }
                for (View view : mRightViews) {
                    springbackAnimatorSet.play(createSpringbackAnimatorSet(view));
                }
                mAnimatorSet = springbackAnimatorSet;
                springbackAnimatorSet.start();
            } else {
                translateViews(((PathInterpolator) SQUISH_TRANSLATION_MAP).getInterpolation(mPressure)
                        * mSquishTranslationMax);
            }
        }
        mLastPressure = mPressure;
    }

    @Override
    public void onRelease() {
        onProgress(0.0f, 0);
    }

    @Override
    public void onResolve(DetectionProperties detectionProperties) {
        onProgress(0.0f, 0);
    }

    public void setViewTranslation(View view, float translation) {
        if (view.isAttachedToWindow()) {
            if (view.getLayoutDirection() == 1) {
                translation *= -1.0f;
            }
            int screenRotation = mScreenRotation;
            if (screenRotation == 1) {
                view.setTranslationX(0.0f);
                view.setTranslationY(-translation);
                return;
            } else if (screenRotation == 2) {
                return;
            } else if (screenRotation == 3) {
                view.setTranslationX(0.0f);
                view.setTranslationY(translation);
                return;
            }
            view.setTranslationX(translation);
            view.setTranslationY(0.0f);
        }
    }

    public void translateViews(float translation) {
        for (View view : mLeftViews) {
            setViewTranslation(view, translation);
        }
        for (View view : mRightViews) {
            setViewTranslation(view, -translation);
        }
    }
}
