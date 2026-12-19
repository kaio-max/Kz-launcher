/*
 * Zalith Launcher 2
 * Copyright (C) 2025-2026 MovTery <movtery228@qq.com> and contributors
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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp

/** Wallpapers are shown more saturated */
val RplVividFilter: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.35f) })

/** Feathers the picture's own edges (not the screen's), so no hard line shows between it and the blurred fill */
fun Modifier.rplFeatherEdges(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val stops = listOf(0f to Color.Transparent, 0.04f to Color.Black, 0.96f to Color.Black, 1f to Color.Transparent)
        drawRect(Brush.horizontalGradient(*stops.toTypedArray(), startX = 0f, endX = size.width), blendMode = BlendMode.DstIn)
        drawRect(Brush.verticalGradient(*stops.toTypedArray(), startY = 0f, endY = size.height), blendMode = BlendMode.DstIn)
    }

/**
 * Centers a box that has the picture's own proportions, as big as the screen allows without cutting it,
 * and gives it to [content] with feathered edges.
 */
@Composable
fun RplPictureBox(ratio: Float, modifier: Modifier = Modifier, content: @Composable (Modifier) -> Unit) {
    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val byHeight = maxWidth / maxHeight > ratio
        val pictureWidth = if (byHeight) maxHeight * ratio else maxWidth
        val pictureHeight = if (byHeight) maxHeight else maxWidth / ratio
        content(Modifier.size(pictureWidth, pictureHeight).rplFeatherEdges())
    }
}

/**
 * The whole picture, centered on the screen. A blurred, cropped copy of it fills the empty sides.
 */
@Composable
fun RplFramedWallpaper(bitmap: ImageBitmap, modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.fillMaxSize().blur(40.dp),
            contentScale = ContentScale.Crop
        )
        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.20f)))
        RplPictureBox(ratio = bitmap.width.toFloat() / bitmap.height.toFloat(), modifier = Modifier.fillMaxSize()) { pictureModifier ->
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = pictureModifier,
                contentScale = ContentScale.FillBounds
            )
        }
    }
}

/**
 * Default home wallpaper, used until the player picks one: a blue sky with clouds over green hills,
 * drawn here (it is not a copy of any existing picture).
 */
@Composable
fun RplDefaultWallpaper(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.drawBehind {
            val w = size.width
            val h = size.height
            drawRect(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF2B5FC8), Color(0xFF5E9FE6), Color(0xFFCBE6FA)),
                    startY = 0f,
                    endY = h * 0.66f
                )
            )
            //clouds: soft white blobs
            listOf(
                Triple(0.16f, 0.20f, 0.20f),
                Triple(0.50f, 0.12f, 0.28f),
                Triple(0.84f, 0.26f, 0.22f),
                Triple(0.36f, 0.36f, 0.14f),
                Triple(0.70f, 0.42f, 0.12f)
            ).forEach { (x, y, r) ->
                val center = Offset(w * x, h * y)
                val radius = w * r
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0f)),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
            //far hill
            drawHill(w, h, base = 0.60f, lift = 0.10f, top = Color(0xFF8ED45C), bottom = Color(0xFF4C9A2A))
            //near hill, darker and lower on the left
            drawHill(w, h, base = 0.76f, lift = 0.14f, top = Color(0xFF5AAE36), bottom = Color(0xFF2E7A1C))
        }
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHill(
    w: Float,
    h: Float,
    base: Float,
    lift: Float,
    top: Color,
    bottom: Color
) {
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(0f, h * base)
        cubicTo(w * 0.22f, h * (base - lift), w * 0.46f, h * (base + 0.02f), w * 0.66f, h * (base - lift * 0.6f))
        cubicTo(w * 0.84f, h * (base - lift * 1.3f), w * 0.94f, h * (base - lift * 0.4f), w, h * (base - lift * 0.8f))
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(path, Brush.verticalGradient(listOf(top, bottom), startY = h * (base - lift), endY = h))
}
