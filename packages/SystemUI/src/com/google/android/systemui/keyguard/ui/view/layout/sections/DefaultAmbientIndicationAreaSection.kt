package com.google.android.systemui.keyguard.ui.view.layout.sections

import android.view.ViewGroup
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import com.android.keyguard.KeyguardUpdateMonitor
import com.android.systemui.common.ui.domain.interactor.ConfigurationInteractor
import com.android.systemui.keyguard.domain.interactor.KeyguardInteractor
import com.android.systemui.keyguard.shared.model.KeyguardSection
import com.android.systemui.keyguard.ui.viewmodel.KeyguardRootViewModel
import com.android.systemui.res.R
import com.android.systemui.shade.NotificationPanelView
import com.google.android.systemui.ambientmusic.AmbientIndicationContainer
import com.google.android.systemui.keyguard.ui.binder.KeyguardAmbientIndicationAreaViewBinder
import com.google.android.systemui.keyguard.ui.viewmodel.KeyguardAmbientIndicationViewModel
import javax.inject.Inject
import kotlinx.coroutines.DisposableHandle

class DefaultAmbientIndicationAreaSection
@Inject
constructor(
    private val keyguardAmbientIndicationViewModel: KeyguardAmbientIndicationViewModel,
    private val keyguardInteractor: KeyguardInteractor,
    private val configurationInteractor: ConfigurationInteractor,
    private val keyguardRootViewModel: KeyguardRootViewModel,
    private val keyguardUpdateMonitor: KeyguardUpdateMonitor,
    private val notificationPanelView: NotificationPanelView,
) : KeyguardSection() {
    private var ambientIndicationAreaHandle: DisposableHandle? = null
    private var ambientIndicationContainer: AmbientIndicationContainer? = null

    override fun addViews(constraintLayout: ConstraintLayout) {
        val view =
            ambientIndicationContainer
                ?: notificationPanelView.findViewById<AmbientIndicationContainer>(
                    R.id.ambient_indication_container
                )

        ambientIndicationContainer = view
        val parent = view.parent as? ViewGroup
        if (parent != constraintLayout) {
            parent?.removeView(view)
            constraintLayout.addView(view)
        }
    }

    override fun bindData(constraintLayout: ConstraintLayout) {
        ambientIndicationAreaHandle?.dispose()
        ambientIndicationAreaHandle =
            KeyguardAmbientIndicationAreaViewBinder.bind(
                constraintLayout,
                keyguardAmbientIndicationViewModel,
                keyguardInteractor,
                configurationInteractor,
                keyguardRootViewModel,
            )
    }

    override fun applyConstraints(constraintSet: ConstraintSet) {
        constraintSet.constrainWidth(
            R.id.ambient_indication_container,
            ViewGroup.LayoutParams.MATCH_PARENT,
        )

        if (!keyguardUpdateMonitor.isUdfpsSupported) {
            constraintSet.constrainHeight(
                R.id.ambient_indication_container,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            constraintSet.connect(
                R.id.ambient_indication_container,
                ConstraintSet.BOTTOM,
                R.id.device_entry_icon_view,
                ConstraintSet.TOP,
            )
        } else {
            constraintSet.constrainHeight(
                R.id.ambient_indication_container,
                0,
            )
            constraintSet.connect(
                R.id.ambient_indication_container,
                ConstraintSet.TOP,
                R.id.device_entry_icon_view,
                ConstraintSet.BOTTOM,
            )
            constraintSet.connect(
                R.id.ambient_indication_container,
                ConstraintSet.BOTTOM,
                R.id.keyguard_indication_area,
                ConstraintSet.TOP,
            )
        }

        constraintSet.connect(
            R.id.ambient_indication_container,
            ConstraintSet.START,
            ConstraintSet.PARENT_ID,
            ConstraintSet.START,
        )
        constraintSet.connect(
            R.id.ambient_indication_container,
            ConstraintSet.END,
            ConstraintSet.PARENT_ID,
            ConstraintSet.END,
        )
    }

    override fun removeViews(constraintLayout: ConstraintLayout) {
        ambientIndicationAreaHandle?.dispose()
        ambientIndicationAreaHandle = null
        ambientIndicationContainer?.let { view ->
            if (view.parent == constraintLayout) {
                constraintLayout.removeView(view)
            }
        }
    }
}
