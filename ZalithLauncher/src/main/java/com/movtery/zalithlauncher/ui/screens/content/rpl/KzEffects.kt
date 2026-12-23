package com.movtery.zalithlauncher.ui.screens.content.rpl

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.random.Random

/**
 * Kz Rest: efeitos de ambiente (caminhada, vento e chuva). Escolhidos pelo botão "Efeitos".
 */
object KzEffects {
    const val WALK = 1
    const val WIND = 2
    const val RAIN = 4

    private val presets = intArrayOf(0, WALK, WIND, RAIN, WALK or WIND or RAIN)
    var mask by mutableIntStateOf(0)

    fun cycle() {
        val i = presets.indexOf(mask)
        mask = presets[(i + 1) % presets.size]
    }

    fun label(): String = when (mask) {
        0 -> "Efeitos: nenhum"
        WALK -> "Efeitos: caminhada"
        WIND -> "Efeitos: vento"
        RAIN -> "Efeitos: chuva"
        else -> "Efeitos: tudo"
    }
}

/** Vento (riscos horizontais) e chuva (gotas diagonais) por cima da tela inteira. Não bloqueia o toque. */
@Composable
fun KzWeatherOverlay(modifier: Modifier) {
    val mask = KzEffects.mask
    val wind = (mask and KzEffects.WIND) != 0
    val rain = (mask and KzEffects.RAIN) != 0
    if (!wind && !rain) return
    val n = 90
    val xs = remember { FloatArray(n) { Random.nextFloat() } }
    val ys = remember { FloatArray(n) { Random.nextFloat() } }
    val sp = remember { FloatArray(n) { 0.6f + Random.nextFloat() * 0.8f } }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                for (i in 0 until n) {
                    if (i < n / 2) {
                        // gotas da chuva: caem em diagonal
                        ys[i] = (ys[i] + dt * 0.9f * sp[i]) % 1f
                        xs[i] = (xs[i] - dt * 0.12f * sp[i] + 1f) % 1f
                    } else {
                        // riscos do vento: deslizam para a direita
                        xs[i] = (xs[i] + dt * 0.35f * sp[i]) % 1f
                    }
                }
                tick++
            }
        }
    }
    Canvas(modifier) {
        val t = tick
        for (i in 0 until n) {
            if (i < n / 2) {
                if (!rain) continue
                val x = xs[i] * size.width
                val y = ys[i] * size.height
                drawLineSafe(Offset(x, y), Offset(x - size.height * 0.02f, y + size.height * 0.035f), 0.5f, 1.4f)
            } else {
                if (!wind) continue
                val x = xs[i] * size.width
                val y = ys[i] * size.height
                drawLineSafe(Offset(x, y), Offset(x + size.width * 0.06f, y), 0.3f, 1.2f)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLineSafe(a: Offset, b: Offset, alpha: Float, widthDp: Float) {
    drawLine(
        color = Color(0xFFDDE8F2).copy(alpha = alpha),
        start = a,
        end = b,
        strokeWidth = widthDp.dp.toPx()
    )
}

/** Poeira que sai dos pés enquanto o personagem anda ou corre. */
@Composable
fun KzDust(active: Boolean, modifier: Modifier) {
    val puffs = remember { ArrayList<FloatArray>() } // [deslocamento x (fração), idade ms, direção]
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(active) {
        var last = 0L
        var acc = 0f
        while (true) {
            withFrameNanos { now ->
                val dtMs = if (last == 0L) 16f else ((now - last) / 1e6f).coerceAtMost(50f)
                last = now
                if (active) {
                    acc += dtMs
                    if (acc >= 420f) {
                        acc = 0f
                        puffs.add(floatArrayOf(Random.nextFloat() * 0.1f - 0.05f, 0f, if (Random.nextBoolean()) 1f else -1f))
                    }
                }
                val it = puffs.iterator()
                while (it.hasNext()) {
                    val p = it.next()
                    p[1] += dtMs
                    if (p[1] > 650f) it.remove() else p[0] += p[2] * dtMs * 0.00008f
                }
                tick++
            }
        }
    }
    Canvas(modifier) {
        val t = tick
        val baseY = size.height - 6.dp.toPx()
        val cx = size.width / 2f
        for (p in puffs) {
            val k = p[1] / 650f
            drawCircle(
                color = Color(0xFFD9CFBB).copy(alpha = (1f - k) * 0.5f),
                radius = (3f + 6f * k).dp.toPx(),
                center = Offset(cx + p[0] * size.width, baseY - k * 10f.dp.toPx())
            )
        }
    }
}
