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

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.util.AttributeSet;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import com.android.systemui.res.R;

/** Prompt text shown above the assistant overlay. */
public class PromptView extends TextView {
    public final DecelerateInterpolator mDecelerateInterpolator;
    public boolean mEnabled;
    public String mHandleString;
    public boolean mHasDarkBackground;
    public final Configuration mLastConfig;
    public int mLastInvocationType;
    public final float mRiseDistance;
    public String mSqueezeString;
    public final int mTextColorDark;
    public final int mTextColorLight;

    public PromptView(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        mDecelerateInterpolator = new DecelerateInterpolator(2.0f);
        mLastConfig = new Configuration();
        mHasDarkBackground = false;
        mEnabled = false;
        mLastInvocationType = 0;
        mTextColorDark = getContext().getColor(R.color.transcription_text_dark);
        mTextColorLight = getContext().getColor(R.color.transcription_text_light);
        mRiseDistance = getResources().getDimension(R.dimen.assist_prompt_rise_distance);
        mHandleString = getResources().getString(R.string.handle_invocation_prompt);
        mSqueezeString = getResources().getString(R.string.squeeze_invocation_prompt);
        setTextColor(mTextColorLight);
    }

    public PromptView(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public PromptView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public PromptView(Context context) {
        this(context, null);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        mHandleString = getResources().getString(R.string.handle_invocation_prompt);
        mSqueezeString = getResources().getString(R.string.squeeze_invocation_prompt);
        int changes = mLastConfig.updateFrom(newConfig);
        boolean fontScaleChanged = (changes & ActivityInfo.CONFIG_FONT_SCALE) != 0;
        boolean densityChanged = (changes & ActivityInfo.CONFIG_DENSITY) != 0;
        if (fontScaleChanged || densityChanged) {
            setTextSize(0, getContext().getResources().getDimension(
                    R.dimen.transcription_text_size));
            updateViewHeight();
        }
    }

    @Override
    public void onFinishInflate() {
        updateViewHeight();
    }

    public void updateViewHeight() {
        ViewGroup.LayoutParams layoutParams = getLayoutParams();
        if (layoutParams != null) {
            layoutParams.height = (int) (getContext().getResources().getDimension(
                    R.dimen.transcription_text_size)
                    + getResources().getDimension(R.dimen.assist_prompt_start_height)
                    + mRiseDistance);
        }
        requestLayout();
    }
}
