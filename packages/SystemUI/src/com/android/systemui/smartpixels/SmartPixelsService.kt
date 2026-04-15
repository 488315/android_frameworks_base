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
import javax.inject.Inject

class SmartPixelsService @Inject constructor(
    @Main private val handler: Handler,
) : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var powerManager: PowerManager
    private lateinit var resolver: ContentResolver

    private var overlayView: SmartPixelsView? = null
    private var shiftRunnable: Runnable? = null
    private var shiftCount = 0
    private var settingsObserver: SettingsObserver? = null
    private var powerSaveReceiver: PowerSaveReceiver? = null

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
        return explicitlyOn || (onPowerSave && powerManager.isPowerSaveMode)
    }

    private fun showOverlay() {
        val patternIndex = Settings.System.getInt(
            resolver, Settings.System.SMART_PIXELS_PATTERN, SmartPixelsView.DEFAULT_PATTERN)
        if (overlayView == null) {
            val view = SmartPixelsView(this)
            view.applyPattern(patternIndex, 0, 0)
            windowManager.addView(view, layoutParams)
            overlayView = view
            shiftCount = 0
            scheduleShift(patternIndex)
        } else {
            overlayView?.applyPattern(patternIndex, 0, 0)
        }
    }

    private fun removeOverlay() {
        cancelShift()
        overlayView?.let {
            if (it.parent != null) windowManager.removeViewImmediate(it)
        }
        overlayView = null
    }

    private fun scheduleShift(patternIndex: Int) {
        cancelShift()
        val timeoutMinutes = Settings.System.getInt(
            resolver, Settings.System.SMART_PIXELS_SHIFT_TIMEOUT, SmartPixelsView.DEFAULT_SHIFT_TIMEOUT)
        if (timeoutMinutes <= 0) return
        val delayMs = timeoutMinutes * 60_000L
        shiftRunnable = object : Runnable {
            override fun run() {
                shiftCount++
                overlayView?.shiftPattern(patternIndex, shiftCount)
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
        )

        fun observe() = uris.forEach { resolver.registerContentObserver(it, false, this) }
        fun unobserve() = resolver.unregisterContentObserver(this)

        override fun onChange(selfChange: Boolean, uri: Uri?) {
            val patternIndex = Settings.System.getInt(
                resolver, Settings.System.SMART_PIXELS_PATTERN, SmartPixelsView.DEFAULT_PATTERN)
            when (uri) {
                Settings.System.getUriFor(Settings.System.SMART_PIXELS_PATTERN) -> {
                    overlayView?.applyPattern(patternIndex, 0, 0)
                    scheduleShift(patternIndex)
                }
                Settings.System.getUriFor(Settings.System.SMART_PIXELS_SHIFT_TIMEOUT) -> {
                    scheduleShift(patternIndex)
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
    }
}
