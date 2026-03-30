package com.google.android.systemui.ambientmusic;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;

import com.android.app.animation.Interpolators;
import com.android.keyguard.KeyguardUpdateMonitor;
import com.android.systemui.AutoReinflateContainer;
import com.android.systemui.Dependency;
import com.android.systemui.doze.DozeReceiver;
import com.android.systemui.graphics.ImageLoader;
import com.android.systemui.media.NotificationMediaManager;
import com.android.systemui.plugins.ActivityStarter;
import com.android.systemui.plugins.FalsingManager;
import com.android.systemui.plugins.statusbar.StatusBarStateController;
import com.android.systemui.power.domain.interactor.PowerInteractor;
import com.android.systemui.res.R;
import com.android.systemui.statusbar.StatusBarState;
import com.android.systemui.util.concurrency.DelayableExecutor;
import com.android.systemui.util.wakelock.DelayedWakeLock;
import com.android.systemui.util.wakelock.WakeLock;
import com.google.android.systemui.keyguard.shared.ExpandedIndicationData;
import com.google.android.systemui.keyguard.shared.ExtendedIndication;

import java.util.Objects;
import java.util.concurrent.Executor;

public class AmbientIndicationContainer extends AutoReinflateContainer
        implements DozeReceiver,
                StatusBarStateController.StateListener,
                NotificationMediaManager.MediaListener,
                com.android.systemui.plugins.BcSmartspaceDataPlugin.SmartspaceTargetListener {

    private static final String TAG = "AmbientIndication";

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Rect mIconBounds = new Rect();
    private final LruCache<String, Drawable> mMusicAppIconCache = new LruCache<>(5);

    private ActivityStarter mActivityStarter;
    private FalsingManager mFalsingManager;
    private PowerInteractor mPowerInteractor;
    private DelayedWakeLock.Factory mDelayedWakeLockFactory;
    private KeyguardUpdateMonitor mKeyguardUpdateMonitor;
    private NotificationMediaManager mNotificationMediaManager;
    private StatusBarStateController mStatusBarStateController;
    @Nullable private ImageLoader mImageLoader;
    @Nullable private Executor mBackgroundExecutor;
    @Nullable private DelayableExecutor mMainDelayableExecutor;
    @Nullable private WakeLock mWakeLock;

    private ConstraintLayout mAmbientIndicationContainer;
    private LinearLayout mAmbientIndicationInfoContainer;
    private ImageView mAmbientIndicationContainerBackground;
    private FrameLayout mAmbientIndicationWrapperContainer;
    private FrameLayout mAmbientIndicationExtendedContainer;
    private LinearLayout mAmbientIndicationCollapsedContainer;
    private ImageView mIconView;
    private FrameLayout mAmbientIndicationTextContainer;
    private LinearLayout mRealTextSet;
    private LinearLayout mTempTextSet;
    private TextView mTextView;
    private TextView mTextViewExtended;
    private TextView mTempTextView;
    private TextView mTempTextViewExtended;
    private LinearLayout mAmbientIndicationActionContainer;
    private FrameLayout mAmbientIndicationLikeContainer;
    private FrameLayout mAmbientIndicationPlayContainer;
    private ImageView mAmbientIndicationLikeIcon;
    private ImageView mAmbientIndicationPlayIcon;
    private ImageView mDockedTopIcon;

    private Drawable mAmbientIconOverride;
    private Drawable mAmbientMusicNoteIcon;
    private Drawable mAmbientMusicAnimation;
    private Drawable mReverseChargingAnimation;
    private CharSequence mAmbientMusicText;
    private CharSequence mReverseChargingMessage;
    private CharSequence mWirelessChargingMessage;
    private String mIconDescription;
    private PendingIntent mOpenIntent;
    private PendingIntent mFavoritingIntent;
    private ExtendedIndication mExtendedIndication;
    private int mIconOverride = -1;
    private int mIndicationTextMode;
    private int mStatusBarState;
    private int mMediaPlaybackState;
    private int mTextColor;
    private boolean mAmbientSkipUnlock;
    private boolean mDozing;
    private boolean mIsCurrentlyInExpandedState;
    private boolean mUsingExtendedIndication;

    public AmbientIndicationContainer(Context context, AttributeSet attrs) {
        super(context, attrs);
        addInflateListener(this::onInflated);
        resolveDependencies();
    }

    private void resolveDependencies() {
        mActivityStarter = maybeGet(ActivityStarter.class);
        mFalsingManager = maybeGet(FalsingManager.class);
        mPowerInteractor = maybeGet(PowerInteractor.class);
        mDelayedWakeLockFactory = maybeGet(DelayedWakeLock.Factory.class);
        mKeyguardUpdateMonitor = maybeGet(KeyguardUpdateMonitor.class);
        mNotificationMediaManager = maybeGet(NotificationMediaManager.class);
        mStatusBarStateController = maybeGet(StatusBarStateController.class);
        mImageLoader = maybeGet(ImageLoader.class);
        mBackgroundExecutor = maybeGet(Executor.class);
        mMainDelayableExecutor = maybeGet(DelayableExecutor.class);
    }

    @Nullable
    private static <T> T maybeGet(Class<T> clazz) {
        try {
            return Dependency.get(clazz);
        } catch (Throwable t) {
            return null;
        }
    }

    private void onInflated(View view) {
        resolveDependencies();
        bindViews(view);
    }

    private void bindViews(View view) {
        mAmbientIndicationContainer = (ConstraintLayout) view;
        mAmbientIndicationInfoContainer = view.findViewById(R.id.ambient_indication_info_container);
        mAmbientIndicationWrapperContainer =
                view.findViewById(R.id.ambient_indication_wrapper_container);
        mAmbientIndicationContainerBackground =
                view.findViewById(R.id.ambient_indication_container_background);
        mAmbientIndicationExtendedContainer =
                view.findViewById(R.id.ambient_indication_extended_container);
        mAmbientIndicationCollapsedContainer =
                view.findViewById(R.id.ambient_indication_collapsed_container);
        mIconView = view.findViewById(R.id.ambient_indication_icon);
        mAmbientIndicationTextContainer = view.findViewById(R.id.ambient_indication_text_container);
        mRealTextSet = view.findViewById(R.id.text_set_real);
        mTempTextSet = view.findViewById(R.id.text_set_temp);
        mTextView = view.findViewById(R.id.ambient_indication_text);
        mTextViewExtended = view.findViewById(R.id.ambient_indication_text_extended);
        mTempTextView = view.findViewById(R.id.ambient_indication_text_temp);
        mTempTextViewExtended = view.findViewById(R.id.ambient_indication_text_extended_temp);
        mAmbientIndicationActionContainer =
                view.findViewById(R.id.ambient_indication_action_container);
        mAmbientIndicationLikeContainer = view.findViewById(R.id.ambient_indication_like_container);
        mAmbientIndicationPlayContainer = view.findViewById(R.id.ambient_indication_play_container);
        mAmbientIndicationLikeIcon = view.findViewById(R.id.ambient_indication_like_icon);
        mAmbientIndicationPlayIcon = view.findViewById(R.id.ambient_indication_play_icon);
        mDockedTopIcon = view.findViewById(R.id.docked_top_icon);

        if (mKeyguardUpdateMonitor != null && mKeyguardUpdateMonitor.isUdfpsSupported()) {
            applyConstraintSet(R.xml.ambient_indication_inner_downwards);
        } else {
            applyConstraintSet(R.xml.ambient_indication_inner_upwards);
        }

        if (mEnabledExtendedInteraction()) {
            Context context = getContext();
            android.content.res.Configuration configuration = context.getResources().getConfiguration();
            updateContainerWidthOnFoldableDevice(
                    configuration.screenWidthDp, configuration.smallestScreenWidthDp);
        }

        if (mTextView != null) {
            mTextColor = mTextView.getCurrentTextColor();
            mTextView.setOnClickListener(v -> onTextClick());
        }
        if (mIconView != null) {
            mIconView.setOnClickListener(v -> onTextClick());
        }
        if (mAmbientIndicationCollapsedContainer != null) {
            mAmbientIndicationCollapsedContainer.setOnClickListener(v -> onTextClick());
        }
        if (mAmbientIndicationLikeContainer != null) {
            mAmbientIndicationLikeContainer.setOnClickListener(v -> onLikeClick());
        }
        if (mAmbientIndicationPlayContainer != null) {
            mAmbientIndicationPlayContainer.setOnClickListener(v -> onPlayClick());
        }
        if (mAmbientIndicationExtendedContainer != null) {
            mAmbientIndicationExtendedContainer.setOnClickListener(v -> onTextClick());
        }

        updateColors();
        updatePill();
    }

    private void applyConstraintSet(int constraintSetRes) {
        if (mAmbientIndicationContainer == null) {
            return;
        }
        ConstraintSet constraintSet = new ConstraintSet();
        constraintSet.load(getContext(), constraintSetRes);
        constraintSet.applyTo(mAmbientIndicationContainer);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        resolveDependencies();
        if (mStatusBarStateController != null) {
            mStatusBarStateController.addCallback(this);
        }
        if (mNotificationMediaManager != null) {
            mNotificationMediaManager.addCallback(this);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (mStatusBarStateController != null) {
            mStatusBarStateController.removeCallback(this);
        }
        if (mNotificationMediaManager != null) {
            mNotificationMediaManager.removeCallback(this);
        }
    }

    public WakeLock createWakeLock() {
        resolveDependencies();
        if (mWakeLock != null) {
            return mWakeLock;
        }
        if (mDelayedWakeLockFactory != null) {
            mWakeLock = mDelayedWakeLockFactory.create(TAG);
            return mWakeLock;
        }
        mWakeLock = WakeLock.createPartial(getContext(), null, TAG);
        return mWakeLock;
    }

    public void setAmbientMusic(
            CharSequence text,
            PendingIntent openIntent,
            PendingIntent favoritingIntent,
            int iconOverride,
            boolean skipUnlock,
            String iconDescription,
            ExtendedIndication extendedIndication) {
        if (Objects.equals(mAmbientMusicText, text)
                && Objects.equals(mOpenIntent, openIntent)
                && Objects.equals(mFavoritingIntent, favoritingIntent)
                && mIconOverride == iconOverride
                && Objects.equals(mIconDescription, iconDescription)
                && mAmbientSkipUnlock == skipUnlock
                && Objects.equals(mExtendedIndication, extendedIndication)) {
            return;
        }
        mAmbientMusicText = text;
        mOpenIntent = openIntent;
        mFavoritingIntent = favoritingIntent;
        mIconOverride = iconOverride;
        mAmbientSkipUnlock = skipUnlock;
        mIconDescription = iconDescription;
        mExtendedIndication = extendedIndication;
        mUsingExtendedIndication = extendedIndication != null;

        if (mUsingExtendedIndication
                && extendedIndication != null
                && extendedIndication.expandedIndicationData != null
                && extendedIndication.expandedIndicationData.albumArtUri != null) {
            updateArtwork(extendedIndication.expandedIndicationData);
        } else if (mAmbientIndicationContainerBackground != null) {
            mAmbientIndicationContainerBackground.setImageDrawable(null);
            mAmbientIndicationContainerBackground.setVisibility(View.GONE);
            AmbientIndicationArtworkHelper.lastArtworkResult = null;
        }

        switch (iconOverride) {
            case 3:
                mAmbientIconOverride = getContext().getDrawable(R.drawable.ic_now_playing_music_off);
                break;
            case 5:
                mAmbientIconOverride = getContext().getDrawable(R.drawable.ic_now_playing_favorite);
                break;
            case 6:
                mAmbientIconOverride =
                        getContext().getDrawable(R.drawable.ic_now_playing_heart_minus);
                break;
            default:
                mAmbientIconOverride = null;
                break;
        }
        updatePill();
    }

    private void updateArtwork(ExpandedIndicationData expandedIndicationData) {
        if (mImageLoader == null || mAmbientIndicationContainerBackground == null) {
            return;
        }
        int width = mAmbientIndicationExtendedContainer != null
                ? Math.max(mAmbientIndicationExtendedContainer.getWidth(), 1)
                : getResources().getDisplayMetrics().widthPixels;
        int height = mAmbientIndicationExtendedContainer != null
                ? Math.max(mAmbientIndicationExtendedContainer.getHeight(), 1)
                : getResources().getDimensionPixelSize(R.dimen.ambient_indication_icon_size);
        Drawable artwork =
                mImageLoader.loadDrawableSync(
                        new ImageLoader.Uri(expandedIndicationData.albumArtUri),
                        width,
                        height,
                        ImageDecoder.ALLOCATOR_DEFAULT);
        if (artwork != null) {
            AmbientIndicationArtworkHelper.ArtworkResult result =
                    new AmbientIndicationArtworkHelper.ArtworkResult();
            result.albumArtUri = expandedIndicationData.albumArtUri;
            result.artwork = artwork;
            AmbientIndicationArtworkHelper.lastArtworkResult = result;
            mAmbientIndicationContainerBackground.setImageDrawable(artwork);
            mAmbientIndicationContainerBackground.setVisibility(View.VISIBLE);
        }
    }

    private void onLikeClick() {
        if (mFalsingManager != null && mFalsingManager.isFalseTap(1)) {
            return;
        }
        if (mFavoritingIntent != null) {
            wakeUpIfDozing();
            sendBroadcastWithoutDismissingKeyguard(mFavoritingIntent);
        }
    }

    private void onPlayClick() {
        if (mFalsingManager != null && mFalsingManager.isFalseTap(1)) {
            return;
        }
        if (mExtendedIndication == null
                || mExtendedIndication.expandedIndicationData == null
                || mExtendedIndication.expandedIndicationData.dmpIntent == null) {
            return;
        }
        wakeUpIfDozing();
        sendBroadcastWithoutDismissingKeyguard(mExtendedIndication.expandedIndicationData.dmpIntent);
    }

    public static void sendBroadcastWithoutDismissingKeyguard(PendingIntent pendingIntent) {
        if (pendingIntent == null || pendingIntent.isActivity()) {
            return;
        }
        try {
            pendingIntent.send();
        } catch (PendingIntent.CanceledException e) {
            android.util.Log.w(TAG, "Sending intent failed: " + e);
        }
    }

    private void wakeUpIfDozing() {
        if (mPowerInteractor != null) {
            mPowerInteractor.wakeUpIfDozing("AMBIENT_MUSIC_CLICK", 4);
        }
    }

    private void onTextClick() {
        if (mFalsingManager != null && mFalsingManager.isFalseTap(1)) {
            return;
        }
        if (mFavoritingIntent != null && mUsingExtendedIndication && !mIsCurrentlyInExpandedState) {
            onLikeClick();
            return;
        }
        if (mOpenIntent == null) {
            return;
        }
        wakeUpIfDozing();
        if (mAmbientSkipUnlock) {
            sendBroadcastWithoutDismissingKeyguard(mOpenIntent);
            return;
        }
        if (mActivityStarter != null) {
            mActivityStarter.startPendingIntentDismissingKeyguard(mOpenIntent);
        } else {
            sendBroadcastWithoutDismissingKeyguard(mOpenIntent);
        }
    }

    @Override
    public void dozeTimeTick() {
        updatePill();
    }

    @Override
    public void onDozingChanged(boolean isDozing) {
        mDozing = isDozing;
        updateColors();
        updateVisibility();
    }

    @Override
    public void onStateChanged(int state) {
        mStatusBarState = state;
        updateVisibility();
    }

    @Override
    public void onPrimaryMetadataOrStateChanged(
            @Nullable android.media.MediaMetadata mediaMetadata, int playbackState) {
        if (mMediaPlaybackState != playbackState) {
            mMediaPlaybackState = playbackState;
            if (NotificationMediaManager.isPlayingState(playbackState)) {
                setAmbientMusic(null, null, null, 0, false, null, null);
            }
        }
    }

    @Override
    public void onSmartspaceTargetsUpdated(java.util.List list) {}

    private void updateVisibility() {
        boolean visible = mStatusBarState == StatusBarState.KEYGUARD
                && (!TextUtils.isEmpty(mAmbientMusicText)
                        || !TextUtils.isEmpty(mReverseChargingMessage)
                        || !TextUtils.isEmpty(mWirelessChargingMessage)
                        || isExtendedIndicationRecognitionResult());
        setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    public void setReverseChargingMessage(@Nullable String reverseChargingMessage) {
        if (Objects.equals(mReverseChargingMessage, reverseChargingMessage)
                && TextUtils.isEmpty(mWirelessChargingMessage)) {
            return;
        }
        mWirelessChargingMessage = null;
        mReverseChargingMessage = reverseChargingMessage;
        updatePill();
    }

    public void setWirelessChargingMessage(@Nullable String wirelessChargingMessage) {
        if (Objects.equals(mWirelessChargingMessage, wirelessChargingMessage)
                && TextUtils.isEmpty(mReverseChargingMessage)) {
            return;
        }
        mReverseChargingMessage = null;
        mWirelessChargingMessage = wirelessChargingMessage;
        updatePill();
    }

    private void updateColors() {
        if (mTextView == null) {
            return;
        }
        int targetColor = mDozing ? Color.WHITE : mTextColor;
        mTextView.setTextColor(targetColor);
        if (mTextViewExtended != null) {
            mTextViewExtended.setTextColor(targetColor);
        }
        if (mTempTextView != null) {
            mTempTextView.setTextColor(targetColor);
        }
        if (mTempTextViewExtended != null) {
            mTempTextViewExtended.setTextColor(targetColor);
        }
        if (mIconView != null) {
            mIconView.setImageTintList(android.content.res.ColorStateList.valueOf(targetColor));
        }
        if (mAmbientIndicationLikeIcon != null) {
            mAmbientIndicationLikeIcon.setImageTintList(
                    android.content.res.ColorStateList.valueOf(targetColor));
        }
        if (mAmbientIndicationPlayIcon != null) {
            mAmbientIndicationPlayIcon.setImageTintList(
                    android.content.res.ColorStateList.valueOf(targetColor));
        }
    }

    private void adjustTextContainerPadding() {
        if (mAmbientIndicationTextContainer == null) {
            return;
        }
        int startPadding =
                mIsCurrentlyInExpandedState
                        ? getResources()
                                .getDimensionPixelSize(
                                        R.dimen
                                                .ambient_indication_extended_text_container_start_padding_expanded)
                        : getResources()
                                .getDimensionPixelSize(
                                        R.dimen
                                                .ambient_indication_extended_text_container_start_padding_collapsed);
        int endPadding =
                mUsingExtendedIndication && !TextUtils.isEmpty(mAmbientMusicText)
                        ? getResources()
                                .getDimensionPixelSize(
                                        R.dimen.ambient_indication_extended_text_container_end_padding)
                        : 0;
        if (!mUsingExtendedIndication) {
            startPadding = 0;
        }
        mAmbientIndicationTextContainer.setPaddingRelative(
                startPadding,
                mAmbientIndicationTextContainer.getPaddingTop(),
                endPadding,
                mAmbientIndicationTextContainer.getPaddingBottom());
    }

    public void performExpandAnimation() {
        if (mAmbientIndicationActionContainer != null) {
            mAmbientIndicationActionContainer.setVisibility(View.VISIBLE);
            AmbientIndicationAnimationHelper.animateActionButtonsAlphaWithSpring(
                    mAmbientIndicationLikeContainer,
                    mAmbientIndicationLikeIcon,
                    mAmbientIndicationActionContainer,
                    1f,
                    0.6f);
            AmbientIndicationAnimationHelper.animateActionButtonsAlphaWithSpring(
                    mAmbientIndicationPlayContainer,
                    mAmbientIndicationPlayIcon,
                    mAmbientIndicationActionContainer,
                    1f,
                    0.6f);
        }
        mIsCurrentlyInExpandedState = true;
        if (mAmbientIndicationContainerBackground != null) {
            mAmbientIndicationContainerBackground.setVisibility(View.VISIBLE);
        }
        updateIcons();
    }

    public void performCollapseAnimation() {
        mIsCurrentlyInExpandedState = false;
        if (mAmbientIndicationActionContainer != null) {
            AmbientIndicationAnimationHelper.animateActionButtonsAlphaWithSpring(
                    mAmbientIndicationLikeContainer,
                    mAmbientIndicationLikeIcon,
                    mAmbientIndicationActionContainer,
                    0f,
                    0.6f);
            AmbientIndicationAnimationHelper.animateActionButtonsAlphaWithSpring(
                    mAmbientIndicationPlayContainer,
                    mAmbientIndicationPlayIcon,
                    mAmbientIndicationActionContainer,
                    0f,
                    0.6f);
            mAmbientIndicationActionContainer.setVisibility(View.GONE);
        }
        if (mAmbientIndicationContainerBackground != null) {
            mAmbientIndicationContainerBackground.setImageDrawable(null);
            mAmbientIndicationContainerBackground.setVisibility(View.GONE);
        }
    }

    public void restoreToCollapsedState() {
        performCollapseAnimation();
        adjustTextContainerPadding();
    }

    private boolean isExtendedIndicationRecognitionResult() {
        return mUsingExtendedIndication
                && mExtendedIndication != null
                && Boolean.TRUE.equals(mExtendedIndication.isRecognitionResult);
    }

    private boolean isExtendedIndicationToBeExpanded() {
        return mUsingExtendedIndication
                && mExtendedIndication != null
                && mExtendedIndication.expandedIndicationData != null;
    }

    private void updateIcons() {
        if (!mUsingExtendedIndication
                || mExtendedIndication == null
                || mExtendedIndication.expandedIndicationData == null) {
            if (mAmbientIndicationLikeContainer != null) {
                mAmbientIndicationLikeContainer.setVisibility(View.GONE);
            }
            if (mAmbientIndicationPlayContainer != null) {
                mAmbientIndicationPlayContainer.setVisibility(View.GONE);
            }
            return;
        }

        ExpandedIndicationData data = mExtendedIndication.expandedIndicationData;
        if (mAmbientIndicationLikeContainer != null && mAmbientIndicationLikeIcon != null) {
            mAmbientIndicationLikeContainer.setVisibility(View.VISIBLE);
            mAmbientIndicationLikeIcon.setImageResource(
                    Boolean.TRUE.equals(data.isFavorite)
                            ? R.drawable.ic_now_playing_heart_minus
                            : R.drawable.ic_now_playing_favorite);
            mAmbientIndicationLikeIcon.setContentDescription(
                    getContext()
                            .getString(
                                    Boolean.TRUE.equals(data.isFavorite)
                                            ? R.string.accessibility_now_playing_like_icon
                                            : R.string.accessibility_now_playing_unlike_icon));
        }

        if (mAmbientIndicationPlayContainer != null && mAmbientIndicationPlayIcon != null) {
            if (TextUtils.isEmpty(data.dmpPackageName) || data.dmpIntent == null) {
                mAmbientIndicationPlayContainer.setVisibility(View.GONE);
            } else {
                mAmbientIndicationPlayContainer.setVisibility(View.VISIBLE);
                Drawable appIcon = mMusicAppIconCache.get(data.dmpPackageName);
                if (appIcon == null) {
                    try {
                        appIcon = getContext().getPackageManager().getApplicationIcon(data.dmpPackageName);
                        mMusicAppIconCache.put(data.dmpPackageName, appIcon);
                    } catch (PackageManager.NameNotFoundException e) {
                        appIcon = null;
                    }
                }
                mAmbientIndicationPlayIcon.setImageDrawable(appIcon);
            }
        }
    }

    public void updateContainerWidthOnFoldableDevice(int screenWidthDp, int smallestScreenWidthDp) {
        if (mAmbientIndicationInfoContainer == null) {
            return;
        }
        int targetWidth =
                smallestScreenWidthDp >= 600
                        ? getPixelsFromDp((screenWidthDp / 2) - 24)
                        : getPixelsFromDp(screenWidthDp);
        ViewGroup.LayoutParams params = mAmbientIndicationInfoContainer.getLayoutParams();
        if (params != null && params.width != targetWidth) {
            params.width = targetWidth;
            mAmbientIndicationInfoContainer.setLayoutParams(params);
        }
    }

    private int getPixelsFromDp(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics());
    }

    public void updatePill() {
        if (mTextView == null) {
            return;
        }

        boolean hasText = !TextUtils.isEmpty(mAmbientMusicText);
        if (isExtendedIndicationRecognitionResult()) {
            hasText = true;
            mAmbientMusicText = mExtendedIndication.songTitle;
        }

        if (TextUtils.isEmpty(mAmbientMusicText)
                && TextUtils.isEmpty(mReverseChargingMessage)
                && TextUtils.isEmpty(mWirelessChargingMessage)
                && !isExtendedIndicationRecognitionResult()) {
            setVisibility(View.GONE);
            restoreToCollapsedState();
            return;
        }

        setVisibility(View.VISIBLE);
        mTextView.setVisibility(hasText ? View.VISIBLE : View.GONE);
        mTextView.setText(mAmbientMusicText);
        mTextView.setContentDescription(mAmbientMusicText);

        if (mTextViewExtended != null) {
            CharSequence artist =
                    isExtendedIndicationRecognitionResult() && mExtendedIndication != null
                            ? mExtendedIndication.artistName
                            : null;
            mTextViewExtended.setVisibility(TextUtils.isEmpty(artist) ? View.GONE : View.VISIBLE);
            mTextViewExtended.setText(artist);
            mTextViewExtended.setContentDescription(artist);
        }

        Drawable icon = resolveIconDrawable();
        if (mIconView != null) {
            mIconView.setVisibility(icon != null ? View.VISIBLE : View.GONE);
            mIconView.setImageDrawable(icon);
            mIconView.setContentDescription(
                    !TextUtils.isEmpty(mIconDescription) ? mIconDescription : mAmbientMusicText);
        }

        if (mUsingExtendedIndication && isExtendedIndicationRecognitionResult()) {
            if (isExtendedIndicationToBeExpanded()) {
                performExpandAnimation();
            } else {
                restoreToCollapsedState();
            }
            updateIcons();
        } else {
            restoreToCollapsedState();
        }

        adjustTextContainerPadding();
        updateColors();
        updateVisibility();
    }

    private Drawable resolveIconDrawable() {
        if (mAmbientIconOverride != null) {
            return mAmbientIconOverride;
        }
        if (mAmbientMusicText == null) {
            return null;
        }
        if (mAmbientMusicNoteIcon == null) {
            mAmbientMusicNoteIcon =
                    getContext().getDrawable(
                            mUsingExtendedIndication
                                    ? R.drawable.ic_now_playing_lockscreen
                                    : R.drawable.ic_now_playing_music_note);
        }
        return mAmbientMusicNoteIcon;
    }

    public boolean mEnabledExtendedInteraction() {
        return true;
    }
}
