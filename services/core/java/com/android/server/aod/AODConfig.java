/*
 * Copyright (C) 2024 The LineageOS Project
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

package com.android.server.aod;

import android.os.FactoryTest;

public abstract class AODConfig {

    /** AOD doze service is supported on this device. */
    public static final boolean SEC_FLOATING_FEATURE_FRAMEWORK_SUPPORT_AOD_DOZE_SERVICE = true;

    /** Default AOD mode as would normally come from CscFeature_AOD_ConfigDefStatus. */
    public static final String AOD_MODE_DEFAULT_VALUE = "ON";

    public static final boolean isFactoryBinary = FactoryTest.isFactoryBinary();

    /** No touch-disabled flag in the AOD feature config for this device. */
    public static final boolean isAODTouchDisabled = false;

    /** No notaptoshow flag in the AOD feature config for this device. */
    public static final boolean isTapToShowDisabled = false;

    /** Device has no secondary cover sub-display. */
    public static final boolean SUPPORT_SUB_DISPLAY_COVER = false;

    /** Requires SUPPORT_SUB_DISPLAY_COVER; always false on this device. */
    public static final boolean SUPPORT_FRONT_SUB_DISPLAY_WATCHFACE = false;
}
