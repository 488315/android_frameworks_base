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

package com.google.android.systemui.elmyra.actions;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Binder;
import android.os.IBinder;
import android.os.NoSuchElementException;
import android.os.RemoteException;
import android.util.Log;

import androidx.annotation.Nullable;

import com.google.android.systemui.elmyra.ElmyraServiceProxy;
import com.google.android.systemui.elmyra.IElmyraService;
import com.google.android.systemui.elmyra.IElmyraServiceGestureListener;
import com.google.android.systemui.elmyra.IElmyraServiceListener;
import com.google.android.systemui.elmyra.feedback.FeedbackEffect;
import com.google.android.systemui.elmyra.sensors.GestureSensor.DetectionProperties;

import java.util.List;
import java.util.concurrent.Executor;

/** Base class for actions backed by the Elmyra service binder interface. */
public abstract class ServiceAction extends Action implements IBinder.DeathRecipient {

    private static final String TAG = "Elmyra/ServiceAction";

    public final Context mContext;
    public IElmyraService mElmyraService;
    public IElmyraServiceGestureListener mElmyraServiceGestureListener;
    public final IBinder mElmyraServiceListener;
    public final IBinder mToken;

    private final ServiceConnection mServiceConnection;

    protected ServiceAction(
            Context context, Executor executor, @Nullable List<FeedbackEffect> feedbackEffects) {
        super(executor, feedbackEffects);
        mContext = context;
        mToken = new Binder();
        mServiceConnection = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder service) {
                mElmyraService = IElmyraService.Stub.asInterface(service);
                if (mElmyraService == null) {
                    return;
                }
                try {
                    mElmyraService.registerServiceListener(mToken, mElmyraServiceListener);
                } catch (RemoteException e) {
                    Log.e(TAG, "Error registering listener", e);
                }
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                mElmyraService = null;
            }
        };
        mElmyraServiceListener =
                new IElmyraServiceListener.Stub() {
                    @Override
                    public void setListener(IBinder token, IBinder gestureListener) {
                        if (!checkSupportedCaller()) {
                            return;
                        }
                        IElmyraServiceGestureListener listener =
                                IElmyraServiceGestureListener.Stub.asInterface(gestureListener);
                        if (mElmyraServiceGestureListener == listener) {
                            return;
                        }
                        mElmyraServiceGestureListener = listener;
                        notifyListener();

                        if (token == null) {
                            return;
                        }
                        try {
                            if (listener != null) {
                                token.linkToDeath(ServiceAction.this, 0);
                            } else {
                                token.unlinkToDeath(ServiceAction.this, 0);
                            }
                        } catch (RemoteException e) {
                            Log.e(TAG, "RemoteException during linkToDeath", e);
                        } catch (NoSuchElementException ignored) {
                            // The remote client already went away.
                        }
                    }

                    @Override
                    public void triggerAction() {
                        if (checkSupportedCaller()) {
                            ServiceAction.this.triggerAction();
                        }
                    }
                };

        try {
            Intent intent = new Intent();
            intent.setComponent(new ComponentName(context, ElmyraServiceProxy.class));
            context.bindService(intent, mServiceConnection, Context.BIND_AUTO_CREATE);
        } catch (SecurityException e) {
            Log.e(TAG, "Unable to bind to ElmyraServiceProxy", e);
        }
    }

    @Override
    public void binderDied() {
        Log.w(TAG, "Binder died");
        mElmyraServiceGestureListener = null;
        notifyListener();
    }

    public abstract boolean checkSupportedCaller();

    @Override
    public final boolean isAvailable() {
        return mElmyraServiceGestureListener != null;
    }

    @Override
    public final void onProgress(float progress, int stage) {
        if (mElmyraServiceGestureListener == null) {
            return;
        }
        updateFeedbackEffects(progress, stage);
        try {
            mElmyraServiceGestureListener.onGestureProgress(progress, stage);
        } catch (RemoteException e) {
            Log.e(TAG, "Unable to send progress, setting listener to null", e);
            mElmyraServiceGestureListener = null;
            notifyListener();
        }
    }

    @Override
    public void onTrigger(@Nullable DetectionProperties detectionProperties) {
        if (mElmyraServiceGestureListener == null) {
            return;
        }
        triggerFeedbackEffects(detectionProperties);
        try {
            mElmyraServiceGestureListener.onGestureDetected();
        } catch (RemoteException e) {
            Log.e(TAG, "Unable to send onGestureDetected; removing listener", e);
            mElmyraServiceGestureListener = null;
            notifyListener();
        }
    }

    public void triggerAction() {}
}
