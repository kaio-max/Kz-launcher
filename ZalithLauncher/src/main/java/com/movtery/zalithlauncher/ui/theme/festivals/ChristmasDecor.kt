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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.utils.festival.Festival
import kotlin.math.sin

/**
 * Enfeites de Natal por cima da interface, usando a arte do mockup:
 * fio de luzes no topo, boneco de neve com lanterna no canto de baixo,
 * um monte de neve no canto esquerdo e neve caindo.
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

    Box(modifier) {
        // Neve caindo por toda a tela
        Canvas(Modifier.fillMaxSize()) {
            drawSnowfall(time) { v -> v * density }
        }

        // Monte de neve no canto de baixo à esquerda
        Canvas(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.6f)
                .height(20.dp)
        ) {
            drawSnowDrift()
        }

        // Fio de luzes no topo; o brilho oscila suavemente
        Image(
            painter = painterResource(R.drawable.kz_xmas_lights),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .graphicsLayer { alpha = 0.8f + 0.2f * sin(time * 2.2f) }
        )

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

private fun DrawScope.drawSnowDrift() {
    val w = size.width
    val h = size.height
    // (centro em fração da largura, raio em fração da largura)
    val mounds = listOf(0.12f to 0.22f, 0.32f to 0.16f, 0.5f to 0.14f)
    for ((cx, r) in mounds) {
        drawOval(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(cx * w - r * w, h * 0.35f),
            size = Size(2 * r * w, h * 1.3f)
        )
    }
}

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
