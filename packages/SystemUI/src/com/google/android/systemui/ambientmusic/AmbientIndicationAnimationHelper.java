package com.google.android.systemui.ambientmusic;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.Nullable;

public final class AmbientIndicationAnimationHelper {
    private AmbientIndicationAnimationHelper() {}

    public interface ColorSetter<T> {
        void set(T target, int color);
    }

    public static void animateActionButtonsAlphaWithSpring(
            View buttonView,
            View iconView,
            View actionContainer,
            float targetAlpha,
            float thresholdToStartIconAnimation) {
        if (buttonView == null || iconView == null || actionContainer == null) {
            return;
        }
        if (targetAlpha > 0f) {
            actionContainer.setVisibility(View.VISIBLE);
            buttonView.setVisibility(View.VISIBLE);
            iconView.setVisibility(View.VISIBLE);
        }
        AmbientIndicationAnimationUtils.animateAlpha(
                buttonView,
                targetAlpha,
                null,
                () -> {
                    if (targetAlpha <= 0f) {
                        actionContainer.setVisibility(View.GONE);
                    }
                },
                targetAlpha > 0f
                        ? AmbientIndicationAnimationUtils.defaultEffectsSpec
                        : AmbientIndicationAnimationUtils.fastEffectsSpec);
        AmbientIndicationAnimationUtils.animateAlpha(
                iconView,
                targetAlpha,
                null,
                null,
                targetAlpha > 0f
                        ? AmbientIndicationAnimationUtils.defaultEffectsSpec
                        : AmbientIndicationAnimationUtils.fastEffectsSpec);
    }

    public static void animateBackgroundArtworkInExpandStartToSrcAnimation(
            @Nullable Drawable drawable, ImageView imageView) {
        if (drawable == null) {
            return;
        }
        drawable.setAlpha(0);
        imageView.setImageDrawable(drawable);
        AmbientIndicationAnimationUtils.animateDrawableAlpha(
                drawable,
                imageView,
                255,
                null,
                null,
                AmbientIndicationAnimationUtils.slowEffectsSpec);
        imageView.animate().scaleX(1.05f).scaleY(1.05f).setDuration(200L).start();
    }

    public static <T extends Drawable> void animateDrawableColor(
            T drawable, int startColor, int endColor, @Nullable Runnable onEnd, ColorSetter<T> setter) {
        if (drawable == null || setter == null) {
            return;
        }
        if (startColor == endColor) {
            setter.set(drawable, endColor);
            if (onEnd != null) {
                onEnd.run();
            }
            return;
        }
        ValueAnimator animator = ValueAnimator.ofObject(new ArgbEvaluator(), startColor, endColor);
        animator.setDuration(200L);
        animator.addUpdateListener(animation ->
                setter.set(drawable, (Integer) animation.getAnimatedValue()));
        if (onEnd != null) {
            animator.addListener(
                    new android.animation.AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(android.animation.Animator animation) {
                            onEnd.run();
                        }
                    });
        }
        animator.start();
    }

    public static int getBackgroundColor(View view) {
        Drawable background = view.getBackground();
        if (background instanceof ColorDrawable) {
            return ((ColorDrawable) background).getColor();
        }
        if (background instanceof GradientDrawable) {
            android.content.res.ColorStateList color =
                    ((GradientDrawable) background).getColor();
            if (color != null) {
                return color.getDefaultColor();
            }
        }
        return 0;
    }
}
