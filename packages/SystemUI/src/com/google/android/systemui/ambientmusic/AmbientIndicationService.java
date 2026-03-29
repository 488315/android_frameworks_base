package com.google.android.systemui.ambientmusic;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Log;

import com.android.keyguard.KeyguardUpdateMonitor;
import com.android.keyguard.KeyguardUpdateMonitorCallback;
import com.android.systemui.user.domain.interactor.SelectedUserInteractor;
import com.google.android.systemui.keyguard.domain.interactor.AmbientIndicationInteractor;
import com.google.android.systemui.keyguard.shared.AmbientIndicationMusicStatus;
import com.google.android.systemui.keyguard.shared.ExpandedIndicationData;
import com.google.android.systemui.keyguard.shared.ExtendedIndication;

public final class AmbientIndicationService extends BroadcastReceiver {
    private static final String TAG = "AmbientIndication";

    private final AlarmManager mAlarmManager;
    private final AmbientIndicationInteractor mAmbientIndicationInteractor;
    private final Context mContext;
    public final KeyguardUpdateMonitorCallback mCallback;
    private final KeyguardUpdateMonitor mKeyguardUpdateMonitor;
    private final SelectedUserInteractor mSelectedUserInteractor;
    public boolean mStarted;

    public AmbientIndicationService(
            AlarmManager alarmManager,
            Context context,
            KeyguardUpdateMonitor keyguardUpdateMonitor,
            SelectedUserInteractor selectedUserInteractor,
            AmbientIndicationInteractor ambientIndicationInteractor) {
        mAlarmManager = alarmManager;
        mContext = context;
        mKeyguardUpdateMonitor = keyguardUpdateMonitor;
        mSelectedUserInteractor = selectedUserInteractor;
        mAmbientIndicationInteractor = ambientIndicationInteractor;
        mCallback =
                new KeyguardUpdateMonitorCallback() {
                    @Override
                    public void onUserSwitchComplete(int userId) {
                        onUserSwitched();
                    }
                };
    }

    public int getCurrentUser() {
        return mSelectedUserInteractor.getSelectedUserId();
    }

    public boolean isForCurrentUser() {
        return getSendingUserId() == getCurrentUser() || getSendingUserId() == -1;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!isForCurrentUser()) {
            Log.i(TAG, "Suppressing ambient, not for this user.");
            return;
        }

        int version = intent.getIntExtra("com.google.android.ambientindication.extra.VERSION", 0);
        if (version != 1) {
            Log.e(
                    TAG,
                    "AmbientIndicationApi.EXTRA_VERSION is 1, but received an intent with version "
                            + version
                            + ", dropping intent.");
            return;
        }

        CharSequence text =
                intent.getCharSequenceExtra(
                        "com.google.android.ambientindication.extra.TEXT");
        PendingIntent openIntent =
                intent.getParcelableExtra("com.google.android.ambientindication.extra.OPEN_INTENT");
        PendingIntent favoritingIntent =
                intent.getParcelableExtra(
                        "com.google.android.ambientindication.extra.FAVORITING_INTENT");
        CharSequence songTitle =
                intent.getCharSequenceExtra(
                        "com.google.android.ambientindication.extra.SONG_TITLE");
        CharSequence artistName =
                intent.getCharSequenceExtra(
                        "com.google.android.ambientindication.extra.ARTIST_NAME");
        long ttlMillis =
                Math.min(
                        Math.max(
                                intent.getLongExtra(
                                        "com.google.android.ambientindication.extra.TTL_MILLIS",
                                        180000L),
                                0L),
                        180000L);

        String action = intent.getAction();
        if ("com.google.android.ambientindication.action.AMBIENT_INDICATION_HIDE".equals(action)) {
            mAlarmManager.cancel(mHideIndicationListener);
            mAmbientIndicationInteractor.hideAmbientMusic();
            Log.i(TAG, "Hiding ambient indication.");
            return;
        }

