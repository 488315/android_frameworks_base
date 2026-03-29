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
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.util.ArraySet;
import android.util.Property;
import android.view.RenderNodeAnimator;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;

/** Utility methods for OPA animations. */
public abstract class OpaUtils {

    public static final Interpolator INTERPOLATOR_40_40 =
            new PathInterpolator(0.4f, 0.0f, 0.6f, 1.0f);
    public static final Interpolator INTERPOLATOR_40_OUT =
            new PathInterpolator(0.4f, 0.0f, 1.0f, 1.0f);

    private OpaUtils() {}

    public static ObjectAnimator getAlphaObjectAnimator(int startDelay, View view,
            Interpolator interpolator) {
        ObjectAnimator animator =
                ObjectAnimator.ofFloat(view, View.ALPHA, 1.0f);
        animator.setInterpolator(interpolator);
        animator.setDuration(50L);
        animator.setStartDelay(startDelay);
        return animator;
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

    public static ObjectAnimator getScaleObjectAnimator(View view, float value, int duration,
            Interpolator interpolator) {
        ObjectAnimator animator = ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, value),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, value));
        animator.setDuration(duration);
        animator.setInterpolator(interpolator);
        return animator;
    }

    public static Animator getTranslationAnimatorX(int duration, View view,
            Interpolator interpolator) {
        RenderNodeAnimator animator = new RenderNodeAnimator(0, 0.0f);
        animator.setTarget(view);
        animator.setInterpolator(interpolator);
        animator.setDuration(duration);
        return animator;
    }

    public static ObjectAnimator getTranslationObjectAnimatorX(View view, Interpolator interpolator,
            float offset, float start, int duration) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, View.X, start, start + offset);
        animator.setInterpolator(interpolator);
        animator.setDuration(duration);
        return animator;
    }

    public static ObjectAnimator getTranslationObjectAnimatorY(View view, Interpolator interpolator,
            float offset, float start) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, View.Y, start, start + offset);
        animator.setInterpolator(interpolator);
        animator.setDuration(350L);
        return animator;
    }
}
