package com.google.android.systemui.keyguard.domain.interactor;

import android.app.PendingIntent;

import com.android.systemui.keyguard.domain.interactor.KeyguardInteractor;
import com.google.android.systemui.keyguard.data.repository.AmbientIndicationRepository;
import com.google.android.systemui.keyguard.shared.AmbientIndicationMusic;
import com.google.android.systemui.keyguard.shared.ExtendedIndication;

import javax.inject.Inject;

import kotlinx.coroutines.flow.StateFlow;

public final class AmbientIndicationInteractor {
    public final AmbientIndicationRepository ambientIndicationRepository;
    public final StateFlow<AmbientIndicationMusic> ambientMusicState;
    public final KeyguardInteractor keyguardInteractor;
    public final StateFlow<String> reverseChargingMessage;
    public final StateFlow<String> wirelessChargingMessage;

    @Inject
    public AmbientIndicationInteractor(
            AmbientIndicationRepository ambientIndicationRepository,
            KeyguardInteractor keyguardInteractor) {
        this.ambientIndicationRepository = ambientIndicationRepository;
        this.keyguardInteractor = keyguardInteractor;
        this.ambientMusicState = ambientIndicationRepository.ambientMusic;
        this.reverseChargingMessage = ambientIndicationRepository.reverseChargingMessage;
        this.wirelessChargingMessage = ambientIndicationRepository.wirelessChargingMessage;
    }

    public final void hideAmbientMusic() {
        ambientIndicationRepository.ambientMusic.setValue(null);
        keyguardInteractor.setAmbientIndicationVisible(false);
    }

    public final void setAmbientMusic(
            CharSequence text,
            PendingIntent openIntent,
            PendingIntent favoritingIntent,
            Integer iconOverride,
            Boolean skipUnlock,
            String iconDescription,
            ExtendedIndication extendedIndication) {
        AmbientIndicationMusic ambientIndicationMusic = new AmbientIndicationMusic();
        ambientIndicationMusic.text = text;
        ambientIndicationMusic.openIntent = openIntent;
        ambientIndicationMusic.favoritingIntent = favoritingIntent;
        ambientIndicationMusic.iconOverride = iconOverride;
        ambientIndicationMusic.skipUnlock = skipUnlock;
        ambientIndicationMusic.iconDescription = iconDescription;
        ambientIndicationMusic.extendedIndication = extendedIndication;
        ambientIndicationRepository.ambientMusic.setValue(ambientIndicationMusic);
        keyguardInteractor.setAmbientIndicationVisible(true);
    }
}
