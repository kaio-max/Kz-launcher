/*
 * Kz Launcher (unofficial modified version of Zalith Launcher 2)
 * Added by kaio-max, December 2026
 * Copyright (C) 2026 kaio-max
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/gpl-3.0.txt>.
 */

package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.media.MediaMetadataRetriever
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.annotation.StringRes
import com.materialkolor.PaletteStyle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.enums.DarkMode
import com.movtery.zalithlauncher.ui.theme.ColorThemeType
import com.movtery.zalithlauncher.viewmodel.BackgroundViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Background presets of Kz Launcher.
 *
 * A preset is rendered to a bitmap and stored as the regular launcher background file, so the whole
 * existing background pipeline (translucent panels, opacity, blur) applies to every screen.
 * Choosing a background also moves the app colors to match it.
 */
object RplBackgrounds {
    /** Accent used when a background has no dominant color (black and white look) */
    private const val MONO_ACCENT = 0xFF9E9E9E.toInt()

    enum class Preset(
        val id: String,
        @StringRes val label: Int,
        /** gradient start / end (ARGB) */
        val top: Int,
        val bottom: Int,
        /** soft light spots (ARGB) */
        val glowA: Int,
        val glowB: Int,
        /** app accent color that matches the background */
        val accent: Int,
        /** true: the app uses the monochrome (black and white) palette */
        val mono: Boolean
    ) {
        BLACK(
            "black", R.string.rpl_bg_black,
            0xFF000000.toInt(), 0xFF0D0D10.toInt(), 0xFFFFFFFF.toInt(), 0xFFB5B5B5.toInt(), MONO_ACCENT, true
        ),
        GRAPHITE(
            "graphite", R.string.rpl_bg_graphite,
            0xFF1A1A1E.toInt(), 0xFF3B3B42.toInt(), 0xFFFFFFFF.toInt(), 0xFFD0D0D0.toInt(), MONO_ACCENT, true
        ),
        AURORA(
            "aurora", R.string.rpl_bg_aurora,
            0xFF0E1440.toInt(), 0xFF4A1A55.toInt(), 0xFF2F6BFF.toInt(), 0xFFE4509E.toInt(), 0xFF7C4DFF.toInt(), false
        ),
        OCEAN(
            "ocean", R.string.rpl_bg_ocean,
            0xFF03111F.toInt(), 0xFF0B4F6C.toInt(), 0xFF29B6F6.toInt(), 0xFF26C6DA.toInt(), 0xFF29B6F6.toInt(), false
        ),
        SUNSET(
            "sunset", R.string.rpl_bg_sunset,
            0xFF1A0B2E.toInt(), 0xFF7A2536.toInt(), 0xFFFF7043.toInt(), 0xFFFFB74D.toInt(), 0xFFFF7043.toInt(), false
        ),
        FOREST(
            "forest", R.string.rpl_bg_forest,
            0xFF04140B.toInt(), 0xFF0F4A2C.toInt(), 0xFF66BB6A.toInt(), 0xFF26A69A.toInt(), 0xFF43A047.toInt(), false
        );

        companion object {
            fun fromId(id: String): Preset? = entries.firstOrNull { it.id == id }
        }
    }

    private fun withAlpha(color: Int, alpha: Float): Int {
        val a = (alpha * 255f).roundToInt().coerceIn(0, 255)
        return (color and 0x00FFFFFF) or (a shl 24)
    }

    /** Draws a preset: diagonal gradient plus three soft light spots */
    fun render(preset: Preset, width: Int = 1280, height: Int = 720): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val w = width.toFloat()
        val h = height.toFloat()

        paint.shader = LinearGradient(0f, 0f, w, h, preset.top, preset.bottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)

        fun glow(color: Int, x: Float, y: Float, radius: Float, alpha: Float) {
            paint.shader = RadialGradient(
                x * w, y * h, radius * w,
                withAlpha(color, alpha), withAlpha(color, 0f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x * w, y * h, radius * w, paint)
        }

        val mono = preset.mono
        glow(preset.glowA, 0.15f, 0.05f, 0.45f, if (mono) 0.10f else 0.45f)
        glow(preset.glowB, 0.88f, 0.95f, 0.45f, if (mono) 0.07f else 0.40f)
        glow(preset.accent, 0.60f, 0.30f, 0.30f, if (mono) 0.04f else 0.25f)
        paint.shader = null
        return bitmap
    }

