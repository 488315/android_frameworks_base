package com.google.android.systemui.keyguard.ui.binder

import android.graphics.Rect
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.android.app.tracing.coroutines.launchTraced as launch
import com.android.systemui.common.ui.domain.interactor.ConfigurationInteractor
import com.android.systemui.keyguard.domain.interactor.KeyguardInteractor
import com.android.systemui.keyguard.shared.model.DozeStateModel
import com.android.systemui.keyguard.ui.viewmodel.KeyguardRootViewModel
import com.android.systemui.lifecycle.repeatWhenAttached
import com.android.systemui.res.R
import com.google.android.systemui.ambientmusic.AmbientIndicationContainer
import com.google.android.systemui.keyguard.ui.viewmodel.KeyguardAmbientIndicationViewModel
import kotlinx.coroutines.DisposableHandle
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

object KeyguardAmbientIndicationAreaViewBinder {
    fun bind(
        view: ViewGroup,
        viewModel: KeyguardAmbientIndicationViewModel,
        keyguardInteractor: KeyguardInteractor,
        configurationInteractor: ConfigurationInteractor,
        rootViewModel: KeyguardRootViewModel,
    ): DisposableHandle {
        val ambientIndicationArea =
            view.requireViewById<AmbientIndicationContainer>(R.id.ambient_indication_container)

        return ambientIndicationArea.repeatWhenAttached {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch("$TAG#translationX") {
                    viewModel.indicationAreaTranslationX.collect {
                        ambientIndicationArea.translationX = it
                    }
                }

                launch("$TAG#translationY") {
                    viewModel.indicationAreaTranslationY.collect {
                        ambientIndicationArea.translationY = it
                    }
                }

                launch("$TAG#ambientMusic") {
                    viewModel.ambientIndicationMusicState.collect { ambientIndicationMusic ->
                        if (ambientIndicationMusic == null) {
                            ambientIndicationArea.setAmbientMusic(
                                null,
                                null,
                                null,
                                0,
                                false,
                                null,
                                null,
                            )
                        } else {
                            ambientIndicationArea.setAmbientMusic(
                                ambientIndicationMusic.text,
                                ambientIndicationMusic.openIntent,
                                ambientIndicationMusic.favoritingIntent,
                                ambientIndicationMusic.iconOverride ?: 0,
                                ambientIndicationMusic.skipUnlock == true,
                                ambientIndicationMusic.iconDescription,
                                ambientIndicationMusic.extendedIndication,
                            )
                        }
                    }
                }

                launch("$TAG#reverseCharging") {
                    viewModel.reverseChargingMessage.distinctUntilChanged().collect {
                        ambientIndicationArea.setReverseChargingMessage(it)
                    }
                }

                launch("$TAG#wirelessCharging") {
                    viewModel.wirelessChargingMessage.distinctUntilChanged().collect {
                        ambientIndicationArea.setWirelessChargingMessage(it)
                    }
                }

                launch("$TAG#dozeTransition") {
                    keyguardInteractor.dozeTransitionModel.collect { dozeTransition ->
                        if (
                            dozeTransition.from == DozeStateModel.INITIALIZED &&
                                dozeTransition.to == DozeStateModel.DOZE_AOD
                        ) {
                            ambientIndicationArea.restoreToCollapsedState()
                        }
                    }
                }

                launch("$TAG#configuration") {
                    configurationInteractor.configurationValues.collect { configuration ->
                        ambientIndicationArea.updateContainerWidthOnFoldableDevice(
                            configuration.screenWidthDp,
                            configuration.smallestScreenWidthDp,
                        )
                    }
                }

                launch("$TAG#tapOutside") {
                    rootViewModel.lastRootViewTapPosition.filterNotNull().collect { point ->
                        if (ambientIndicationArea.isVisible) {
                            val hitRect = Rect()
                            ambientIndicationArea.getHitRect(hitRect)
                            if (!hitRect.contains(point.x, point.y)) {
                                ambientIndicationArea.restoreToCollapsedState()
                            }
                        }
                    }
                }
            }
        }
    }

    private const val TAG = "KeyguardAmbientIndicationAreaViewBinder"
}
