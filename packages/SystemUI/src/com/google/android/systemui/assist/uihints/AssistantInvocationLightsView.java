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

import android.animation.ArgbEvaluator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.Log;
import android.util.MathUtils;
import android.view.View;
import android.view.ViewGroup;

import com.android.settingslib.Utils;
import com.android.systemui.assist.ui.EdgeLight;
import com.android.systemui.assist.ui.InvocationLightsView;
import com.android.systemui.assist.ui.PerimeterPathGuide;
import com.android.systemui.navigationbar.NavigationBarController;
import com.android.systemui.navigationbar.NavigationBarControllerImpl;
import com.android.systemui.navigationbar.views.NavigationBar;
import com.android.systemui.navigationbar.views.NavigationBarTransitions;
import com.android.systemui.res.R;

import java.util.ArrayList;

/** Google-specific invocation lights that can use nav-bar colors or custom colors. */
public class AssistantInvocationLightsView extends InvocationLightsView
        implements NavigationBarTransitions.DarkIntensityListener {
    public final ArrayList<EdgeLight> mAssistInvocationLights;
    public final int mColorBlue;
    public final int mColorGreen;
    public final int mColorRed;
    public final int mColorYellow;
    public int mDarkColor;
    public final PerimeterPathGuide mGuide;
    public int mLightColor;
    public NavigationBarControllerImpl mNavigationBarController;
    public final Paint mPaint;
    public final Path mPath;
    public boolean mRegistered;
    public final int[] mScreenLocation;
    public boolean mUseNavBarColor;
    public final int mViewHeight;

    public AssistantInvocationLightsView(Context context, AttributeSet attrs, int defStyleAttr,
            int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        mAssistInvocationLights = super.mAssistInvocationLights;
        mGuide = super.mGuide;
        mPaint = new Paint();
        mPath = new Path();
        mScreenLocation = new int[2];
        mRegistered = false;
        mUseNavBarColor = true;

        int strokeWidth = com.android.systemui.assist.ui.DisplayUtils.convertDpToPx(3, context);
        mPaint.setStrokeWidth(strokeWidth);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeJoin(Paint.Join.MITER);
        mPaint.setAntiAlias(true);

        int cornerRadiusBottom = com.android.systemui.assist.ui.DisplayUtils.getCornerRadiusBottom(
                context);
        int cornerRadiusTop = com.android.systemui.assist.ui.DisplayUtils.getCornerRadiusTop(
                context);
        mViewHeight = Math.max(Math.max(cornerRadiusBottom, cornerRadiusTop), strokeWidth);

        int dualToneDarkTheme = Utils.getThemeAttr(context, R.attr.darkIconTheme);
        int dualToneLightTheme = Utils.getThemeAttr(context, R.attr.lightIconTheme);
        Context lightContext = new android.view.ContextThemeWrapper(getContext(), dualToneLightTheme);
        Context darkContext = new android.view.ContextThemeWrapper(getContext(), dualToneDarkTheme);
        mLightColor = Utils.getColorAttrDefaultColor(lightContext, R.attr.singleToneColor);
        mDarkColor = Utils.getColorAttrDefaultColor(darkContext, R.attr.singleToneColor);

        mColorRed = context.getResources().getColor(R.color.edge_light_red);
        mColorYellow = context.getResources().getColor(R.color.edge_light_yellow);
        mColorBlue = context.getResources().getColor(R.color.edge_light_blue);
        mColorGreen = context.getResources().getColor(R.color.edge_light_green);
    }

    public AssistantInvocationLightsView(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public AssistantInvocationLightsView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AssistantInvocationLightsView(Context context) {
        this(context, null);
    }

    public void hide() {
        setVisibility(View.GONE);
        for (EdgeLight light : mAssistInvocationLights) {
            light.setEndpoints(0, 0);
        }
        attemptUnregisterNavBarListener();
    }

    @Override
    public void onDarkIntensity(float darkIntensity) {
        updateDarkness(darkIntensity);
    }

    @Override
    public void onDraw(Canvas canvas) {
        getLocationOnScreen(mScreenLocation);
        canvas.translate(-mScreenLocation[0], -mScreenLocation[1]);
        if (mUseNavBarColor) {
            for (EdgeLight light : mAssistInvocationLights) {
                renderLight(light, canvas);
            }
            return;
        }
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        renderLight(mAssistInvocationLights.get(0), canvas);
        renderLight(mAssistInvocationLights.get(3), canvas);
        mPaint.setStrokeCap(Paint.Cap.BUTT);
        renderLight(mAssistInvocationLights.get(1), canvas);
        renderLight(mAssistInvocationLights.get(2), canvas);
    }

    @Override
    public void onFinishInflate() {
        ViewGroup.LayoutParams layoutParams = getLayoutParams();
        if (layoutParams != null) {
            layoutParams.height = mViewHeight;
            setLayoutParams(layoutParams);
        }
        requestLayout();
    }

    public void onInvocationProgress(float progress) {
        if (progress <= 1.0f) {
            if (progress == 0.0f) {
                setVisibility(View.GONE);
            } else {
                attemptRegisterNavBarListener();
                float cornerLengthNormalized =
                        mGuide.getRegionWidth(PerimeterPathGuide.Region.BOTTOM_LEFT);
                float arcLengthNormalized = cornerLengthNormalized * 0.6f;
                float arcOffsetNormalized = (cornerLengthNormalized - arcLengthNormalized) / 2.0f;
                float lightLength = MathUtils.lerp(0.0f,
                        mGuide.getRegionWidth(PerimeterPathGuide.Region.BOTTOM) / 4.0f,
                        progress);
                float leftStart = (-cornerLengthNormalized + arcOffsetNormalized) * (1 - progress);
                float rightStart = mGuide.getRegionWidth(PerimeterPathGuide.Region.BOTTOM)
                        + (cornerLengthNormalized - arcOffsetNormalized) * (1 - progress);
                setLight(0, leftStart, leftStart + lightLength);
                setLight(1, leftStart + lightLength, leftStart + (lightLength * 2));
                setLight(2, rightStart - (lightLength * 2), rightStart - lightLength);
                setLight(3, rightStart - lightLength, rightStart);
                setVisibility(View.VISIBLE);
            }
            invalidate();
            return;
        }

        float cornerLengthNormalized = mGuide.getRegionWidth(PerimeterPathGuide.Region.BOTTOM_LEFT);
        float minArcLength = (cornerLengthNormalized * 0.6f) / 2.0f;
        float maxArcLength = mGuide.getRegionWidth(PerimeterPathGuide.Region.BOTTOM) / 4.0f;
        float lightLength = MathUtils.lerp(minArcLength, maxArcLength, 1.0f - (progress - 1.0f));
        setLight(0, maxArcLength - lightLength, maxArcLength);
        setLight(1, maxArcLength, maxArcLength * 2.0f);
        setLight(2, maxArcLength * 2.0f, maxArcLength * 3.0f);
        setLight(3, maxArcLength * 3.0f, lightLength + (maxArcLength * 3.0f));
        setVisibility(View.VISIBLE);
        invalidate();
    }

    @Override
    public void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        mGuide.setRotation(getContext().getDisplay().getRotation());
    }

    public void renderLight(EdgeLight edgeLight, Canvas canvas) {
        if (edgeLight.getLength() <= 0.0f) {
            return;
        }
        mGuide.strokeSegment(mPath, edgeLight.getStart(), edgeLight.getStart()
                + edgeLight.getLength());
        mPaint.setColor(edgeLight.getColor());
        canvas.drawPath(mPath, mPaint);
    }

    @Override
    public void setNavigationBarController(NavigationBarController navigationBarController) {
        super.setNavigationBarController(navigationBarController);
        mNavigationBarController = (NavigationBarControllerImpl) navigationBarController;
    }

    public void setColors(Integer color) {
        if (color == null) {
            mUseNavBarColor = true;
            mPaint.setStrokeCap(Paint.Cap.BUTT);
            attemptRegisterNavBarListener();
            return;
        }
        setColors(color, color, color, color);
    }

    public void setColors(int color1, int color2, int color3, int color4) {
        mUseNavBarColor = false;
        attemptUnregisterNavBarListener();
        super.mAssistInvocationLights.get(0).setColor(color1);
        super.mAssistInvocationLights.get(1).setColor(color2);
        super.mAssistInvocationLights.get(2).setColor(color3);
        super.mAssistInvocationLights.get(3).setColor(color4);
    }

    public void setLight(int index, float start, float end) {
        if (index < 0 || index >= 4) {
            Log.w("AssistantInvocationLightsView", "invalid invocation light index: " + index);
            return;
        }
        mAssistInvocationLights.get(index).setEndpoints(start, end);
    }

    public void updateDarkness(float darkIntensity) {
        if (!mUseNavBarColor) {
            return;
        }
        int invocationColor = (int) ArgbEvaluator.getInstance().evaluate(darkIntensity, mLightColor,
                mDarkColor);
        boolean changed = true;
        for (EdgeLight light : super.mAssistInvocationLights) {
            changed &= light.setColor(invocationColor);
        }
        if (changed) {
            invalidate();
        }
    }

    private void attemptRegisterNavBarListener() {
        if (mRegistered || mNavigationBarController == null) {
            return;
        }
        NavigationBar navBar = mNavigationBarController.getDefaultNavigationBar();
        if (navBar == null) {
            return;
        }
        updateDarkness(navBar.getBarTransitions().addDarkIntensityListener(this));
        mRegistered = true;
    }

    private void attemptUnregisterNavBarListener() {
        if (!mRegistered || mNavigationBarController == null) {
            return;
        }
        NavigationBar navBar = mNavigationBarController.getDefaultNavigationBar();
        if (navBar == null) {
            return;
        }
        navBar.getBarTransitions().removeDarkIntensityListener(this);
        mRegistered = false;
    }
}
