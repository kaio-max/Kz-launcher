/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Licensed under the GNU Lesser General Public License v3 or later (see the project LICENSE file).
 */

package com.movtery.zalithlauncher.ui.theme.festivals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.utils.festival.Festival
import kotlin.math.sin

/**
 * Enfeites de Natal por cima da interface, no estilo do mockup:
 * fio de luzes coloridas no topo (piscando), neve caindo e um boneco de neve
 * com lanterna no canto de baixo à direita.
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

private val BulbColors = listOf(
    Color(0xFFFF3B5C), // vermelho
    Color(0xFF3B82FF), // azul
    Color(0xFF34E06B), // verde
    Color(0xFFFFD43B), // amarelo
    Color(0xFFFF4FD8), // rosa
    Color(0xFFFFF4D6), // branco quente
)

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

    Box(modifier) {
        // Neve caindo por toda a tela
        Canvas(Modifier.fillMaxSize()) {
            drawSnowfall(time) { v -> v * density }
        }

        // Fio de luzes piscando no topo
        Canvas(Modifier.fillMaxSize()) {
            drawFairyLights(time) { v -> v * density }
        }

        // Boneco de neve com lanterna, canto de baixo à direita
        Image(
            painter = painterResource(R.drawable.kz_xmas_snowman),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 4.dp)
                .size(96.dp)
        )
    }
}

/** Fio com três vãos caindo, e uma lâmpada por ponto, cada uma piscando em tempo próprio. */
private fun DrawScope.drawFairyLights(t: Float, dp: (Float) -> Float) {
    val w = size.width
    val spans = 3
    val bulbsPerSpan = 7
    val top = dp(3f)
    val sag = dp(11f)
    val wire = Path()
    for (s in 0 until spans) {
        val x0 = w * s / spans
        val x1 = w * (s + 1) / spans
        for (k in 0..24) {
            val u = k / 24f
            val x = x0 + (x1 - x0) * u
            val y = top + sag * 4f * u * (1f - u)
            if (s == 0 && k == 0) wire.moveTo(x, y) else wire.lineTo(x, y)
        }
    }
    drawPath(wire, Color(0x66FFFFFF), style = Stroke(width = dp(1f)))

    var idx = 0
    for (s in 0 until spans) {
        val x0 = w * s / spans
        val x1 = w * (s + 1) / spans
        for (k in 0 until bulbsPerSpan) {
            val u = (k + 0.5f) / bulbsPerSpan
            val x = x0 + (x1 - x0) * u
            val y = top + sag * 4f * u * (1f - u)
            val color = BulbColors[idx % BulbColors.size]
            val blink = 0.55f + 0.45f * sin(t * 2.4f + idx * 1.7f)
            drawCircle(color.copy(alpha = 0.25f * blink), dp(6f), Offset(x, y + dp(4f)))
            drawCircle(color.copy(alpha = 0.95f * blink), dp(2.6f), Offset(x, y + dp(4f)))
            idx++
        }
    }
}

private fun DrawScope.drawSnowfall(t: Float, dp: (Float) -> Float) {
    val w = size.width
    val h = size.height
    // Flocos suaves (núcleo claro que some nas bordas), caindo devagar e balançando
    for (i in 0 until 46) {
        val a = (i * 0.618034f) % 1f
        val b = (i * 0.381966f + 0.37f) % 1f
        val speed = 0.03f + b * 0.04f
        val fall = (b * 3f + t * speed) % 1f
        val sway = sin(t * (0.4f + a * 0.5f) + i) * dp(10f)
        val x = (((a * w + sway) % w) + w) % w
        val y = fall * h
        val r = dp(1.5f + b * 2.5f) * 2.2f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0f)),
                center = Offset(x, y),
                radius = r
            ),
            radius = r,
            center = Offset(x, y)
        )
    }
}
