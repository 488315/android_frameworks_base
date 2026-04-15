/*
 * Copyright (C) The LineageOS Project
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

package com.android.systemui.smartpixels

import android.app.Service
import android.content.BroadcastReceiver
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import com.android.systemui.dagger.qualifiers.Main
import com.android.systemui.statusbar.notification.headsup.HeadsUpManager
import com.android.systemui.statusbar.notification.headsup.OnHeadsUpChangedListener
import javax.inject.Inject

class SmartPixelsService @Inject constructor(
    @Main private val handler: Handler,
    private val headsUpManager: HeadsUpManager,
) : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var powerManager: PowerManager
    private lateinit var resolver: ContentResolver

    private var overlayView: SmartPixelsView? = null
    private var shiftRunnable: Runnable? = null
    private var shiftCount = 0
    private var settingsObserver: SettingsObserver? = null
    private var powerSaveReceiver: PowerSaveReceiver? = null

    private val headsUpListener = object : OnHeadsUpChangedListener {
        override fun onHeadsUpStateChanged(entry: Any, isHeadsUp: Boolean) {
            overlayView?.setHeadsUpVisible(headsUpManager.hasPinnedHeadsUp())
        }
    }

    // ── Layout params ─────────────────────────────────────────────────────────

    private val layoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                or WindowManager.LayoutParams.FLAG_FULLSCREEN
                or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        PixelFormat.TRANSLUCENT,
    )

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WindowManager::class.java)!!
        powerManager = getSystemService(PowerManager::class.java)!!
        resolver = contentResolver

        settingsObserver = SettingsObserver(handler).also { it.observe() }
        powerSaveReceiver = PowerSaveReceiver().also {
            registerReceiver(it, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        }
        headsUpManager.addListener(headsUpListener)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        updateOverlay()
        return START_STICKY
    }

    override fun onDestroy() {
        removeOverlay()
        cancelShift()
        settingsObserver?.unobserve()
        powerSaveReceiver?.let { unregisterReceiver(it) }
        headsUpManager.removeListener(headsUpListener)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ── Core logic ────────────────────────────────────────────────────────────

    private fun updateOverlay() {
        val enabled = isEffectivelyEnabled()
        if (enabled) showOverlay() else removeOverlay()
    }

    private fun isEffectivelyEnabled(): Boolean {
        val explicitlyOn = Settings.System.getInt(resolver, Settings.System.SMART_PIXELS_ENABLE, 0) != 0
        val onPowerSave = Settings.System.getInt(resolver, Settings.System.SMART_PIXELS_ON_POWER_SAVE, 0) != 0
        val privacyOn = Settings.System.getInt(resolver, SMART_PIXELS_PRIVACY_ENABLE, 0) != 0
        return explicitlyOn || (onPowerSave && powerManager.isPowerSaveMode) || privacyOn
    }

    private fun showOverlay() {
        val patternIndex = Settings.System.getInt(
            resolver, Settings.System.SMART_PIXELS_PATTERN, SmartPixelsView.DEFAULT_PATTERN)
        val alpha = Settings.System.getInt(
            resolver, SMART_PIXELS_PRIVACY_INTENSITY, 255)
        val maskNotifs = Settings.System.getInt(
            resolver, SMART_PIXELS_PRIVACY_NOTIF_MASK, 0) != 0
        val isSecure = Settings.System.getInt(
            resolver, SMART_PIXELS_PRIVACY_SECURE, 0) != 0

        updateLayoutParams(isSecure)

        if (overlayView == null) {
            val view = SmartPixelsView(this)
            view.applyPattern(patternIndex, 0, 0, alpha)
            view.setPrivacyOptions(maskNotifs)
            view.setHeadsUpVisible(headsUpManager.hasPinnedHeadsUp())
            windowManager.addView(view, layoutParams)
            overlayView = view
            shiftCount = 0
            scheduleShift(patternIndex, alpha)
        } else {
            overlayView?.applyPattern(patternIndex, 0, 0, alpha)
            overlayView?.setPrivacyOptions(maskNotifs)
            overlayView?.setHeadsUpVisible(headsUpManager.hasPinnedHeadsUp())
            windowManager.updateViewLayout(overlayView, layoutParams)
        }
    }

    private fun updateLayoutParams(isSecure: Boolean) {
        if (isSecure) {
            layoutParams.flags = layoutParams.flags or WindowManager.LayoutParams.FLAG_SECURE
        } else {
            layoutParams.flags = layoutParams.flags and WindowManager.LayoutParams.FLAG_SECURE.inv()
        }
    }

    private fun removeOverlay() {
        cancelShift()
        overlayView?.let {
            if (it.parent != null) windowManager.removeViewImmediate(it)
        }
        overlayView = null
    }

    private fun scheduleShift(patternIndex: Int, alpha: Int) {
        cancelShift()
        val timeoutMinutes = Settings.System.getInt(
            resolver, Settings.System.SMART_PIXELS_SHIFT_TIMEOUT, SmartPixelsView.DEFAULT_SHIFT_TIMEOUT)
        if (timeoutMinutes <= 0) return
        val delayMs = timeoutMinutes * 60_000L
        shiftRunnable = object : Runnable {
            override fun run() {
                shiftCount++
                overlayView?.shiftPattern(patternIndex, shiftCount, alpha)
                handler.postDelayed(this, delayMs)
            }
        }.also { handler.postDelayed(it, delayMs) }
    }

    private fun cancelShift() {
        shiftRunnable?.let { handler.removeCallbacks(it) }
        shiftRunnable = null
    }

    // ── Observers ─────────────────────────────────────────────────────────────

    private inner class SettingsObserver(handler: Handler) : ContentObserver(handler) {
        private val uris = listOf(
            Settings.System.getUriFor(Settings.System.SMART_PIXELS_ENABLE),
            Settings.System.getUriFor(Settings.System.SMART_PIXELS_ON_POWER_SAVE),
            Settings.System.getUriFor(Settings.System.SMART_PIXELS_PATTERN),
            Settings.System.getUriFor(Settings.System.SMART_PIXELS_SHIFT_TIMEOUT),
            Settings.System.getUriFor(SMART_PIXELS_PRIVACY_ENABLE),
            Settings.System.getUriFor(SMART_PIXELS_PRIVACY_INTENSITY),
            Settings.System.getUriFor(SMART_PIXELS_PRIVACY_NOTIF_MASK),
            Settings.System.getUriFor(SMART_PIXELS_PRIVACY_SECURE),
        )

        fun observe() = uris.forEach { resolver.registerContentObserver(it, false, this) }
        fun unobserve() = resolver.unregisterContentObserver(this)

        override fun onChange(selfChange: Boolean, uri: Uri?) {
            val patternIndex = Settings.System.getInt(
                resolver, Settings.System.SMART_PIXELS_PATTERN, SmartPixelsView.DEFAULT_PATTERN)
            val alpha = Settings.System.getInt(
                resolver, SMART_PIXELS_PRIVACY_INTENSITY, 255)
            val maskNotifs = Settings.System.getInt(
                resolver, SMART_PIXELS_PRIVACY_NOTIF_MASK, 0) != 0
            val isSecure = Settings.System.getInt(
                resolver, SMART_PIXELS_PRIVACY_SECURE, 0) != 0

            when (uri) {
                Settings.System.getUriFor(Settings.System.SMART_PIXELS_PATTERN) -> {
                    overlayView?.applyPattern(patternIndex, 0, 0, alpha)
                    scheduleShift(patternIndex, alpha)
                }
                Settings.System.getUriFor(Settings.System.SMART_PIXELS_SHIFT_TIMEOUT) -> {
                    scheduleShift(patternIndex, alpha)
                }
                Settings.System.getUriFor(SMART_PIXELS_PRIVACY_INTENSITY) -> {
                    overlayView?.applyPattern(patternIndex, 0, 0, alpha)
                }
                Settings.System.getUriFor(SMART_PIXELS_PRIVACY_NOTIF_MASK) -> {
                    overlayView?.setPrivacyOptions(maskNotifs)
                }
                Settings.System.getUriFor(SMART_PIXELS_PRIVACY_SECURE) -> {
                    updateLayoutParams(isSecure)
                    if (overlayView != null) {
                        windowManager.updateViewLayout(overlayView, layoutParams)
                    }
                }
                else -> updateOverlay()
            }
        }
    }

    private inner class PowerSaveReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (Settings.System.getInt(resolver, Settings.System.SMART_PIXELS_ON_POWER_SAVE, 0) != 0) {
                updateOverlay()
            }
        }
    }

    companion object {
        private const val TAG = "SmartPixelsService"
        private const val SMART_PIXELS_PRIVACY_ENABLE = "smart_pixels_privacy_enable"
        private const val SMART_PIXELS_PRIVACY_INTENSITY = "smart_pixels_privacy_intensity"
        private const val SMART_PIXELS_PRIVACY_NOTIF_MASK = "smart_pixels_privacy_notif_mask"
        private const val SMART_PIXELS_PRIVACY_SECURE = "smart_pixels_privacy_secure"
    }
}
