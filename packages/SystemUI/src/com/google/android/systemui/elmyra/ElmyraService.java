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

package com.google.android.systemui.elmyra;

import android.metrics.LogMaker;
import android.os.PowerManager;
import android.os.SystemClock;
import android.util.Log;

import androidx.annotation.Nullable;

import com.android.internal.logging.MetricsLogger;
import com.android.internal.logging.UiEventLogger;
import com.android.systemui.Dumpable;
import com.google.android.systemui.elmyra.actions.Action;
import com.google.android.systemui.elmyra.feedback.FeedbackEffect;
import com.google.android.systemui.elmyra.gates.Gate;
import com.google.android.systemui.elmyra.sensors.GestureSensor;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

/** Local Elmyra orchestration service. */
public final class ElmyraService implements Dumpable {

    public GestureListener mActionListener;
    public List<Action> mActions = new ArrayList<>();
    public List<FeedbackEffect> mFeedbackEffects = new ArrayList<>();
    public GestureListener mGateListener;
    public List<Gate> mGates = new ArrayList<>();
    public GestureListener mGestureListener;
    public GestureSensor mGestureSensor;
    public Action mLastActiveAction;
    public long mLastPrimedGesture;
    public int mLastStage;
    public MetricsLogger mLogger;
    public PowerManager mPowerManager;
    public UiEventLogger mUiEventLogger;
    public PowerManager.WakeLock mWakeLock;

    public ElmyraService() {
        GestureListener gestureListener = new GestureListener();
        mActionListener = gestureListener;
        mGateListener = gestureListener;
        mGestureListener = gestureListener;
    }

    public final class GestureListener implements Gate.Listener, GestureSensor.Listener {

        @Override
        public void onGateChanged(Gate gate) {
            updateSensorListener();
        }

        @Override
        public void onGestureDetected(GestureSensor.DetectionProperties detectionProperties) {
            PowerManager wakeLockPowerManager = mPowerManager;
            if (wakeLockPowerManager != null && mWakeLock != null) {
                mWakeLock.acquire(2000L);
            }
            boolean interactive = wakeLockPowerManager != null && wakeLockPowerManager.isInteractive();
            boolean hostSuspended = detectionProperties != null && detectionProperties.mHostSuspended;
            LogMaker latency =
                    new LogMaker(999)
                            .setType(4)
                            .setSubtype(hostSuspended ? 3 : (interactive ? 1 : 2))
                            .setLatency(interactive ? SystemClock.uptimeMillis() - mLastPrimedGesture : 0L);
            mLastPrimedGesture = 0L;

            Action activeAction = updateActiveAction();
            if (activeAction != null) {
                Log.i("Elmyra/ElmyraService", "Triggering " + activeAction);
                activeAction.onTrigger(detectionProperties);
                for (FeedbackEffect feedbackEffect : mFeedbackEffects) {
                    feedbackEffect.onResolve(detectionProperties);
                }
                latency.setPackageName(activeAction.getClass().getName());
            }
            if (mUiEventLogger != null) {
                mUiEventLogger.log(
                        hostSuspended
                                ? ElmyraEvent.ELMYRA_TRIGGERED_AP_SUSPENDED
                                : (interactive
                                        ? ElmyraEvent.ELMYRA_TRIGGERED_SCREEN_ON
                                        : ElmyraEvent.ELMYRA_TRIGGERED_SCREEN_OFF));
            }
            if (mLogger != null) {
                mLogger.write(latency);
            }
        }

        @Override
        public void onGestureProgress(float progress, int stage) {
            Action activeAction = updateActiveAction();
            if (activeAction != null) {
                activeAction.onProgress(progress, stage);
                for (FeedbackEffect feedbackEffect : mFeedbackEffects) {
                    feedbackEffect.onProgress(progress, stage);
                }
            }
            if (stage == mLastStage) {
                return;
            }
            long now = SystemClock.uptimeMillis();
            if (stage == 2) {
                if (mUiEventLogger != null) {
                    mUiEventLogger.log(ElmyraEvent.ELMYRA_PRIMED);
                }
                if (mLogger != null) {
                    mLogger.action(998);
                }
                mLastPrimedGesture = now;
            } else if (stage == 0 && mLastPrimedGesture != 0) {
                if (mUiEventLogger != null) {
                    mUiEventLogger.log(ElmyraEvent.ELMYRA_RELEASED);
                }
                if (mLogger != null) {
                    mLogger.write(new LogMaker(997).setType(4).setLatency(now - mLastPrimedGesture));
                }
            }
            mLastStage = stage;
        }
    }

    @Override
    public void dump(PrintWriter printWriter, String[] args) {
        GestureSensor gestureSensor = mGestureSensor;
        printWriter.println("ElmyraService state:");
        printWriter.println("  Gates:");
        for (Gate gate : mGates) {
            printWriter.print("    ");
            printWriter.print(gate.isBlocking() ? "X " : "O ");
            printWriter.println(gate);
        }
        printWriter.println("  Actions:");
        for (Action action : mActions) {
            printWriter.print("    ");
            printWriter.print(action.isAvailable() ? "O " : "X ");
            printWriter.println(action);
        }
        printWriter.println("  Active: " + mLastActiveAction);
        printWriter.println("  Feedback Effects:");
        for (FeedbackEffect feedbackEffect : mFeedbackEffects) {
            printWriter.print("    ");
            printWriter.println(feedbackEffect);
        }
        printWriter.println("  Gesture Sensor: " + gestureSensor);
        if (gestureSensor instanceof Dumpable) {
            ((Dumpable) gestureSensor).dump(printWriter, args);
        }
    }

    public void stopListening() {
        GestureSensor gestureSensor = mGestureSensor;
        if (gestureSensor == null || !gestureSensor.isListening()) {
            return;
        }
        gestureSensor.stopListening();
        for (FeedbackEffect feedbackEffect : mFeedbackEffects) {
            feedbackEffect.onRelease();
        }
        Action activeAction = updateActiveAction();
        if (activeAction != null) {
            activeAction.onProgress(0.0f, 0);
        }
    }

    @Nullable
    public Action updateActiveAction() {
        Action activeAction = null;
        for (Action action : mActions) {
            if (action.isAvailable()) {
                activeAction = action;
                break;
            }
        }
        Action previousAction = mLastActiveAction;
        if (previousAction != null && previousAction != activeAction) {
            Log.i("Elmyra/ElmyraService", "Switching action from " + previousAction + " to " + activeAction);
            previousAction.onProgress(0.0f, 0);
        }
        mLastActiveAction = activeAction;
        return activeAction;
    }

    public void updateSensorListener() {
        Action activeAction = updateActiveAction();
        if (activeAction == null) {
            Log.i("Elmyra/ElmyraService", "No available actions");
            for (Gate gate : mGates) {
                gate.deactivate();
            }
            stopListening();
            return;
        }

        for (Gate gate : mGates) {
            gate.activate();
        }
        Gate blockingGate = null;
        for (Gate gate : mGates) {
            if (gate.isBlocking()) {
                blockingGate = gate;
                break;
            }
        }
        if (blockingGate != null) {
            Log.i("Elmyra/ElmyraService", "Gated by " + blockingGate);
            stopListening();
            return;
        }

        Log.i("Elmyra/ElmyraService", "Unblocked; current action: " + activeAction);
        GestureSensor gestureSensor = mGestureSensor;
        if (gestureSensor != null && !gestureSensor.isListening()) {
            gestureSensor.startListening();
        }
    }
}
