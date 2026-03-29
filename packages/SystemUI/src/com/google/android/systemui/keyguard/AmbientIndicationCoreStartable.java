package com.google.android.systemui.keyguard;

import android.app.AlarmManager;
import android.content.Context;
import android.content.IntentFilter;
import android.os.UserHandle;

import com.android.keyguard.KeyguardUpdateMonitor;
import com.android.systemui.CoreStartable;
import com.android.systemui.user.domain.interactor.SelectedUserInteractor;
import com.google.android.systemui.ambientmusic.AmbientIndicationService;
import com.google.android.systemui.keyguard.domain.interactor.AmbientIndicationInteractor;

import javax.inject.Inject;

public final class AmbientIndicationCoreStartable implements CoreStartable {
    public final AlarmManager alarmManager;
    public final AmbientIndicationInteractor ambientIndicationInteractor;
    public final Context context;
    public final KeyguardUpdateMonitor keyguardUpdateMonitor;
    public final SelectedUserInteractor selectedUserInteractor;

    @Inject
    public AmbientIndicationCoreStartable(
            AlarmManager alarmManager,
            Context context,
            KeyguardUpdateMonitor keyguardUpdateMonitor,
            SelectedUserInteractor selectedUserInteractor,
            AmbientIndicationInteractor ambientIndicationInteractor) {
        this.context = context;
        this.alarmManager = alarmManager;
        this.selectedUserInteractor = selectedUserInteractor;
        this.ambientIndicationInteractor = ambientIndicationInteractor;
        this.keyguardUpdateMonitor = keyguardUpdateMonitor;
    }

    @Override
    public void start() {
        AmbientIndicationService service =
                new AmbientIndicationService(
                        alarmManager,
                        context,
                        keyguardUpdateMonitor,
                        selectedUserInteractor,
                        ambientIndicationInteractor);
        if (service.mStarted) {
            return;
        }
        service.mStarted = true;

        IntentFilter intentFilter = new IntentFilter();
        intentFilter.addAction(
                "com.google.android.ambientindication.action.AMBIENT_INDICATION_SHOW");
        intentFilter.addAction(
                "com.google.android.ambientindication.action.AMBIENT_INDICATION_EXPAND");
        intentFilter.addAction(
                "com.google.android.ambientindication.action.AMBIENT_INDICATION_HIDE");
        intentFilter.addAction(
                "com.google.android.ambientindication.action.UPDATE_QUICK_AFFORDANCE_STATE");

        context.registerReceiverAsUser(
                service,
                UserHandle.ALL,
                intentFilter,
                "com.google.android.ambientindication.permission.AMBIENT_INDICATION",
                null,
                2);
        keyguardUpdateMonitor.registerCallback(service.mCallback);
    }
}
