/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Licensed under the GNU Lesser General Public License v3 or later (see the project LICENSE file).
 */

package com.movtery.zalithlauncher.ui.theme.festivals

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.utils.festival.Festival
import kotlin.math.PI
import kotlin.math.sin

/**
 * Enfeites de Natal por cima da interface: luzinhas piscando na parte de cima,
 * uma névoa branca no topo e um boneco de neve no canto direito de baixo.
 * Só aparece no Natal e respeita a opção de efeitos das festas.
 * Não usa animação infinita (isso travava no aparelho): atualiza a cada quadro.
 */
@Composable
fun ChristmasEffects(
    festivals: List<Festival>,
    modifier: Modifier = Modifier,
) {
    val enabled = LauncherSettings.launcherFestivalEffects.state
    if (!enabled || !festivals.contains(Festival.CHRISTMAS)) return
    ChristmasDecor(modifier)
}

@Composable
private fun ChristmasDecor(modifier: Modifier) {
    var time by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var start = -1L
        while (true) {
            withFrameNanos { now ->
                if (start < 0L) start = now
                time = (now - start) / 1_000_000_000f
            }
        }
    }
    val density = LocalDensity.current.density

    Canvas(modifier) {
        val t = time
        val dp = { v: Float -> v * density }
        drawFog(t)
        drawFairyLights(t, dp)
        drawSnowfall(t, dp)
        drawSnowman(dp)
    }
}

private fun DrawScope.drawFog(t: Float) {
    //névoa branca no topo, com uma faixa que anda devagar
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color.White.copy(alpha = 0.30f), Color.Transparent),
            startY = 0f,
            endY = size.height * 0.32f
        )
    )
    val drift = (sin(t * 0.25f) * 0.5f + 0.5f) * size.width * 0.2f
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent),
            startX = drift - size.width * 0.3f,
            endX = drift + size.width * 0.3f
        ),
        size = Size(size.width, size.height * 0.25f)
    )
}

private fun DrawScope.drawFairyLights(t: Float, dp: (Float) -> Float) {
    val sag = dp(18f)
    val top = dp(10f)
    val wire = Path()
    val steps = 60
    for (i in 0..steps) {
        val u = i / steps.toFloat()
        val x = u * size.width
        val y = top + sag * 4f * u * (1f - u)
        if (i == 0) wire.moveTo(x, y) else wire.lineTo(x, y)
    }
    drawPath(wire, Color(0x66303030), style = androidx.compose.ui.graphics.drawscope.Stroke(width = dp(1.2f)))

    val colors = listOf(
        Color(0xFFFF4D4D), Color(0xFF4DFF88), Color(0xFF4DA6FF),
        Color(0xFFFFD84D), Color(0xFFFFFFFF), Color(0xFFFF7ACB)
    )
    val spacing = dp(38f)
    val count = (size.width / spacing).toInt().coerceAtLeast(2)
    for (i in 0..count) {
        val u = (i * spacing) / size.width
        if (u > 1f) break
        val x = u * size.width
        val y = top + sag * 4f * u * (1f - u)
        //pisca: cada lâmpada tem sua fase, então nunca acendem todas juntas
        val blink = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 3.1f + i * 2.3f).toFloat())
        val color = colors[i % colors.size]
        drawCircle(color.copy(alpha = 0.22f * blink), radius = dp(8f), center = Offset(x, y + dp(4f)))
        drawCircle(color.copy(alpha = blink), radius = dp(3.6f), center = Offset(x, y + dp(4f)))
    }
}

private fun DrawScope.drawSnowman(dp: (Float) -> Float) {
    val cx = size.width - dp(70f)
    val bottom = size.height - dp(12f)
    val r1 = dp(26f)
    val r2 = dp(19f)
    val r3 = dp(14f)
    val y1 = bottom - r1
    val y2 = y1 - r1 - r2 + dp(4f)
    val y3 = y2 - r2 - r3 + dp(4f)
    val snow = Color(0xFFF4F8FF)
    val shade = Color(0xFFC9D8F0)
    val outline = Color(0xFF3A4A66)

    //corpo: três bolas
    drawCircle(snow, r1, Offset(cx, y1))
    drawCircle(snow, r2, Offset(cx, y2))
    drawCircle(snow, r3, Offset(cx, y3))
    drawCircle(shade, r1, Offset(cx, y1), style = androidx.compose.ui.graphics.drawscope.Stroke(width = dp(1f)))
    drawCircle(shade, r2, Offset(cx, y2), style = androidx.compose.ui.graphics.drawscope.Stroke(width = dp(1f)))
    drawCircle(shade, r3, Offset(cx, y3), style = androidx.compose.ui.graphics.drawscope.Stroke(width = dp(1f)))

    //botões do peito
    for (k in -1..1) {
        drawCircle(outline, dp(2f), Offset(cx, y2 - r2 * 0.1f + k * dp(7f)))
    }

    //cachecol vermelho com ponta
    val scarfY = y3 + r3 - dp(2f)
    drawRect(Color(0xFFE53935), Offset(cx - r3 - dp(2f), scarfY), Size((r3 + dp(2f)) * 2, dp(6f)))
    drawRect(Color(0xFFB71C1C), Offset(cx + r3 * 0.2f, scarfY + dp(6f)), Size(dp(5f), dp(12f)))

    //olhos e nariz de cenoura
    drawCircle(outline, dp(2f), Offset(cx - dp(5f), y3 - dp(2f)))
    drawCircle(outline, dp(2f), Offset(cx + dp(5f), y3 - dp(2f)))
    val nose = Path().apply {
        moveTo(cx, y3 + dp(1f))
        lineTo(cx + dp(11f), y3 + dp(3f))
        lineTo(cx, y3 + dp(5f))
        close()
    }
    drawPath(nose, Color(0xFFFF8F00))

    //cartola
    drawRect(outline, Offset(cx - r3 * 0.75f, y3 - r3 - dp(12f)), Size(r3 * 1.5f, dp(12f)))
    drawRect(outline, Offset(cx - r3 * 1.2f, y3 - r3 - dp(2f)), Size(r3 * 2.4f, dp(3f)))
}

/** Neve caindo: cada floco é calculado pelo tempo, sem alocar nada a cada quadro. */
private fun DrawScope.drawSnowfall(t: Float, dp: (Float) -> Float) {
    val w = size.width
    val h = size.height
    for (i in 0 until 70) {
        val a = (i * 0.618034f) % 1f
        val b = (i * 0.381966f + 0.37f) % 1f
        val speed = 0.05f + b * 0.07f
        val fall = (b * 3f + t * speed) % 1f
        val sway = sin(t * (0.6f + a) + i) * dp(14f)
        val x = (((a * w + sway) % w) + w) % w
        val y = fall * h
        val r = dp(1.2f + b * 2.2f)
        drawCircle(Color.White.copy(alpha = 0.5f + 0.4f * a), r, Offset(x, y))
    }
}
