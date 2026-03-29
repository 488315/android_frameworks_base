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

package com.google.android.systemui.elmyra.sensors;

/** Interface for hardware gesture sensors (e.g. squeeze). */
public interface GestureSensor {

    /** Properties associated with a single gesture detection event. */
    final class DetectionProperties {
        /** Unique identifier for the action that triggered detection. */
        public long mActionId;
        /** Whether the haptic feedback was consumed by the sensor layer. */
        public boolean mHapticConsumed;
        /** Whether the AP was suspended (host in low-power state) during detection. */
        public boolean mHostSuspended;
    }

    /** Listener for gesture events from the sensor. */
    interface Listener {
        void onGestureDetected(DetectionProperties detectionProperties);

        void onGestureProgress(float progress, int stage);
    }

    boolean isListening();

    void setGestureListener(Listener listener);

    void startListening();

    void stopListening();
}
