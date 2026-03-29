package com.google.android.systemui.ambientmusic;

import android.graphics.drawable.Drawable;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

public final class AmbientIndicationAnimationUtils {
    public static final SpringForce defaultSpatialSpec;
    public static final SpringForce slowSpatialSpec;
    public static final SpringForce defaultEffectsSpec;
    public static final SpringForce fastEffectsSpec;
    public static final SpringForce slowEffectsSpec;
    public static final SpringForce fastSpatialSpec;

    private static final FloatPropertyCompat<Drawable> DRAWABLE_ALPHA =
            new FloatPropertyCompat<Drawable>("drawableAlpha") {
                @Override
                public float getValue(Drawable drawable) {
                    return drawable.getAlpha();
                }

                @Override
                public void setValue(Drawable drawable, float value) {
                    drawable.setAlpha(Math.round(value));
                }
            };

    static {
        defaultSpatialSpec = setDampingRatioAndStiffness(new SpringForce(), 0.8f, 380f);
        slowSpatialSpec = setDampingRatioAndStiffness(new SpringForce(), 0.8f, 200f);
        defaultEffectsSpec = setDampingRatioAndStiffness(new SpringForce(), 1f, 1600f);
        fastEffectsSpec = setDampingRatioAndStiffness(new SpringForce(), 1f, 3800f);
        slowEffectsSpec = setDampingRatioAndStiffness(new SpringForce(), 1f, 800f);
        fastSpatialSpec = setDampingRatioAndStiffness(new SpringForce(), 0.6f, 800f);
    }

    private AmbientIndicationAnimationUtils() {}

    public static void animateAlpha(
            View view,
            float targetAlpha,
            @Nullable DynamicAnimation.OnAnimationUpdateListener updateListener,
            @Nullable Runnable endAction,
            SpringForce springForce) {
        SpringAnimation animation =
                new SpringAnimation(view, DynamicAnimation.ALPHA, targetAlpha);
        animation.setSpring(copySpringForce(springForce, targetAlpha));
        if (updateListener != null) {
            animation.addUpdateListener(updateListener);
        }
        if (endAction != null) {
            animation.addEndListener((animation1, canceled, value, velocity) -> endAction.run());
        }
        animation.start();
    }

    public static void animateDrawableAlpha(
            Drawable drawable,
            View host,
            int targetAlpha,
            @Nullable DynamicAnimation.OnAnimationUpdateListener updateListener,
            @Nullable Runnable endAction,
            SpringForce springForce) {
        SpringAnimation animation = new SpringAnimation(drawable, DRAWABLE_ALPHA, targetAlpha);
        animation.setSpring(copySpringForce(springForce, targetAlpha));
        if (updateListener != null) {
            animation.addUpdateListener(updateListener);
        }
        if (endAction != null) {
            animation.addEndListener((animation1, canceled, value, velocity) -> endAction.run());
        }
        animation.start();
        host.invalidate();
    }

    public static void animateTranslationX(
            View view,
            float targetTranslationX,
            @Nullable DynamicAnimation.OnAnimationUpdateListener updateListener,
            @Nullable Runnable endAction,
            SpringForce springForce) {
        SpringAnimation animation =
                new SpringAnimation(view, DynamicAnimation.TRANSLATION_X, targetTranslationX);
        animation.setSpring(copySpringForce(springForce, targetTranslationX));
        if (updateListener != null) {
            animation.addUpdateListener(updateListener);
        }
        if (endAction != null) {
            animation.addEndListener((animation1, canceled, value, velocity) -> endAction.run());
        }
        animation.start();
    }

    public static void animateTranslationY(
            View view,
            float targetTranslationY,
            @Nullable DynamicAnimation.OnAnimationUpdateListener updateListener,
            @Nullable Runnable endAction,
            SpringForce springForce) {
        SpringAnimation animation =
                new SpringAnimation(view, DynamicAnimation.TRANSLATION_Y, targetTranslationY);
        animation.setSpring(copySpringForce(springForce, targetTranslationY));
        if (updateListener != null) {
            animation.addUpdateListener(updateListener);
        }
        if (endAction != null) {
            animation.addEndListener((animation1, canceled, value, velocity) -> endAction.run());
        }
        animation.start();
    }

    public static SpringForce copySpringForce(SpringForce springForce, float finalPosition) {
        SpringForce copy = new SpringForce(finalPosition);
        copy.setDampingRatio(springForce.getDampingRatio());
        copy.setStiffness(springForce.getStiffness());
        return copy;
    }

    private static SpringForce setDampingRatioAndStiffness(
            SpringForce springForce, float dampingRatio, float stiffness) {
        springForce.setDampingRatio(dampingRatio);
        springForce.setStiffness(stiffness);
        return springForce;
    }
}
