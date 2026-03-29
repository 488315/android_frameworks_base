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

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.res.ColorStateList;
import android.graphics.BlendMode;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;

import com.android.systemui.plugins.DarkIconDispatcher;
import com.android.wm.shell.R;

import javax.inject.Inject;

/** Controls the scrim view behind the NGA overlay. */
public final class ScrimController {
    public static final android.view.animation.LinearInterpolator ALPHA_INTERPOLATOR =
            new android.view.animation.LinearInterpolator();

    public ValueAnimator mAlphaAnimator;
    public boolean mHaveAccurateLightness;
    public float mInvocationProgress;
    public boolean mIsDozing;
    public LightnessProvider mLightnessProvider;
    public float mMedianLightness;
    public View mScrimView;
    public Runnable mVisibilityListener;

    @Inject
    public ScrimController(ViewGroup parent, LightnessProvider lightnessProvider,
            TouchInsideHandler touchInsideHandler) {
        mAlphaAnimator = new ValueAnimator();
        mInvocationProgress = 0.0f;
        mHaveAccurateLightness = false;
        mIsDozing = false;
        mScrimView = parent.findViewById(R.id.scrim);
        mScrimView.setBackgroundTintBlendMode(BlendMode.SRC_IN);
        mLightnessProvider = lightnessProvider;
        mScrimView.setOnClickListener(touchInsideHandler);
        mScrimView.setOnTouchListener(touchInsideHandler);
    }

    public ValueAnimator createRelativeAlphaAnimator(float targetAlpha) {
        ValueAnimator animator = ValueAnimator.ofFloat(mScrimView.getAlpha(), targetAlpha)
                .setDuration((long) (Math.abs(targetAlpha - mScrimView.getAlpha()) * 300.0f));
        animator.setInterpolator(ALPHA_INTERPOLATOR);
        animator.addUpdateListener(animation ->
                mScrimView.setAlpha(((Float) animation.getAnimatedValue()).floatValue()));
        return animator;
    }

    public void refresh() {
        if (!mHaveAccurateLightness || mIsDozing) {
            setRelativeAlpha(false, 0.0f);
            return;
        }
        float targetAlpha = mInvocationProgress > 0.0f ? Math.min(1.0f, mInvocationProgress) : 0.0f;
        setRelativeAlpha(targetAlpha > 0.0f, targetAlpha);
    }

    public void setRelativeAlpha(boolean animateToVisible, float alpha) {
        if (!mHaveAccurateLightness && alpha > 0.0f) {
            return;
        }
        if (alpha < 0.0f || alpha > 1.0f) {
            Log.e("ScrimController", "Got unexpected alpha: " + alpha + ", ignoring");
            return;
        }
        if (mAlphaAnimator.isRunning()) {
            mAlphaAnimator.cancel();
        }
        if (alpha <= 0.0f) {
            if (!animateToVisible) {
                mScrimView.setAlpha(0.0f);
                setVisibility(View.GONE);
                return;
            }
            mAlphaAnimator = createRelativeAlphaAnimator(alpha);
            mAlphaAnimator.addListener(new AnimatorListenerAdapter() {
                private boolean mCancelled;

                @Override
                public void onAnimationCancel(Animator animation) {
                    super.onAnimationCancel(animation);
                    mCancelled = true;
                }

                @Override
                public void onAnimationEnd(Animator animation) {
                    super.onAnimationEnd(animation);
                    if (!mCancelled) {
                        setVisibility(View.GONE);
                    }
                }
            });
            mAlphaAnimator.start();
            return;
        }

        if (mScrimView.getVisibility() != View.VISIBLE) {
            mScrimView.setBackgroundTintList(ColorStateList.valueOf(
                    mMedianLightness <= 0.4f
                            ? DarkIconDispatcher.DEFAULT_INVERSE_ICON_TINT : -1));
            setVisibility(View.VISIBLE);
        }
        if (!animateToVisible) {
            mScrimView.setAlpha(alpha);
            return;
        }
        mAlphaAnimator = createRelativeAlphaAnimator(alpha);
        mAlphaAnimator.start();
    }

    public void setVisibility(int visibility) {
        if (visibility == mScrimView.getVisibility()) {
            return;
        }
        mScrimView.setVisibility(visibility);
        if (mVisibilityListener != null) {
            mVisibilityListener.run();
        }
        mLightnessProvider.mMuted = visibility == View.VISIBLE;
        mScrimView.setBackground(visibility == View.VISIBLE
                ? mScrimView.getContext().getDrawable(R.drawable.scrim_strip) : null);
        if (visibility != View.VISIBLE) {
            refresh();
        }
    }
}
