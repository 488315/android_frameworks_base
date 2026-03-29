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

package com.google.android.systemui.elmyra.sensors.config;

import android.util.ArrayMap;
import android.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Map;

/** Parsed calibration file contents for the sensor stack. */
public final class SensorCalibration {

    public final Map<String, Float> mProperties = new ArrayMap<>();

    public SensorCalibration(InputStream inputStream) {
        try (BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                int separator = line.indexOf(':');
                if (separator == -1) {
                    continue;
                }
                String key = line.substring(0, separator).trim();
                String value = line.substring(separator + 1).trim();
                try {
                    mProperties.put(key, Float.valueOf(Float.parseFloat(value)));
                } catch (NumberFormatException ignored) {
                    // Skip malformed entries.
                }
            }
        } catch (IOException e) {
            Log.e("Elmyra/SensorCalibration", "Error reading calibration file", e);
        }
    }
}
