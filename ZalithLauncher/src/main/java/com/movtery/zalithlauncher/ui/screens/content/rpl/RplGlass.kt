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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

//Black and white look: the three accents are graphite tones (white text stays readable on them)
internal val RplBlue = Color(0xFF3F3F46)
internal val RplPurple = Color(0xFF5B5B64)
internal val RplPink = Color(0xFF9A9AA3)

/**
 * Static black / graphite gradient, drawn when the player has no background
 */
@Composable
fun RplBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.drawBehind {
            drawRect(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF000000), Color(0xFF0D0D10), Color(0xFF1C1C21)),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            )

            fun glow(color: Color, x: Float, y: Float, radius: Float) {
                val center = Offset(size.width * x, size.height * y)
                val r = size.width * radius
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color, Color.Transparent),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
            }

            glow(Color.White.copy(alpha = 0.10f), 0.18f, 0.05f, 0.45f)
            glow(Color.White.copy(alpha = 0.07f), 0.88f, 0.95f, 0.45f)
            glow(Color.White.copy(alpha = 0.04f), 0.60f, 0.30f, 0.30f)
        }
    )
}

/**
 * Translucent glass surface with a light edge
 */
fun Modifier.rplGlass(shape: Shape, highlighted: Boolean = false): Modifier = this
    .clip(shape)
    .background(Color.Black.copy(alpha = 0.22f))
    .background(
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (highlighted) 0.28f else 0.14f),
                Color.White.copy(alpha = if (highlighted) 0.10f else 0.04f)
            )
        )
    )
    .border(
        width = if (highlighted) 2.dp else 1.dp,
        brush = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (highlighted) 0.95f else 0.40f),
                Color.White.copy(alpha = if (highlighted) 0.35f else 0.08f)
            )
        ),
        shape = shape
    )
