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

import android.hardware.input.InputManagerGlobal;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.os.Handler;
import android.os.SystemClock;

import javax.inject.Inject;

/** Replays swipe gestures into input for NGA commands. */
public final class SwipeHandler {
    public Handler mUiHandler;

    @Inject
    public SwipeHandler() {
        mUiHandler = new Handler(android.os.Looper.getMainLooper());
    }

    public void startSwipe(float startX, float startY, float endX, float endY, int durationMs,
            int numMotionEvents) {
        if (numMotionEvents < 1 || numMotionEvents > 600) {
            android.util.Log.e("SwipeHandler", "Invalid number of motion events requested");
            return;
        }
        if (durationMs < 0 || durationMs > 10000) {
            android.util.Log.e("SwipeHandler", "Invalid swipe duration requested");
            return;
        }

        long startTimeMs = SystemClock.uptimeMillis();
        injectMotionEvent(MotionEvent.ACTION_DOWN, startTimeMs, startX, startY, 1.0f);
        long endTimeMs = startTimeMs + durationMs;
        int motionEventDeltaMs = durationMs / numMotionEvents;
        mUiHandler.postDelayed(new SwipeRunnable(startTimeMs, endTimeMs, durationMs, startX, startY,
                endX, endY, motionEventDeltaMs), motionEventDeltaMs);
    }

    private final class SwipeRunnable implements Runnable {
        private final int mDurationMs;
        private final long mEndTimeMs;
        private final int mMotionEventDeltaMs;
        private final long mStartTimeMs;
        private final float mStartX;
        private final float mStartY;
        private final float mEndX;
        private final float mEndY;

        SwipeRunnable(long startTimeMs, long endTimeMs, int durationMs, float startX, float startY,
                float endX, float endY, int motionEventDeltaMs) {
            mStartTimeMs = startTimeMs;
            mEndTimeMs = endTimeMs;
            mDurationMs = durationMs;
            mStartX = startX;
            mStartY = startY;
            mEndX = endX;
            mEndY = endY;
            mMotionEventDeltaMs = motionEventDeltaMs;
        }

        @Override
        public void run() {
            long now = SystemClock.uptimeMillis();
            if (now >= mEndTimeMs) {
                injectMotionEvent(MotionEvent.ACTION_UP, now, mEndX, mEndY, 0.0f);
                return;
            }
            float progress = (float) (now - mStartTimeMs) / mDurationMs;
            float currentX = mStartX + ((mEndX - mStartX) * progress);
            float currentY = mStartY + ((mEndY - mStartY) * progress);
            injectMotionEvent(MotionEvent.ACTION_MOVE, now, currentX, currentY, 1.0f);
            mUiHandler.postDelayed(this, mMotionEventDeltaMs);
        }
    }

    public static void injectMotionEvent(int action, long eventTimeMs, float x, float y,
            float pressure) {
        int deviceId = 0;
        int[] deviceIds = InputDevice.getDeviceIds();
        for (int candidateId : deviceIds) {
            InputDevice device = InputDevice.getDevice(candidateId);
            if (device != null && device.supportsSource(4098)) {
                deviceId = candidateId;
                break;
            }
        }
        MotionEvent motionEvent = MotionEvent.obtain(eventTimeMs, eventTimeMs, action, x, y,
                pressure, 1.0f, 0, 1.0f, 1.0f, deviceId, 0);
        motionEvent.setSource(4098);
        InputManagerGlobal.getInstance().injectInputEvent(motionEvent, 0);
    }
}
