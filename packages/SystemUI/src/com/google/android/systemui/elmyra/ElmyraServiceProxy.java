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

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.Parcel;
import android.os.RemoteException;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/** Binder proxy that forwards service listener registrations to Elmyra clients. */
public class ElmyraServiceProxy extends Service {

    public final List<ElmyraServiceListener> mElmyraServiceListeners = new ArrayList<>();
    public final ServiceBinder mBinder = new ServiceBinder();

    public final class ElmyraServiceListener implements IBinder.DeathRecipient {
        public IElmyraServiceListener mListener;
        public IBinder mToken;

        @Override
        public void binderDied() {
            Log.w("Elmyra/ElmyraServiceProxy", "ElmyraServiceListener binder died");
            mToken = null;
            mListener = null;
        }
    }

    public final class ServiceBinder extends IElmyraService.Stub {

        @Override
        public boolean onTransact(int code, Parcel data, Parcel reply, int flags)
                throws RemoteException {
            if (code >= 1 && code <= 16777215) {
                data.enforceInterface("com.google.android.systemui.elmyra.IElmyraService");
            }
            if (code == 1) {
                IBinder token = data.readStrongBinder();
                IBinder listener = data.readStrongBinder();
                data.enforceNoDataAvail();
                enforceCallingOrSelfPermission(
                        "com.google.android.elmyra.permission.CONFIGURE_ASSIST_GESTURE",
                        "Must have com.google.android.elmyra.permission.CONFIGURE_ASSIST_GESTURE permission");
                try {
                    for (int i = mElmyraServiceListeners.size() - 1; i >= 0; i--) {
                        ElmyraServiceListener elmyraServiceListener = mElmyraServiceListeners.get(i);
                        if (elmyraServiceListener.mListener == null) {
                            mElmyraServiceListeners.remove(i);
                        } else {
                            elmyraServiceListener.mListener.setListener(token, listener);
                        }
                    }
                } catch (RemoteException e) {
                    Log.e("Elmyra/ElmyraServiceProxy", "Action isn't connected", e);
                }
                return true;
            } else if (code == 2) {
                enforceCallingOrSelfPermission(
                        "com.google.android.elmyra.permission.CONFIGURE_ASSIST_GESTURE",
                        "Must have com.google.android.elmyra.permission.CONFIGURE_ASSIST_GESTURE permission");
                try {
                    for (int i = mElmyraServiceListeners.size() - 1; i >= 0; i--) {
                        ElmyraServiceListener elmyraServiceListener = mElmyraServiceListeners.get(i);
                        if (elmyraServiceListener.mListener == null) {
                            mElmyraServiceListeners.remove(i);
                        } else {
                            elmyraServiceListener.mListener.triggerAction();
                        }
                    }
                } catch (RemoteException e) {
                    Log.e("Elmyra/ElmyraServiceProxy", "Error launching assistant", e);
                }
                return true;
            } else if (code == 3) {
                IBinder token = data.readStrongBinder();
                IBinder listener = data.readStrongBinder();
                data.enforceNoDataAvail();
                registerServiceListener(token, listener);
                return true;
            }
            return super.onTransact(code, data, reply, flags);
        }

        @Override
        public void registerServiceListener(IBinder token, IBinder listener) {
            enforceCallingOrSelfPermission(
                    "com.google.android.elmyra.permission.CONFIGURE_ASSIST_GESTURE",
                    "Must have com.google.android.elmyra.permission.CONFIGURE_ASSIST_GESTURE permission");
            if (token == null) {
                Log.e("Elmyra/ElmyraServiceProxy", "Binder token must not be null");
                return;
            }
            if (listener == null) {
                for (int i = 0; i < mElmyraServiceListeners.size(); i++) {
                    ElmyraServiceListener existing = mElmyraServiceListeners.get(i);
                    if (token.equals(existing.mToken)) {
                        if (existing.mToken != null) {
                            existing.mToken.unlinkToDeath(existing, 0);
                        }
                        mElmyraServiceListeners.remove(i);
                        return;
                    }
                }
                return;
            }

            IInterface localInterface =
                    listener.queryLocalInterface("com.google.android.systemui.elmyra.IElmyraServiceListener");
            IElmyraServiceListener serviceListener =
                    localInterface instanceof IElmyraServiceListener
                            ? (IElmyraServiceListener) localInterface
                            : IElmyraServiceListener.Stub.asInterface(listener);

            ElmyraServiceListener elmyraServiceListener = new ElmyraServiceListener();
            elmyraServiceListener.mToken = token;
            elmyraServiceListener.mListener = serviceListener;
            try {
                token.linkToDeath(elmyraServiceListener, 0);
            } catch (RemoteException e) {
                Log.e("Elmyra/ElmyraServiceProxy", "Unable to linkToDeath", e);
            }
            mElmyraServiceListeners.add(elmyraServiceListener);
        }
    }

    @Override
    public IBinder onBind(Intent intent) {
        return mBinder;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return 0;
    }
}
