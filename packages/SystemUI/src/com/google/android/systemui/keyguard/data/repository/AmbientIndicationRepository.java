package com.google.android.systemui.keyguard.data.repository;

import com.google.android.systemui.keyguard.shared.AmbientIndicationMusic;
import com.google.android.systemui.keyguard.shared.AmbientIndicationMusicStatus;

import javax.inject.Inject;

import kotlinx.coroutines.flow.MutableStateFlow;
import kotlinx.coroutines.flow.StateFlowKt;

public final class AmbientIndicationRepository {
    public final MutableStateFlow<AmbientIndicationMusic> ambientMusic =
            StateFlowKt.MutableStateFlow(null);
    public final MutableStateFlow<AmbientIndicationMusicStatus> ambientMusicStatus =
            StateFlowKt.MutableStateFlow(new AmbientIndicationMusicStatus(false, false));
    public final MutableStateFlow<String> reverseChargingMessage = StateFlowKt.MutableStateFlow("");
    public final MutableStateFlow<String> wirelessChargingMessage =
            StateFlowKt.MutableStateFlow("");

    @Inject
    public AmbientIndicationRepository() {}
}
