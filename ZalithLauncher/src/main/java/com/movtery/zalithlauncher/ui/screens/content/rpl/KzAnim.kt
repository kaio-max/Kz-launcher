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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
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

    /** Velocidade (quadros por segundo) de cada ação */
    fun fpsOf(name: String): Float = plan.firstOrNull { it.name == name }?.fps ?: 10f

    /** Altura do pulo (em dp) no ponto p (0..1) da ação de pular */
    fun jumpLiftAt(p: Float): Float = 26f * sin(p.coerceIn(0f, 1f) * Math.PI.toFloat())

    const val JUMP_MS = 2_000f
    const val TURN_MS = 1_300f
}

/**
 * Movimentos aleatórios da Natsumi pela tela: andar, correr, pular ou virar.
 * Andar e correr vão até um ponto sorteado da tela inteira ([x] de 0 a 1).
 * Avança a cada quadro com [step], usando o mesmo relógio da tela.
 */
class KzWander(startX: Float) {
    var x by mutableFloatStateOf(startX)
    var dir by mutableFloatStateOf(1f)
    var action by mutableStateOf("walk")
    var elapsedMs by mutableFloatStateOf(0f)
    private var targetX = startX
    private var lastMs = -1f
    private val rnd = java.util.Random()

    private fun choose() {
        val r = rnd.nextFloat()
        action = when {
            r < 0.35f -> "walk"
            r < 0.6f -> "run"
            r < 0.8f -> "jump"
            else -> "turn"
        }
        elapsedMs = 0f
        when (action) {
            "walk", "run" -> {
                targetX = 0.03f + rnd.nextFloat() * 0.94f
                dir = if (targetX >= x) 1f else -1f
            }
            "turn" -> dir = -dir
        }
    }

    fun step(nowMs: Float) {
        if (lastMs < 0f) {
            lastMs = nowMs
            choose()
            return
        }
        val dt = (nowMs - lastMs).coerceAtMost(100f)
        lastMs = nowMs
        elapsedMs += dt
        when (action) {
            "walk", "run" -> {
                val speed = if (action == "run") 0.22f else 0.12f // fração da tela por segundo
                val move = speed * dt / 1000f
                val dist = targetX - x
                if (kotlin.math.abs(dist) <= move) {
                    x = targetX
                    choose()
                } else {
                    dir = if (dist > 0f) 1f else -1f
                    x += dir * move
                }
            }
            "jump" -> if (elapsedMs >= KzAnim.JUMP_MS) choose()
            "turn" -> if (elapsedMs >= KzAnim.TURN_MS) choose()
        }
    }

    /** Quadro atual da ação em andamento */
    fun pick(): Pair<String, Int> {
        val n = KzAnim.framesOf(action)
        val frame = ((elapsedMs / 1000f) * KzAnim.fpsOf(action)).toInt() % n
        return action to frame
    }

    /** Altura do pulo agora (em dp) */
    fun jumpLift(): Float =
        if (action == "jump") KzAnim.jumpLiftAt(elapsedMs / KzAnim.JUMP_MS) else 0f
}

/**
 * Desenha a ação atual da Natsumi a partir das folhas de quadros (strip horizontal).
 * [pick] devolve a ação e o quadro atuais, lidos na hora de desenhar para não recompor a tela.
 */
@Composable
fun KzStripSprite(id: String, pick: () -> Pair<String, Int>, modifier: Modifier) {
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
        val (action, frame) = pick()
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