    /** Moves the app colors to the given accent (black and white palette when [mono]) */
    fun applyTheme(accent: Int, mono: Boolean) {
        LauncherSettings.launcherColorTheme.save(ColorThemeType.CUSTOM)
        LauncherSettings.launcherCustomColor.save(accent)
        LauncherSettings.launcherCustomPaletteStyle.save(
            if (mono) PaletteStyle.Monochrome else PaletteStyle.TonalSpot
        )
        LauncherSettings.launcherDarkMode.save(DarkMode.Enable)
    }

    /** Puts a preset in place as the launcher background and matches the app colors to it */
    suspend fun applyPreset(viewModel: BackgroundViewModel, preset: Preset) {
        val bitmap = withContext(Dispatchers.Default) { render(preset) }
        try {
            viewModel.applyBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
        LauncherSettings.rplBackgroundPreset.save(preset.id)
        applyTheme(preset.accent, preset.mono)
    }

    /** Kz Launcher: a theme only changes the app colors, the wallpaper stays as it is */
    fun applyPresetTheme(preset: Preset) {
        applyTheme(preset.accent, preset.mono)
        LauncherSettings.rplBackgroundPreset.save(preset.id)
    }

    /** Removes the background; the app falls back to its plain themed panels */
    suspend fun remove(viewModel: BackgroundViewModel) {
        viewModel.delete()
        LauncherSettings.rplBackgroundPreset.save("")
    }

    /** First run: the default look is the black background with the black and white palette */
    suspend fun ensureDefault(viewModel: BackgroundViewModel) {
        if (LauncherSettings.rplBackgroundInit.getValue()) return
        LauncherSettings.rplBackgroundInit.save(true)
        //The player already had a background of their own: keep it
        if (viewModel.backgroundFile.exists()) return
        runCatching { applyPreset(viewModel, Preset.BLACK) }
    }

    /**
     * After the player picks an own image or video: reads its dominant color and moves the app colors to it.
     * Must run off the main thread.
     */
    fun adaptThemeToFile(file: File, isVideo: Boolean) {
        val bitmap = sampleBitmap(file, isVideo) ?: return
        try {
            val (accent, mono) = dominantAccent(bitmap)
            LauncherSettings.rplBackgroundPreset.save("")
            applyTheme(accent, mono)
        } finally {
            bitmap.recycle()
        }
    }

    private fun sampleBitmap(file: File, isVideo: Boolean): Bitmap? {
        if (isVideo) {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(file.absolutePath)
                val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(0L)
                frame?.let { Bitmap.createScaledBitmap(it, 48, 48, true) }
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 64 && bounds.outHeight / (sample * 2) >= 64) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    /**
     * Hue that dominates the picture, weighted by saturation and brightness.
     * Pictures with almost no color give the black and white palette.
     */
    private fun dominantAccent(bitmap: Bitmap): Pair<Int, Boolean> {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val hsv = FloatArray(3)
        var sumX = 0.0
        var sumY = 0.0
        var weightSum = 0.0
        var satSum = 0.0
        for (pixel in pixels) {
            Color.colorToHSV(pixel, hsv)
            val weight = (hsv[1] * hsv[2]).toDouble()
            val radians = Math.toRadians(hsv[0].toDouble())
            sumX += cos(radians) * weight
            sumY += sin(radians) * weight
            weightSum += weight
            satSum += hsv[1]
        }
        val averageSaturation = satSum / pixels.size.coerceAtLeast(1)
        if (averageSaturation < 0.10 || weightSum < 1e-3) return MONO_ACCENT to true

        var hue = Math.toDegrees(atan2(sumY, sumX))
        if (hue < 0) hue += 360.0
        val accent = Color.HSVToColor(floatArrayOf(hue.toFloat(), 0.65f, 0.90f))
        return accent to false
    }
}
