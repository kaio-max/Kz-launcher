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
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Ações animadas por personagem, com a quantidade de quadros de cada folha.
 * Os strips ficam em assets/kz/anim/<id>_<ação>.webp, quadros lado a lado.
 * O Hoshi só tem uma folha: a mesma serve para andar e para ficar parada.
 */
object KzAnim {
    private val frames: Map<String, Map<String, Int>> = mapOf(
        "natsumi" to mapOf("walk" to 11, "run" to 8, "jump" to 6, "turn" to 8),
        "hikari" to mapOf("walk" to 8, "run" to 8),
        "ryota" to mapOf("walk" to 11, "trick" to 8),
        "kaori" to mapOf("walk" to 8, "magic" to 8),
        "kiyoshi" to mapOf("walk" to 8, "run" to 8, "hit" to 8),
        "hayato" to mapOf("walk" to 8, "idle" to 6, "turn" to 6),
        "reina" to mapOf("walk" to 8, "idle" to 6, "jump" to 6),
        "ayame" to mapOf("walk" to 8, "idle" to 6),
        "hoshi" to mapOf("walk" to 6, "idle" to 6),
        "kohaku" to mapOf("walk" to 8, "stun" to 3, "shoot" to 8),
        "koharu" to mapOf("walk" to 8, "idle" to 6),
        "shiori" to mapOf("walk" to 8, "idle" to 6),
        "itsuki" to mapOf("walk" to 8),
        "mizuki" to mapOf("walk" to 8),
        "raiko" to mapOf("walk" to 8, "magic" to 8),
        "mayu" to mapOf("walk" to 8, "magic" to 8),
        "senji" to mapOf("walk" to 8, "idle" to 8),
        "azuki" to mapOf("walk" to 8, "magic" to 8),
    )

    const val JUMP_MS = 2_000f
    const val TURN_MS = 1_300f
    const val IDLE_MS = 2_000f
    /** Pausa de costas depois de virar */
    const val HOLD_MS = 10_000f

    fun isAnimated(id: String): Boolean = frames.containsKey(id)

    fun actionsOf(id: String): Set<String> = frames[id]?.keys ?: emptySet()

    /** Quantos quadros a ação tem na folha do personagem */
    fun framesOf(id: String, action: String): Int = frames[id]?.get(action) ?: 1

    /** Velocidade (quadros por segundo) de cada ação */
    fun fpsOf(action: String): Float = when (action) {
        "walk" -> 6f
        "run" -> 8f
        "jump" -> 4f
        "turn" -> 6f
        "idle" -> 4f
        "stun" -> 3f
        "magic" -> 6f
        "shoot" -> 8f
        "hit" -> 6f
        "trick" -> 6f
        else -> 5f
    }

    /** Arquivo da folha usado por cada ação (o Hoshi usa a mesma folha para andar e parar) */
    fun sheetOf(id: String, action: String): String = if (id == "hoshi") "walk" else action

    /** Altura do pulo (em dp) no ponto p (0..1) da ação de pular */
    fun jumpLiftAt(p: Float): Float = 26f * sin(p.coerceIn(0f, 1f) * Math.PI.toFloat())
}

/**
 * Movimentos aleatórios de um personagem animado pela tela inteira.
 * Só sorteia as ações que a folha dele tem: andar e correr vão até um ponto sorteado
 * da tela ([x] de 0 a 1); pular, virar e parado acontecem no lugar.
 * Avança a cada quadro com [step], usando o relógio da tela.
 */
class KzWander(private val id: String, startX: Float) {
    var x by mutableFloatStateOf(startX)
    var dir by mutableFloatStateOf(1f)
    var action by mutableStateOf("walk")
    var elapsedMs by mutableFloatStateOf(0f)
    private var targetX = startX
    private var holding = false
    private var lastMs = -1f
    private val rnd = java.util.Random()
    private val available = KzAnim.actionsOf(id)

