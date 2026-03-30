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

package com.google.android.systemui.elmyra.gates;

import com.android.systemui.res.R;

import java.util.Set;

/** Gate that blocks when the camera app is on-screen. */
public final class CameraVisibility extends Gate {
    public final android.app.IActivityManager mActivityManager;
    public final com.google.android.systemui.elmyra.actions.CameraAction mCameraAction;
    public final java.lang.String mCameraPackageName;
    public boolean mCameraShowing;
    public final Set<com.google.android.systemui.elmyra.actions.Action> mExceptions;
    public final Gate.Listener mGateListener;
    public final KeyguardVisibility mKeyguardGate;
    public final android.content.pm.PackageManager mPackageManager;
    public final PowerState mPowerState;
    public final android.app.TaskStackListener mTaskStackListener;
    public final java.util.concurrent.Executor mUpdateExecutor;

    public CameraVisibility(android.content.Context context,
            java.util.concurrent.Executor executor,
            com.google.android.systemui.elmyra.actions.CameraAction cameraAction,
            PowerState powerState,
            android.content.pm.PackageManager packageManager,
            KeyguardVisibility keyguardVisibility,
            Set<com.google.android.systemui.elmyra.actions.Action> exceptions) {
        super(executor);
        mCameraAction = cameraAction;
        mExceptions = exceptions;
        mPackageManager = packageManager;
        mActivityManager = android.app.ActivityManager.getService();
        mKeyguardGate = keyguardVisibility;
        mPowerState = powerState;
        mCameraPackageName =
                context.getResources().getString(R.string.elmyra_camera_app_package_name);
        mUpdateExecutor = executor;
        mGateListener = new Gate.Listener() {
            @Override
            public void onGateChanged(Gate gate) {
                mUpdateExecutor.execute(CameraVisibility.this::updateCameraShowing);
            }
        };
        mTaskStackListener = new android.app.TaskStackListener() {
            @Override
            public void onTaskStackChanged() {
                mUpdateExecutor.execute(CameraVisibility.this::updateCameraShowing);
            }
        };
        mKeyguardGate.setListener(mGateListener);
        mPowerState.setListener(mGateListener);
    }

    private void updateCameraShowing() {
        boolean cameraShowing = isCameraShowing();
        if (mCameraShowing != cameraShowing) {
            mCameraShowing = cameraShowing;
            notifyListener();
        }
    }

    @Override
    public boolean isBlocked() {
        for (com.google.android.systemui.elmyra.actions.Action action : mExceptions) {
            if (action.isAvailable()) {
                return false;
            }
        }
        return mCameraShowing && !mCameraAction.isAvailable();
    }

    public final boolean isCameraShowing() {
        java.util.List<android.app.ActivityManager.RunningTaskInfo> tasks;
        try {
            tasks = android.app.ActivityManager.getService().getTasks(1);
        } catch (android.os.RemoteException e) {
            android.util.Log.e("Elmyra/CameraVisibility", "unable to check task stack", e);
            return false;
        }
        if (tasks.isEmpty() || tasks.get(0).topActivity == null
                || !tasks.get(0).topActivity.getPackageName().equalsIgnoreCase(mCameraPackageName)) {
            return false;
        }
        boolean cameraProcessRunning = false;
        try {
            android.content.pm.UserInfo currentUser = mActivityManager.getCurrentUser();
            int userId = currentUser != null ? currentUser.id : 0;
            int uid = mPackageManager.getApplicationInfoAsUser(mCameraPackageName, 0, userId).uid;
            java.util.List<android.app.ActivityManager.RunningAppProcessInfo> runningProcesses =
                    mActivityManager.getRunningAppProcesses();
            if (runningProcesses != null) {
                for (android.app.ActivityManager.RunningAppProcessInfo processInfo : runningProcesses) {
                    if (processInfo.uid == uid
                            && processInfo.processName.equalsIgnoreCase(mCameraPackageName)) {
                        cameraProcessRunning = true;
                        break;
                    }
                }
            }
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return false;
        } catch (android.os.RemoteException e) {
            android.util.Log.e("Elmyra/CameraVisibility",
                    "Could not check camera foreground status", e);
            return false;
        }
        return cameraProcessRunning && !mPowerState.isBlocking();
    }

    @Override
    public void onActivate() {
        mKeyguardGate.activate();
        mPowerState.activate();
        mCameraShowing = isCameraShowing();
        try {
            mActivityManager.registerTaskStackListener(mTaskStackListener);
        } catch (android.os.RemoteException e) {
            android.util.Log.e("Elmyra/CameraVisibility",
                    "Could not register task stack listener", e);
        }
    }

    @Override
    public void onDeactivate() {
        mKeyguardGate.deactivate();
        mPowerState.deactivate();
        try {
            mActivityManager.unregisterTaskStackListener(mTaskStackListener);
        } catch (android.os.RemoteException e) {
            android.util.Log.e("Elmyra/CameraVisibility",
                    "Could not unregister task stack listener", e);
        }
    }
}
