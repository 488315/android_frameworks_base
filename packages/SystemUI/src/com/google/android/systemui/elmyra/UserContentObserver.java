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

import android.app.ActivityManager;
import android.app.SynchronousUserSwitchObserver;
import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Handler;
import android.os.RemoteException;
import android.util.Log;

import java.util.function.Consumer;

/** Content observer that follows the current foreground user. */
public final class UserContentObserver extends ContentObserver {

    public final Consumer<Uri> mCallback;
    public final Context mContext;
    public final Uri mSettingsUri;
    public final SynchronousUserSwitchObserver mUserSwitchCallback;

    public UserContentObserver(
            Context context, Uri settingsUri, Consumer<Uri> callback, boolean activateNow) {
        super(new Handler(context.getMainLooper()));
        mContext = context;
        mSettingsUri = settingsUri;
        mCallback = callback;
        mUserSwitchCallback =
                new SynchronousUserSwitchObserver() {
                    @Override
                    public void onUserSwitching(int newUserId) {
                        mContext.getContentResolver().unregisterContentObserver(UserContentObserver.this);
                        mContext.getContentResolver().registerContentObserver(
                                mSettingsUri, false, UserContentObserver.this, -2);
                        mCallback.accept(mSettingsUri);
                    }
                };
        if (activateNow) {
            activate();
        }
    }

    public void activate() {
        mContext.getContentResolver().unregisterContentObserver(this);
        mContext.getContentResolver().registerContentObserver(mSettingsUri, false, this, -2);
        try {
            ActivityManager.getService().registerUserSwitchObserver(
                    mUserSwitchCallback, "Elmyra/UserContentObserver");
        } catch (RemoteException e) {
            Log.e("Elmyra/UserContentObserver", "Failed to register user switch observer", e);
        }
    }

    public void deactivate() {
        mContext.getContentResolver().unregisterContentObserver(this);
        try {
            ActivityManager.getService().unregisterUserSwitchObserver(mUserSwitchCallback);
        } catch (RemoteException e) {
            Log.e("Elmyra/UserContentObserver", "Failed to unregister user switch observer", e);
        }
    }

    @Override
    public void onChange(boolean selfChange, Uri uri) {
        mCallback.accept(uri);
    }
}
