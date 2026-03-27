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

package com.android.server.wm;

import android.annotation.NonNull;
import android.annotation.UserIdInt;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;

import com.android.internal.annotations.GuardedBy;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * Stores per-user package overrides for the Landscape view for apps feature.
 */
final class LandscapeViewForAppsSettings {
    private static final String FILE_PREFIX = "landscape_view_for_apps_";

    private final Object mLock = new Object();
    private final Context mContext;

    @GuardedBy("mLock")
    private final Map<Integer, SharedPreferences> mPrefsByUser = new HashMap<>();

    LandscapeViewForAppsSettings(@NonNull Context context) {
        mContext = context.createDeviceProtectedStorageContext();
    }

    boolean isEnabled(@UserIdInt int userId, @NonNull String packageName) {
        synchronized (mLock) {
            return getPrefsLocked(userId).getBoolean(packageName, false);
        }
    }

    void setEnabled(@UserIdInt int userId, @NonNull String packageName, boolean enabled) {
        synchronized (mLock) {
            final SharedPreferences.Editor editor = getPrefsLocked(userId).edit();
            if (enabled) {
                editor.putBoolean(packageName, true);
            } else {
                editor.remove(packageName);
            }
            editor.commit();
        }
    }

    @NonNull
    private SharedPreferences getPrefsLocked(@UserIdInt int userId) {
        SharedPreferences prefs = mPrefsByUser.get(userId);
        if (prefs != null) {
            return prefs;
        }

        final File prefsFile = new File(Environment.getDataSystemDeDirectory(userId),
                FILE_PREFIX + userId + ".xml");
        prefs = mContext.getSharedPreferences(prefsFile, Context.MODE_PRIVATE);
        mPrefsByUser.put(userId, prefs);
        return prefs;
    }
}
