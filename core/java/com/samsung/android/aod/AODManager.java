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

package com.samsung.android.aod;

import android.content.Context;
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;
import android.view.Display;

import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class AODManager {

    public static final int AOD_MANAGER_VERSION = 4;
    public static final String AOD_PACKAGE_NAME = "com.samsung.android.app.aodservice";

    public static final int INTERVAL_100   = 0;
    public static final int INTERVAL_200   = 1;
    public static final int INTERVAL_500   = 2;
    public static final int INTERVAL_1000  = 3;
    public static final int INTERVAL_DEBUG = 999;

    public static final int ROTATE_0   = 0;
    public static final int ROTATE_90  = 1;
    public static final int ROTATE_180 = 2;
    public static final int ROTATE_270 = 3;

    public static final int TYPE_ACTIVE_ICON_IMAGE        = 1;
    public static final int TYPE_ACTIVE_ANALOG_IMAGE      = 2;
    public static final int TYPE_ACTIVE_DIGITAL_IMAGE     = 3;

    private static final String TAG = "AODManager";

    private static AODManager sInstance;

    Context mContext;
    private IAODManager mService;

    private final Object mAODCallbackLock = new Object();
    private final CopyOnWriteArrayList<AODCallbackDelegate> mAODCallbackDelegates =
            new CopyOnWriteArrayList<>();
    private AODDozeCallbackDelegate mAODDozeCallbackDelegate;

    // -------------------------------------------------------------------------
    // Public interfaces
    // -------------------------------------------------------------------------

    public interface AODChangeListener {
        void readyToScreenTurningOn();
    }

    public interface AODDozeCallback {
        void onDozeAcquired();
        void onDozeReleased();
        void onAODToastRequested(AODToast aodToast);
    }

    // -------------------------------------------------------------------------
    // Singleton / constructor
    // -------------------------------------------------------------------------

    public static AODManager getInstance(Context context) {
        if (sInstance != null) {
            return sInstance;
        }
        sInstance = new AODManager(context);
        return sInstance;
    }

    public AODManager(Context context) {
        mContext = context;
    }

    // -------------------------------------------------------------------------
    // Service access
    // -------------------------------------------------------------------------

    private IAODManager getService() {
        if (mService == null) {
            mService = IAODManager.Stub.asInterface(
                    ServiceManager.getService("AODManagerService"));
        }
        if (mService == null) {
            Log.wtf(TAG, "getService fail!");
        }
        return mService;
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    public boolean isAODState() {
        if (getService() == null) return false;
        try {
            return mService.isAODState();
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
            return false;
        }
    }

    public void updateAODTspRect(int left, int top, int right, int bottom) {
        if (getService() == null) return;
        try {
            mService.updateAODTspRect(left, top, right, bottom, AOD_PACKAGE_NAME);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    public void updateAODTspRect(int left, int top, int right, int bottom, String packageName) {
        if (getService() == null) return;
        try {
            mService.updateAODTspRect(left, top, right, bottom, packageName);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    public void updateAODNotiTspRect(int left, int top, int right, int bottom) {
        if (getService() == null) return;
        try {
            mService.updateAODNotiTspRect(left, top, right, bottom, AOD_PACKAGE_NAME);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    public void updateAODNotiTspRect(int left, int top, int right, int bottom, String packageName) {
        if (getService() == null) return;
        try {
            mService.updateAODNotiTspRect(left, top, right, bottom, packageName);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    public void setGripData(String data) {
        if (getService() == null) return;
        try {
            mService.setGripData(data);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    public boolean isSViewCoverBrightnessHigh() {
        if (getService() == null) return true;
        try {
            return mService.isSViewCoverBrightnessHigh();
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
            return true;
        }
    }

    public void addLogText(List<String> lines) {
        if (getService() == null) return;
        try {
            mService.addLogText(lines);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    public void writeAODCommand(String a, String b, String c, String d, String e) {
        if (getService() == null) return;
        try {
            mService.writeAODCommand(a, b, c, d, e);
        } catch (RemoteException ex) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(ex));
        }
    }

    public int setLiveClockInfo(int type, long a, long b, long c, long d,
            long e, long f, long g, long h) {
        if (getService() == null) return -1;
        try {
            return mService.setLiveClockInfo(type, a, b, c, d, e, f, g, h);
        } catch (RemoteException ex) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(ex));
            return -1;
        }
    }

    public void setLiveClockNeedle(byte[] data) {
        if (getService() == null) return;
        try {
            mService.setLiveClockNeedle(data);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    public String getActiveImageInfo() {
        if (getService() == null) return null;
        try {
            return mService.getActiveImageInfo();
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
            return null;
        }
    }

    public int setLiveClockImage(int type, int size, byte[] data, String tag) {
        if (getService() == null) return -1;
        try {
            return mService.setLiveClockImage(type, size, data, tag);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
            return -1;
        }
    }

    public int setLiveClockCommand(int a, int b, int c, int[] args) {
        if (getService() == null) return -1;
        try {
            return mService.setLiveClockCommand(a, b, c, args);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
            return -1;
        }
    }

    public String getAodActiveArea(boolean flag) {
        if (getService() == null) return "NG";
        try {
            return mService.getAodActiveArea(flag);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
            return "NG";
        }
    }

    public void readyToScreenTurningOn() {
        if (getService() == null) return;
        try {
            mService.readyToScreenTurningOn();
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    public void requestAODToast(AODToast aodToast) {
        if (getService() == null) return;
        try {
            mService.requestAODToast(mContext.getPackageName(), aodToast);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    // -------------------------------------------------------------------------
    // AODListener registration
    // -------------------------------------------------------------------------

    public void registerAODListener(AODListener listener) {
        if (getService() == null) return;
        if (listener == null) {
            Log.w(TAG, "registerAODListener : listener is null");
            return;
        }
        synchronized (mAODCallbackLock) {
            AODCallbackDelegate existing = findDelegate(listener);
            if (existing != null) {
                Log.w(TAG, "registerAODListener : listener already registered");
                return;
            }
            AODCallbackDelegate delegate = new AODCallbackDelegate(this, listener);
            mAODCallbackDelegates.add(delegate);
            try {
                mService.registerAODListener(delegate);
            } catch (RemoteException e) {
                Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
            }
        }
    }

    public void unregisterAODListener(AODListener listener) {
        if (getService() == null) return;
        if (listener == null) {
            Log.w(TAG, "unregisterAODListener : listener is null");
            return;
        }
        synchronized (mAODCallbackLock) {
            AODCallbackDelegate delegate = findDelegate(listener);
            if (delegate == null) {
                Log.w(TAG, "unregisterAODListener : cannot find the listener");
                return;
            }
            try {
                mService.unregisterAODListener(delegate);
                mAODCallbackDelegates.remove(delegate);
            } catch (RemoteException e) {
                Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
            }
        }
    }

    private AODCallbackDelegate findDelegate(AODListener listener) {
        Iterator<AODCallbackDelegate> it = mAODCallbackDelegates.iterator();
        while (it.hasNext()) {
            AODCallbackDelegate d = it.next();
            if (d.getListener() != null && d.getListener().equals(listener)) {
                return d;
            }
        }
        return null;
    }

    // -------------------------------------------------------------------------
    // AODDozeCallback registration
    // -------------------------------------------------------------------------

    public void registerAODDozeCallback(AODDozeCallback callback) {
        if (getService() == null) return;
        if (callback == null) {
            Log.w(TAG, "registerAODDozeCallback: callback is null");
            return;
        }
        if (mAODDozeCallbackDelegate != null) {
            Log.w(TAG, "registerAODDozeCallback: listener already registered");
            return;
        }
        mAODDozeCallbackDelegate = new AODDozeCallbackDelegate(this, callback);
        try {
            mService.registerAODDozeCallback(mAODDozeCallbackDelegate);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
    }

    public void unregisterAODDozeCallback(AODDozeCallback callback) {
        if (getService() == null) return;
        if (callback == null) {
            Log.w(TAG, "unregisterAODDozeCallback: callback is null");
            return;
        }
        if (mAODDozeCallbackDelegate == null) {
            Log.w(TAG, "unregisterAODDozeCallback: not registered yet");
            return;
        }
        try {
            mService.unregisterAODDozeCallback(mAODDozeCallbackDelegate);
        } catch (RemoteException e) {
            Log.w(TAG, "AODManagerService RuntimeException?\n" + Log.getStackTraceString(e));
        }
        mAODDozeCallbackDelegate = null;
    }

    // -------------------------------------------------------------------------
    // AODDozeLock
    // -------------------------------------------------------------------------

    public final class AODDozeLock {
        private final String mTag;
        private final String mPackageName;
        private final IBinder mToken = new Binder();
        private boolean mHeld;

        private AODDozeLock(String tag, String packageName) {
            mTag = tag;
            mPackageName = packageName;
        }

        public void acquire() {
            synchronized (mToken) {
                Display display = mContext.getDisplay();
                if (display == null) {
                    Log.d(TAG, "acquireDoze: display is null");
                    return;
                }
                int state = display.getState();
                if (state == Display.STATE_ON
                        || state == Display.STATE_DOZE
                        || state == Display.STATE_DOZE_SUSPEND) {
                    try {
                        mService.acquireDoze(mToken, mTag, mPackageName);
                    } catch (RemoteException e) {
                        Log.w(TAG, "AODDozeLock RuntimeException?\n" + Log.getStackTraceString(e));
                    }
                    mHeld = true;
                } else {
                    Log.d(TAG, "acquireDoze: skip due to state = " + state);
                }
            }
        }

        public void release() {
            synchronized (mToken) {
                Display display = mContext.getDisplay();
                if (display == null) {
                    Log.d(TAG, "release: display is null");
                    return;
                }
                int state = display.getState();
                if (state == Display.STATE_DOZE || state == Display.STATE_DOZE_SUSPEND) {
                    if (mHeld) {
                        try {
                            mService.releaseDoze(mToken);
                        } catch (RemoteException e) {
                            Log.w(TAG, "AODDozeLock RuntimeException?\n"
                                    + Log.getStackTraceString(e));
                        }
                        mHeld = false;
                    }
                } else {
                    Log.d(TAG, "releaseDoze: skip due to state = " + state);
                }
            }
        }

        public boolean isHeld() {
            synchronized (mToken) {
                return mHeld;
            }
        }

        public AODDozeLock newAODDozeLock(String tag) {
            return new AODDozeLock(tag, mContext.getOpPackageName());
        }
    }

    // -------------------------------------------------------------------------
    // Inner delegates
    // -------------------------------------------------------------------------

    private class AODCallbackDelegate extends IAODCallback.Stub {
        private final AODListener mListener;
        private final Handler mHandler;

        AODCallbackDelegate(AODManager manager, AODListener listener) {
            mListener = listener;
            mHandler = new Handler(manager.mContext.getMainLooper());
        }

        @Override
        public void onScreenTurningOn() {
            mHandler.postAtFrontOfQueue(() -> {
                if (mListener != null) {
                    mListener.onScreenTurningOn();
                }
            });
        }

        AODListener getListener() {
            return mListener;
        }
    }

    private class AODDozeCallbackDelegate extends IAODDozeCallback.Stub {
        private final WeakReference<AODDozeCallback> mCallback;
        private final Handler mHandler;

        AODDozeCallbackDelegate(AODManager manager, AODDozeCallback callback) {
            mHandler = new Handler(manager.mContext.getMainLooper());
            mCallback = new WeakReference<>(callback);
        }

        @Override
        public void onDozeAcquired() throws RemoteException {
            mHandler.post(() -> {
                AODDozeCallback cb = mCallback.get();
                if (cb != null) cb.onDozeAcquired();
            });
        }

        @Override
        public void onDozeReleased() throws RemoteException {
            mHandler.post(() -> {
                AODDozeCallback cb = mCallback.get();
                if (cb != null) cb.onDozeReleased();
            });
        }

        @Override
        public void onAODToastRequested(AODToast aodToast) throws RemoteException {
            mHandler.post(() -> {
                AODDozeCallback cb = mCallback.get();
                if (cb != null) cb.onAODToastRequested(aodToast);
            });
        }
    }
}
