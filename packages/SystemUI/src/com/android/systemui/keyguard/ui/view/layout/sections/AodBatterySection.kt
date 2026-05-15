/*
 * Copyright (C) 2025 The Android Open Source Project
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

package com.android.systemui.keyguard.ui.view.layout.sections

import android.content.Context
import android.database.ContentObserver
import android.os.UserHandle
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.constraintlayout.widget.ConstraintSet.BOTTOM
import androidx.constraintlayout.widget.ConstraintSet.END
import androidx.constraintlayout.widget.ConstraintSet.PARENT_ID
import androidx.constraintlayout.widget.ConstraintSet.TOP
import androidx.compose.ui.platform.ComposeView
import com.android.systemui.keyguard.shared.model.KeyguardSection
import com.android.systemui.res.R
import com.android.systemui.shade.ShadeDisplayAware
import com.android.systemui.shade.domain.interactor.ShadeModeInteractor
import com.android.systemui.statusbar.notification.promoted.PromotedNotificationUi
import com.android.systemui.statusbar.pipeline.battery.ui.binder.UnifiedBatteryViewBinder
import com.android.systemui.statusbar.pipeline.battery.ui.viewmodel.BatteryViewModel
import com.android.systemui.statusbar.phone.domain.interactor.ShadeDarkIconInteractor
import com.android.systemui.util.settings.SecureSettings
import javax.inject.Inject

/** Shows the battery icon on Always-On Display when the user enables the setting. */
class AodBatterySection
@Inject
constructor(
    @ShadeDisplayAware private val context: Context,
    private val batteryViewModelFactory: BatteryViewModel.BasedOnUserSetting.Factory,
    private val shadeDarkIconInteractor: ShadeDarkIconInteractor,
    private val secureSettings: SecureSettings,
    private val shadeModeInteractor: ShadeModeInteractor,
) : KeyguardSection() {

    private val batteryId = R.id.battery_meter_composable_view
    private lateinit var batteryView: ComposeView
    private var settingObserver: ContentObserver? = null

    override fun addViews(constraintLayout: ConstraintLayout) {
        batteryView = ComposeView(context).apply {
            id = batteryId
            visibility = View.INVISIBLE
        }
        constraintLayout.addView(batteryView)
    }

    override fun bindData(constraintLayout: ConstraintLayout) {
        // Register observer for setting changes so layout can update when user toggles it.
        settingObserver?.let { secureSettings.unregisterContentObserverSync(it) }
        settingObserver = object : ContentObserver(null) {
            override fun onChange(selfChange: Boolean) {
                // Re-evaluate constraints / visibility on change
                constraintLayout.post { constraintLayout.requestLayout() }
            }
        }
        secureSettings.registerContentObserverForUserSync(
            SHOW_AOD_ELEMENTS_SETTING,
            false,
            settingObserver!!,
            UserHandle.USER_ALL,
        )

        // Bind the unified battery composable into this view.
        UnifiedBatteryViewBinder.bind(
            batteryView,
            batteryViewModelFactory,
            shadeDarkIconInteractor.isShadeAreaDark,
        )
    }

    override fun applyConstraints(constraintSet: ConstraintSet) {
        val bottomMargin =
            context.resources.getDimensionPixelSize(R.dimen.keyguard_status_view_bottom_margin)
        val horizontalMargin =
            context.resources.getDimensionPixelSize(
                com.android.systemui.customization.clocks.R.dimen.status_view_margin_horizontal
            )

        val isVisibleSetting = secureSettings.getInt(SHOW_AOD_ELEMENTS_SETTING, 0) != 0

        constraintSet.apply {
            if (PromotedNotificationUi.isEnabled) {
                connect(batteryId, TOP, AodPromotedNotificationSection.viewId, BOTTOM, bottomMargin)
            } else {
                connect(batteryId, TOP, R.id.smart_space_barrier_bottom, BOTTOM, bottomMargin)
            }

            setGoneMargin(batteryId, BOTTOM, bottomMargin)
            setVisibility(batteryId, if (isVisibleSetting) View.VISIBLE else View.GONE)

            // Align to end of parent similar to notification icons
            connect(batteryId, END, PARENT_ID, END, horizontalMargin)
            // Let the view size itself
        }
    }

    override fun removeViews(constraintLayout: ConstraintLayout) {
        settingObserver?.let { secureSettings.unregisterContentObserverSync(it) }
        constraintLayout.removeView(batteryView)
    }

    companion object {
        const val SHOW_AOD_ELEMENTS_SETTING = "show_aod_elements"
    }
}