    private fun choose() {
        val options = listOf(
            "walk" to 35, "run" to 25, "jump" to 20, "turn" to 20, "idle" to 20, "stun" to 12, "magic" to 14, "shoot" to 14, "hit" to 14, "trick" to 14
        ).filter { it.first in available }
        val total = options.sumOf { it.second }.coerceAtLeast(1)
        var r = rnd.nextInt(total)
        action = options.firstOrNull { o -> (r - o.second).also { r = it } < 0 }?.first ?: "walk"
        elapsedMs = 0f
        holding = false
        when (action) {
            "walk", "run" -> {
                targetX = 0.03f + rnd.nextFloat() * 0.94f
                dir = if (targetX >= x) 1f else -1f
            }
            "turn" -> dir = -dir
            "trick" -> dir = if (x < 0.5f) 1f else -1f // vira para o lado com mais espaço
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
                if (abs(dist) <= move) {
                    x = targetX
                    choose()
                } else {
                    dir = if (dist > 0f) 1f else -1f
                    x += dir * move
                }
            }
            "jump" -> if (elapsedMs >= KzAnim.JUMP_MS) choose()
            "turn" -> if (!holding && elapsedMs >= KzAnim.TURN_MS) {
                // Terminou de virar: fica parado de costas por um tempo
                holding = true
                elapsedMs = 0f
            } else if (holding && elapsedMs >= KzAnim.HOLD_MS) {
                choose()
            }
            "trick" -> {
                // Manobra de skate: anda pra frente; na hora do mortal (flip) recua um pouco
                val inFlip = elapsedMs in 500f..1000f
                val v = if (inFlip) -0.06f else 0.10f // fração da tela por segundo
                x = (x + dir * v * dt / 1000f).coerceIn(0.02f, 0.98f)
                if (elapsedMs >= KzAnim.IDLE_MS) choose()
            }
            "idle", "stun", "magic", "shoot", "hit" -> if (elapsedMs >= KzAnim.IDLE_MS) choose()
        }
    }

    /** Ação e quadro atuais */
    fun pick(): Pair<String, Int> {
        if (action == "turn" && holding) return "turn" to (KzAnim.framesOf(id, "turn") - 1)
        val n = KzAnim.framesOf(id, action)
        val frame = ((elapsedMs / 1000f) * KzAnim.fpsOf(action)).toInt() % n
        return action to frame
    }

    /** Altura do pulo agora (em dp) */
    fun jumpLift(): Float =
        if (action == "jump") KzAnim.jumpLiftAt(elapsedMs / KzAnim.JUMP_MS) else 0f
}

/**
 * Desenha a ação atual do personagem a partir das folhas de quadros (strip horizontal).
 * [pick] devolve a ação e o quadro atuais, lidos na hora de desenhar para não recompor a tela.
 */
/** Altura do quadro de referência (Natsumi); os outros personagens são desenhados na mesma escala. */
private const val KZ_REF_CANVAS_H = 418f

@Composable
fun KzStripSprite(id: String, pick: () -> Pair<String, Int>, modifier: Modifier) {
    val context = LocalContext.current
    val sheets by produceState<Map<String, ImageBitmap>>(emptyMap(), id) {
        value = withContext(Dispatchers.IO) {
            KzAnim.actionsOf(id).mapNotNull { action ->
                val file = KzAnim.sheetOf(id, action)
                runCatching {
                    context.assets.open("kz/anim/${id}_$file.webp").use { input ->
                        BitmapFactory.decodeStream(input)?.asImageBitmap()
                    }
                }.getOrNull()?.let { action to it }
            }.toMap()
        }
    }
    Canvas(modifier) {
        val (action, frame) = pick()
        val bmp = sheets[action] ?: return@Canvas
        val count = KzAnim.framesOf(id, action)
        val fw = bmp.width / count
        val fh = bmp.height
        // Escala única do personagem, medida pela caminhada: ação com célula mais larga (tiro, magia) não encolhe
        // Escala fixa: o corpo tem o mesmo tamanho em todos os personagens (a altura de referência é a do Natsumi).
        // Os pés ficam alinhados na parte de baixo do quadro.
        val scale = size.height / KZ_REF_CANVAS_H
        val dw = (fw * scale).roundToInt()
        val dh = (fh * scale).roundToInt()
        drawImage(
            image = bmp,
            srcOffset = IntOffset(frame * fw, 0),
            srcSize = IntSize(fw, fh),
            dstOffset = IntOffset(((size.width - dw) / 2f).roundToInt(), (size.height - dh).roundToInt()),
            dstSize = IntSize(dw, dh),
            filterQuality = FilterQuality.None
        )
    }
}
