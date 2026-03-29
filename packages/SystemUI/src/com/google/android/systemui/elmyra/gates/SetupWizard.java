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

/** Gate that blocks until setup wizard completion is observed. */
public final class SetupWizard extends Gate {
    public final com.android.systemui.statusbar.policy.DeviceProvisionedController
            mProvisionedController;
    public final com.android.systemui.statusbar.policy.DeviceProvisionedController.DeviceProvisionedListener
            mProvisionedListener;
    public final com.google.android.systemui.elmyra.actions.SettingsAction mSettingsAction;
    public boolean mSetupComplete;

    public SetupWizard(java.util.concurrent.Executor executor,
            com.android.systemui.statusbar.policy.DeviceProvisionedController provisionedController,
            com.google.android.systemui.elmyra.actions.SettingsAction settingsAction) {
        super(executor);
        mProvisionedController = provisionedController;
        mSettingsAction = settingsAction;
        mProvisionedListener =
                new com.android.systemui.statusbar.policy.DeviceProvisionedController.DeviceProvisionedListener() {
                    @Override
                    public void onDeviceProvisionedChanged() {
                        updateSetupComplete();
                    }

                    @Override
                    public void onUserSetupChanged() {
                        updateSetupComplete();
                    }
                };
    }

    private void updateSetupComplete() {
        com.android.systemui.statusbar.policy.DeviceProvisionedControllerImpl impl =
                (com.android.systemui.statusbar.policy.DeviceProvisionedControllerImpl)
                        mProvisionedController;
        boolean setupComplete = impl.deviceProvisioned.get() && impl.isCurrentUserSetup();
        if (setupComplete != mSetupComplete) {
            mSetupComplete = setupComplete;
            notifyListener();
        }
    }

    @Override
    public boolean isBlocked() {
        if (mSettingsAction.isAvailable()) {
            return false;
        }
        return !mSetupComplete;
    }

    @Override
    public void onActivate() {
        com.android.systemui.statusbar.policy.DeviceProvisionedControllerImpl impl =
                (com.android.systemui.statusbar.policy.DeviceProvisionedControllerImpl)
                        mProvisionedController;
        mSetupComplete = impl.deviceProvisioned.get() && impl.isCurrentUserSetup();
        impl.addCallback(mProvisionedListener);
    }

    @Override
    public void onDeactivate() {
        ((com.android.systemui.statusbar.policy.DeviceProvisionedControllerImpl)
                mProvisionedController).removeCallback(mProvisionedListener);
    }

    @Override
    public String toString() {
        com.android.systemui.statusbar.policy.DeviceProvisionedControllerImpl impl =
                (com.android.systemui.statusbar.policy.DeviceProvisionedControllerImpl)
                        mProvisionedController;
        return super.toString() + " [isDeviceProvisioned -> " + impl.deviceProvisioned.get()
                + "; isCurrentUserSetup -> " + impl.isCurrentUserSetup() + "]";
    }
}
