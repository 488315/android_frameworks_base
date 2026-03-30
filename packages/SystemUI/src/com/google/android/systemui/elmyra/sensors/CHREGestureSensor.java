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

package com.google.android.systemui.elmyra.sensors;

import android.content.Context;
import android.hardware.location.ContextHubClient;
import android.hardware.location.ContextHubClientCallback;
import android.hardware.location.ContextHubInfo;
import android.hardware.location.ContextHubManager;
import android.hardware.location.NanoAppMessage;
import android.util.Log;
import android.util.TypedValue;

import com.android.systemui.Dumpable;
import com.android.systemui.res.R;
import com.google.android.systemui.elmyra.SnapshotConfiguration;
import com.google.android.systemui.elmyra.SnapshotController;
import com.google.android.systemui.elmyra.proto.nano.ChassisProtos;
import com.google.android.systemui.elmyra.proto.nano.ContextHubMessages;
import com.google.android.systemui.elmyra.proto.nano.SnapshotProtos;
import com.google.android.systemui.elmyra.sensors.config.GestureConfiguration;
import com.google.protobuf.nano.InvalidProtocolBufferNanoException;
import com.google.protobuf.nano.MessageNano;

import java.io.PrintWriter;
import java.util.List;
import java.util.Random;

/** CHRE-backed gesture sensor implementation. */
public final class CHREGestureSensor implements Dumpable, GestureSensor {

    private static final long ELMYRA_NANOAPP_ID = 5147455389092024334L;
    private static final String TAG = "Elmyra/GestureSensor";

    public final Context mContext;
    public ContextHubClient mContextHubClient;
    public final ContextHubClientCallback mContextHubClientCallback =
            new ContextHubClientCallback() {
                @Override
                public void onHubReset(ContextHubClient contextHubClient) {
                    Log.d(TAG, "HubReset: " + contextHubClient.getAttachedHub().getId());
                }

                @Override
                public void onMessageFromNanoApp(
                        ContextHubClient contextHubClient, NanoAppMessage nanoAppMessage) {
                    if (nanoAppMessage.getNanoAppId() != ELMYRA_NANOAPP_ID) {
                        return;
                    }
                    try {
                        switch (nanoAppMessage.getMessageType()) {
                            case 1:
                                if (mIsListening) {
                                    startRecognizer();
                                }
                                return;
                            case 300:
                                mController.onGestureProgress(
                                        ContextHubMessages.GestureProgress.parseFrom(
                                                        nanoAppMessage.getMessageBody())
                                                .progress);
                                return;
                            case 301:
                                ContextHubMessages.GestureDetected gestureDetected =
                                        ContextHubMessages.GestureDetected.parseFrom(
                                                nanoAppMessage.getMessageBody());
                                GestureSensor.DetectionProperties detectionProperties =
                                        new GestureSensor.DetectionProperties();
                                detectionProperties.mHapticConsumed = gestureDetected.hapticConsumed;
                                detectionProperties.mHostSuspended = gestureDetected.hostSuspended;
                                detectionProperties.mActionId = new Random().nextLong();
                                mController.onGestureDetected(detectionProperties);
                                return;
                            case 302:
                                SnapshotProtos.Snapshot snapshot =
                                        (SnapshotProtos.Snapshot)
                                                MessageNano.mergeFrom(
                                                        new SnapshotProtos.Snapshot(),
                                                        nanoAppMessage.getMessageBody());
                                snapshot.sensitivitySetting = mGestureConfiguration.getSensitivity();
                                mController.onSnapshotReceived(snapshot);
                                return;
                            case 303:
                                ChassisProtos.Chassis chassis =
                                        (ChassisProtos.Chassis)
                                                MessageNano.mergeFrom(
                                                        new ChassisProtos.Chassis(),
                                                        nanoAppMessage.getMessageBody());
                                mController.mChassis = chassis;
                                mController.mWestworldLogger.mChassis = chassis;
                                return;
                            case 304:
                            case 305:
                                return;
                            default:
                                Log.e(TAG, "Unknown message type: " + nanoAppMessage.getMessageType());
                        }
                    } catch (InvalidProtocolBufferNanoException e) {
                        Log.e(TAG, "Invalid protocol buffer", e);
                    }
                }

                @Override
                public void onNanoAppAborted(ContextHubClient contextHubClient, long nanoAppId, int abortCode) {
                    if (nanoAppId == ELMYRA_NANOAPP_ID) {
                        Log.d(TAG, "Nanoapp aborted, code: " + abortCode);
                    }
                }
            };
    public int mContextHubRetryCount;
    public final AssistGestureController mController;
    public final GestureConfiguration mGestureConfiguration;
    public boolean mIsListening;
    public final float mProgressDetectThreshold;

