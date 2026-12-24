/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
 * Licensed under the GNU Lesser General Public License v3 or later (see the project LICENSE file).
 */

package com.movtery.zalithlauncher.ui.theme.festivals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.utils.festival.Festival
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Enfeites de Natal: a arte pronta (luzes no topo, boneco de neve com lanterna
 * e monte de neve embaixo) com fundo preto, aplicada em modo "Tela" para o preto sumir.
 * Só aparece no Natal, na tela inicial com fundo padrão, e respeita a opção de efeitos.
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
    val context = LocalContext.current
    val scene = remember {
        android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.kz_xmas_scene).asImageBitmap()
    }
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
        // Neve caindo reta, por trás do conteúdo
        Canvas(Modifier.fillMaxSize()) {
            drawSnowfall(time) { v -> v * density }
        }

        // Arte pronta: faixa de luzes no topo e cena de neve embaixo
        Canvas(Modifier.fillMaxSize()) {
            drawScene(scene, time)
        }
    }
}

/**
 * Desenha a faixa do topo (luzes) e a faixa de baixo (boneco e neve),
 * escaladas pela largura da tela. Modo Tela faz o fundo preto desaparecer.
 */
private fun DrawScope.drawScene(scene: ImageBitmap, t: Float) {
    val bw = scene.width
    val bh = scene.height
    val scale = size.width / bw
    val glow = 0.85f + 0.15f * sin(t * 2.2f)

    // Luzes: 0% a 15% da imagem
    val topH = (bh * 0.15f).roundToInt()
    drawImage(
        image = scene,
        srcOffset = IntOffset(0, 0),
        srcSize = IntSize(bw, topH),
        dstOffset = IntOffset(0, 0),
        dstSize = IntSize(size.width.roundToInt(), (topH * scale).roundToInt()),
        alpha = glow,
        blendMode = BlendMode.Screen
    )

    // Boneco e neve: 49% a 100% da imagem, colada no fundo da tela
    val botStart = (bh * 0.49f).roundToInt()
    val botH = bh - botStart
    val dstH = (botH * scale).roundToInt()
    drawImage(
        image = scene,
        srcOffset = IntOffset(0, botStart),
        srcSize = IntSize(bw, botH),
        dstOffset = IntOffset(0, size.height.roundToInt() - dstH),
        dstSize = IntSize(size.width.roundToInt(), dstH),
        blendMode = BlendMode.Screen
    )
}

private fun DrawScope.drawSnowfall(t: Float, dp: (Float) -> Float) {
    val w = size.width
    val h = size.height
    // Flocos suaves, caindo reto e devagar
    for (i in 0 until 46) {
        val a = (i * 0.618034f) % 1f
        val b = (i * 0.381966f + 0.37f) % 1f
        val speed = 0.03f + b * 0.04f
        val fall = (b * 3f + t * speed) % 1f
        val x = a * w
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