        if ("com.google.android.ambientindication.action.AMBIENT_INDICATION_SHOW".equals(action)) {
            boolean skipUnlock =
                    intent.getBooleanExtra(
                            "com.google.android.ambientindication.extra.SKIP_UNLOCK", false);
            int iconOverride =
                    intent.getIntExtra(
                            "com.google.android.ambientindication.extra.ICON_OVERRIDE", 0);
            String iconDescription =
                    intent.getStringExtra(
                            "com.google.android.ambientindication.extra.ICON_DESCRIPTION");
            boolean useExtendedInteraction =
                    intent.getBooleanExtra(
                            "com.google.android.ambientindication.extra.USE_EXTENDED_INTERACTION",
                            false);
            Log.i(TAG, "Using extended interaction: " + useExtendedInteraction);

            ExtendedIndication extendedIndication =
                    useExtendedInteraction
                            ? new ExtendedIndication(
                                    songTitle,
                                    artistName,
                                    intent.getParcelableExtra(
                                            "com.google.android.ambientindication.extra.EXPAND_INTENT"),
                                    intent.getBooleanExtra(
                                            "com.google.android.ambientindication.extra.IS_RECOGNITION_RESULT",
                                            false),
                                    intent.getBooleanExtra(
                                            "com.google.android.ambientindication.extra.IS_SONG_SEARCHING",
                                            false),
                                    null)
                            : null;

            mAmbientIndicationInteractor.setAmbientMusic(
                    text,
                    openIntent,
                    favoritingIntent,
                    Integer.valueOf(iconOverride),
                    Boolean.valueOf(skipUnlock),
                    iconDescription,
                    extendedIndication);
            mAlarmManager.setExact(
                    AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + ttlMillis,
                    TAG,
                    mHideIndicationListener,
                    null);
            Log.i(TAG, "Showing ambient indication.");
            return;
        }

        if ("com.google.android.ambientindication.action.UPDATE_QUICK_AFFORDANCE_STATE".equals(
                action)) {
            boolean isEnabled =
                    intent.getBooleanExtra(
                            "com.google.android.ambientindication.extra.IS_ENABLED", false);
            boolean isActive =
                    intent.getBooleanExtra(
                            "com.google.android.ambientindication.extra.IS_ACTIVE", false);
            Log.d(
                    TAG,
                    "Received ACTION_UPDATE_QUICK_AFFORDANCE_STATE: isEnabled="
                            + isEnabled
                            + ", isActive="
                            + isActive);
            mAmbientIndicationInteractor.ambientIndicationRepository.ambientMusicStatus.setValue(
                    new AmbientIndicationMusicStatus(isEnabled, isActive));
            return;
        }

        if ("com.google.android.ambientindication.action.AMBIENT_INDICATION_EXPAND".equals(action)) {
            String albumArtUriString =
                    intent.getStringExtra(
                            "com.google.android.ambientindication.extra.ALBUM_ART_URI");
            Uri albumArtUri = TextUtils.isEmpty(albumArtUriString) ? null : Uri.parse(albumArtUriString);
            boolean isFavorite =
                    intent.getBooleanExtra(
                            "com.google.android.ambientindication.extra.IS_FAVORITE", false);
            PendingIntent dmpIntent =
                    intent.getParcelableExtra("com.google.android.ambientindication.extra.DMP_INTENT");
            String dmpPackageName =
                    intent.getStringExtra(
                            "com.google.android.ambientindication.extra.DMP_PACKAGE_NAME");

            ExpandedIndicationData expandedIndicationData = new ExpandedIndicationData();
            expandedIndicationData.dmpIntent = dmpIntent;
            expandedIndicationData.dmpPackageName = dmpPackageName;
            expandedIndicationData.albumArtUri = albumArtUri;
            expandedIndicationData.isFavorite = Boolean.valueOf(isFavorite);

            mAmbientIndicationInteractor.setAmbientMusic(
                    text,
                    openIntent,
                    favoritingIntent,
                    0,
                    Boolean.FALSE,
                    "",
                    new ExtendedIndication(
                            songTitle,
                            artistName,
                            null,
                            Boolean.TRUE,
                            Boolean.FALSE,
                            expandedIndicationData));
            mAlarmManager.setExact(
                    AlarmManager.ELAPSED_REALTIME,
                    SystemClock.elapsedRealtime() + ttlMillis,
                    TAG,
                    mHideIndicationListener,
                    null);
            Log.i(TAG, "Showing expanded ambient indication.");
        }
    }

    public void onUserSwitched() {
        mAmbientIndicationInteractor.hideAmbientMusic();
    }

    private final AlarmManager.OnAlarmListener mHideIndicationListener =
            new AlarmManager.OnAlarmListener() {
                @Override
                public void onAlarm() {
                    mAmbientIndicationInteractor.hideAmbientMusic();
                }
            };
}
