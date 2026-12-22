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

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Roteiro em loop (12 s) para a Natsumi: andar, correr, pular e virar.
 * Cada ação repete seus quadros sem parar, na velocidade (fps) indicada.
 */
object KzAnim {
    const val CYCLE_MS = 10_800f

    private class Clip(val name: String, val frames: Int, val fps: Float, val start: Float, val end: Float)

    private val plan = listOf(
        Clip("walk", 8, 10f, 0f, 5_000f),
        Clip("run", 8, 12f, 5_000f, 7_500f),
        Clip("jump", 6, 6f, 7_500f, 9_500f),
        Clip("turn", 8, 10f, 9_500f, 10_800f),
    )

    /** Ação atual e índice do quadro, para o tempo (ms) dentro do ciclo */
    fun at(ms: Float): Pair<String, Int> {
        val t = ms % CYCLE_MS
        val clip = plan.firstOrNull { t >= it.start && t < it.end } ?: plan.first()
        val frame = (((t - clip.start) / 1000f) * clip.fps).toInt() % clip.frames
        return clip.name to frame
    }

    /** Quantos quadros a ação tem na folha */
    fun framesOf(name: String): Int = plan.firstOrNull { it.name == name }?.frames ?: 1

    /** Pulo: sobe e desce durante a ação de pular (em dp) */
    fun jumpLiftDp(ms: Float): Float {
        val t = ms % CYCLE_MS
        val jump = plan.first { it.name == "jump" }
        if (t < jump.start || t >= jump.end) return 0f
        val p = (t - jump.start) / (jump.end - jump.start)
        return 26f * sin(p * Math.PI.toFloat())
    }
}

/**
 * Desenha a ação atual da Natsumi a partir das folhas de quadros (strip horizontal).
 * [timeMs] é o tempo dentro do ciclo, lido na hora de desenhar para não recompor a tela.
 */
@Composable
fun KzStripSprite(id: String, timeMs: () -> Float, modifier: Modifier) {
    val context = LocalContext.current
    val sheets by produceState<Map<String, ImageBitmap>>(emptyMap(), id) {
        value = withContext(Dispatchers.IO) {
            listOf("walk", "run", "jump", "turn").mapNotNull { action ->
                runCatching {
                    context.assets.open("kz/anim/${id}_$action.webp").use { input ->
                        BitmapFactory.decodeStream(input)?.asImageBitmap()
                    }
                }.getOrNull()?.let { action to it }
            }.toMap()
        }
    }
    Canvas(modifier) {
        val (action, frame) = KzAnim.at(timeMs())
        val bmp = sheets[action] ?: return@Canvas
        val count = KzAnim.framesOf(action)
        val fw = bmp.width / count
        val fh = bmp.height
        val scale = minOf(size.width / fw, size.height / fh)
        val dw = (fw * scale).roundToInt()
        val dh = (fh * scale).roundToInt()
        drawImage(
            image = bmp,
            srcOffset = IntOffset(frame * fw, 0),
            srcSize = IntSize(fw, fh),
            dstOffset = IntOffset(((size.width - dw) / 2f).roundToInt(), ((size.height - dh) / 2f).roundToInt()),
            dstSize = IntSize(dw, dh),
            filterQuality = FilterQuality.None
        )
    }
}
