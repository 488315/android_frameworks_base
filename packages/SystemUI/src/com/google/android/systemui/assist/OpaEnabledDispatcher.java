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

package com.google.android.systemui.assist;

import android.content.Context;
import android.os.UserManager;
import android.util.Log;
import android.view.View;

import com.android.systemui.statusbar.phone.CentralSurfaces;
import com.android.systemui.statusbar.phone.CentralSurfacesImpl;

import dagger.Lazy;

import java.util.ArrayList;

import javax.inject.Inject;

/** Dispatches OPA enabled state to all registered layouts. */
public final class OpaEnabledDispatcher implements OpaEnabledListener {

    public final Lazy<CentralSurfaces> mCentralSurfacesLazy;

    @Inject
    public OpaEnabledDispatcher(Lazy<CentralSurfaces> centralSurfacesLazy) {
        mCentralSurfacesLazy = centralSurfacesLazy;
    }

    @Override
    public void onOpaEnabledReceived(Context context, boolean isOpaEligible,
            boolean isAgsaAssistant, boolean isOpaEnabled, boolean isLongPressHomeEnabled) {
        boolean opaEnabled = (isLongPressHomeEnabled && isOpaEligible && isAgsaAssistant)
                || UserManager.isDeviceInDemoMode(context);
        CentralSurfacesImpl centralSurfacesImpl =
                (CentralSurfacesImpl) mCentralSurfacesLazy.get();
        if (centralSurfacesImpl.getNavigationBarView() == null) {
            return;
        }
        ArrayList<?> views = centralSurfacesImpl.getNavigationBarView().getHomeButton().getViews();
        for (int i = 0; i < views.size(); i++) {
            OpaLayout opaLayout = (OpaLayout) ((View) views.get(i));
            Log.i("OpaLayout", "Setting opa enabled to " + opaEnabled);
            opaLayout.mOpaEnabled = opaEnabled;
            opaLayout.mOpaEnabledNeedsUpdate = false;
            opaLayout.updateOpaLayout();
        }
    }
}
