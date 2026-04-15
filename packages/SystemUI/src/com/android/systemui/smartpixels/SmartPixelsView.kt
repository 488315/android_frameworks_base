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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.view.View

/**
 * Full-screen overlay that tiles a pixel-exclusion pattern across the display.
 * Transparent pixels show the underlying content; black pixels are turned off,
 * saving power on OLED/AMOLED panels.
 */
class SmartPixelsView(context: Context) : View(context) {

    private val paint = Paint()
    private val shaderMatrix = Matrix()

    // Each entry: Pair(tile-size, flat row-major pixel map: 0=transparent, 1=black)
    companion object {
        val PATTERNS = arrayOf(
            // 0 — 2×2, 1 off  (25 % savings)
            Pair(2, intArrayOf(1, 0,  0, 0)),
            // 1 — 2×2, 2 off  (50 % savings, checkerboard)
            Pair(2, intArrayOf(1, 0,  0, 1)),
            // 2 — 2×2, 3 off  (75 % savings)
            Pair(2, intArrayOf(1, 1,  1, 0)),
            // 3 — 3×3, 3 off  (~33 % savings)
            Pair(3, intArrayOf(1, 0, 0,  0, 0, 1,  0, 1, 0)),
            // 4 — 4×4, 4 off  (25 % savings, dispersed)
            Pair(4, intArrayOf(
                1, 0, 0, 0,
                0, 0, 1, 0,
                0, 1, 0, 0,
                0, 0, 0, 1)),
            // 5 — 4×4, 8 off  (50 % savings, checkerboard)
            Pair(4, intArrayOf(
                1, 0, 1, 0,
                0, 1, 0, 1,
                1, 0, 1, 0,
                0, 1, 0, 1)),
            // 6 — 4×4, 12 off (75 % savings)
            Pair(4, intArrayOf(
                1, 1, 1, 0,
                1, 1, 0, 1,
                1, 0, 1, 1,
                0, 1, 1, 1)),
            // 7 — 4×4, 15 off (93.75 % savings, extreme)
            Pair(4, intArrayOf(
                1, 1, 1, 1,
                1, 1, 1, 0,
                1, 1, 1, 1,
                1, 0, 1, 1)),
        )

        /** Human-readable labels, index matches PATTERNS */
        val PATTERN_LABELS = arrayOf(
            "2×2 — 25%", "2×2 — 50%", "2×2 — 75%",
            "3×3 — 33%",
            "4×4 — 25%", "4×4 — 50%", "4×4 — 75%", "4×4 — 93%",
        )

        const val DEFAULT_PATTERN = 1   // 50 % checkerboard
        const val DEFAULT_SHIFT_TIMEOUT = 4  // minutes
    }

    private var shiftX = 0
    private var shiftY = 0

    init {
        applyPattern(DEFAULT_PATTERN, 0, 0)
    }

    /**
     * Rebuild the shader with [patternIndex] and shift the tile by ([sx], [sy]) pixels.
     */
    fun applyPattern(patternIndex: Int, sx: Int, sy: Int) {
        shiftX = sx
        shiftY = sy
        val (size, pixels) = PATTERNS.getOrElse(patternIndex) { PATTERNS[DEFAULT_PATTERN] }
        val bmp = buildTileBitmap(size, pixels)
        val shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        shaderMatrix.reset()
        shaderMatrix.setTranslate(sx.toFloat(), sy.toFloat())
        shader.setLocalMatrix(shaderMatrix)
        paint.shader = shader
        invalidate()
    }

    /** Shift the current tile by one pixel in both axes (wraps within tile). */
    fun shiftPattern(patternIndex: Int, totalShifts: Int) {
        val (size, _) = PATTERNS.getOrElse(patternIndex) { PATTERNS[DEFAULT_PATTERN] }
        val sx = totalShifts % size
        val sy = totalShifts % size
        applyPattern(patternIndex, sx, sy)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawPaint(paint)
    }

    private fun buildTileBitmap(size: Int, pixels: IntArray): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val off = pixels.getOrElse(y * size + x) { 0 }
                bmp.setPixel(x, y, if (off == 1) Color.BLACK else Color.TRANSPARENT)
            }
        }
        return bmp
    }
}