    public CHREGestureSensor(
            Context context,
            GestureConfiguration gestureConfiguration,
            SnapshotConfiguration snapshotConfiguration) {
        mContext = context;
        TypedValue typedValue = new TypedValue();
        context.getResources().getValue(
                R.dimen.elmyra_progress_detect_threshold, typedValue, true);
        mProgressDetectThreshold = typedValue.getFloat();
        mController = new AssistGestureController(context, this, gestureConfiguration, snapshotConfiguration);
        if (mController.mSnapshotController != null) {
            mController.mSnapshotController.mSnapshotSensor = this;
        }
        mGestureConfiguration = gestureConfiguration;
        gestureConfiguration.mListener =
                configuration -> {
                    ContextHubMessages.SensitivityUpdate sensitivityUpdate =
                            new ContextHubMessages.SensitivityUpdate();
                    sensitivityUpdate.sensitivity = configuration.getSensitivity();
                    sendMessageToNanoApp(202, MessageNano.toByteArray(sensitivityUpdate));
                };
        initializeContextHubClientIfNull();
    }

    @Override
    public void dump(PrintWriter printWriter, String[] args) {
        printWriter.println("CHREGestureSensor state:");
        printWriter.println("  mIsListening: " + mIsListening);
        if (mContextHubClient == null) {
            printWriter.println("  mContextHubClient is null. Likely no context hubs were found");
        }
        printWriter.println("  mContextHubRetryCount: " + mContextHubRetryCount);
        mController.dump(printWriter, args);
    }

    public void initializeContextHubClientIfNull() {
        if (!mContext.getPackageManager().hasSystemFeature("android.hardware.context_hub")
                || mContextHubClient != null) {
            return;
        }
        ContextHubManager contextHubManager = (ContextHubManager) mContext.getSystemService("contexthub");
        if (contextHubManager == null) {
            Log.e(TAG, "ContextHubManager unavailable");
            return;
        }
        List<ContextHubInfo> contextHubs = contextHubManager.getContextHubs();
        if (contextHubs.isEmpty()) {
            Log.e(TAG, "No context hubs found");
            return;
        }
        mContextHubClient = contextHubManager.createClient(contextHubs.get(0), mContextHubClientCallback);
        mContextHubRetryCount++;
    }

    @Override
    public boolean isListening() {
        return mIsListening;
    }

    public void sendMessageToNanoApp(int messageType, byte[] body) {
        initializeContextHubClientIfNull();
        if (mContextHubClient == null) {
            Log.e(TAG, "ContextHubClient null");
            return;
        }
        int result =
                mContextHubClient.sendMessageToNanoApp(
                        NanoAppMessage.createMessageToNanoApp(ELMYRA_NANOAPP_ID, messageType, body));
        if (result != 0) {
            Log.e(TAG, "Unable to send message " + messageType + " to nanoapp, error code " + result);
        }
    }

    @Override
    public void setGestureListener(GestureSensor.Listener listener) {
        mController.mGestureListener = listener;
    }

    @Override
    public void startListening() {
        mIsListening = true;
        startRecognizer();
    }

    public void startRecognizer() {
        ContextHubMessages.RecognizerStart recognizerStart = new ContextHubMessages.RecognizerStart();
        recognizerStart.progressReportThreshold = mProgressDetectThreshold;
        recognizerStart.sensitivity = mGestureConfiguration.getSensitivity();
        sendMessageToNanoApp(200, MessageNano.toByteArray(recognizerStart));
        if (mController.mChassis == null) {
            sendMessageToNanoApp(204, new byte[0]);
        }
    }

    @Override
    public void stopListening() {
        sendMessageToNanoApp(201, new byte[0]);
        mIsListening = false;
    }
}
