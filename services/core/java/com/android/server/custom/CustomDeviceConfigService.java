/*
 * Copyright (C) 2023 The PixelExperience Project
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.server.custom;

import android.content.Context;

import com.android.server.SystemService;
import com.android.internal.util.custom.DeviceConfigUtils;

/**
 * System service that applies {@link DeviceConfigUtils} overlay-defined device-config
 * overrides once the boot has completed, ensuring they take effect after GMS has had
 * a chance to write its own values.
 *
 * @hide
 */
public class CustomDeviceConfigService extends SystemService {

    private static final String TAG = "CustomDeviceConfigService";

    public CustomDeviceConfigService(Context context) {
        super(context);
    }

    @Override
    public void onStart() {
    }

    @Override
    public void onBootPhase(int phase) {
        if (phase == PHASE_BOOT_COMPLETED) {
            DeviceConfigUtils.setDefaultProperties(null, null);
        }
    }
}
