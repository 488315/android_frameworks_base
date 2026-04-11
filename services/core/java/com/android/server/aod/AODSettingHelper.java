/*
 * Copyright (C) 2026 The LineageOS Project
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

import android.content.ContentResolver;
import android.provider.Settings;

/**
 * Typed wrapper around the AOD service's settings access.
 *
 * <p>Samsung's decompiled class is only a mutable holder. This port keeps the same state while
 * moving the repeated {@link Settings} access behind a stable helper API.</p>
 */
public final class AODSettingHelper {
    private final ContentResolver mResolver;
    private int mAodDefaultSetting;

    public AODSettingHelper(ContentResolver resolver) {
        this(resolver, 1);
    }

    public AODSettingHelper(ContentResolver resolver, int defaultAodSetting) {
        mResolver = resolver;
        mAodDefaultSetting = defaultAodSetting;
    }

    public int getDefaultAodSetting() {
        return mAodDefaultSetting;
    }

    public void setDefaultAodSetting(int defaultAodSetting) {
        mAodDefaultSetting = defaultAodSetting;
    }

    public int getSystemIntForUser(String name, int def, int userId) {
        return Settings.System.getIntForUser(mResolver, name, def, userId);
    }

    public void putSystemIntForUser(String name, int value, int userId) {
        Settings.System.putIntForUser(mResolver, name, value, userId);
    }

    public boolean isSystemEnabledForUser(String name, int def, int userId) {
        return getSystemIntForUser(name, def, userId) == 1;
    }

    public int getSecureIntForUser(String name, int def, int userId) {
        return Settings.Secure.getIntForUser(mResolver, name, def, userId);
    }

    public int getSecureIntForUser(String name, int userId)
            throws Settings.SettingNotFoundException {
        return Settings.Secure.getIntForUser(mResolver, name, userId);
    }

    public boolean isSecureEnabledForUser(String name, int def, int userId) {
        return getSecureIntForUser(name, def, userId) == 1;
    }

    public boolean isSecureEnabledForUser(String name, int userId)
            throws Settings.SettingNotFoundException {
        return getSecureIntForUser(name, userId) == 1;
    }

    public int getGlobalInt(String name, int def) {
        return Settings.Global.getInt(mResolver, name, def);
    }
}
