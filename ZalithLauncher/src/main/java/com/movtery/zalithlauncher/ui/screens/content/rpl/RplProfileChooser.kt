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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.RendererSettings
import com.movtery.zalithlauncher.game.renderer.renderers.KopperZinkRenderer
import com.movtery.zalithlauncher.game.renderer.renderers.MobileGluesRenderer
import com.movtery.zalithlauncher.setting.enums.RplProfile

/** Resolution (%) the Performance profile sets in the renderer, and the Quality profile restores */
private const val PERFORMANCE_RESOLUTION = 75
private const val QUALITY_RESOLUTION = 100
private const val POTATO_RESOLUTION = 60

/**
 * Picks a profile everywhere it is shown. The game options part is still written at launch;
 * the resolution is saved now so the renderer screen shows the value that is really used.
 * Manual changes nothing.
 */
fun chooseRplProfile(profile: RplProfile) {
    LauncherSettings.rplProfile.save(profile)
    when (profile) {
        RplProfile.MANUAL -> Unit
        RplProfile.PERFORMANCE -> {
            RendererSettings.resolutionRatio.save(PERFORMANCE_RESOLUTION)
            RendererSettings.renderer.save(MobileGluesRenderer.getUniqueIdentifier())
        }
        RplProfile.QUALITY -> {
            RendererSettings.resolutionRatio.save(QUALITY_RESOLUTION)
            RendererSettings.renderer.save(KopperZinkRenderer.getUniqueIdentifier())
        }
        RplProfile.POTATO -> {
            RendererSettings.resolutionRatio.save(POTATO_RESOLUTION)
            RendererSettings.renderer.save(MobileGluesRenderer.getUniqueIdentifier())
        }
    }
}

/**
 * Profile buttons (Manual / Desempenho / Qualidade).
 * @param showDescription also explain what the active profile sets (used in the renderer screen only)
 */
@Composable
fun RplProfileChooser(
    modifier: Modifier = Modifier,
    showDescription: Boolean = false
) {
    val profile = LauncherSettings.rplProfile.state
    val shape = RoundedCornerShape(50)
    val base = LocalContentColor.current
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RplProfile.entries.forEach { entry ->
                val selected = entry == profile
                Text(
                    modifier = Modifier
                        .clip(shape)
                        .background(if (selected) primary else Color.Transparent)
                        .border(1.dp, base.copy(alpha = 0.3f), shape)
                        .clickable { chooseRplProfile(entry) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    text = stringResource(
                        when (entry) {
                            RplProfile.MANUAL -> R.string.rpl_profile_manual
                            RplProfile.PERFORMANCE -> R.string.rpl_profile_performance
                            RplProfile.QUALITY -> R.string.rpl_profile_quality
                            RplProfile.POTATO -> R.string.rpl_profile_potato
                        }
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) onPrimary else base,
                    maxLines = 1
                )
            }
        }
        if (showDescription) {
            Text(
                modifier = Modifier.alpha(0.75f),
                text = stringResource(
                    when (profile) {
                        RplProfile.MANUAL -> R.string.rpl_profile_manual_desc
                        RplProfile.PERFORMANCE -> R.string.rpl_profile_performance_desc
                        RplProfile.QUALITY -> R.string.rpl_profile_quality_desc
                        RplProfile.POTATO -> R.string.rpl_profile_potato_desc
                    }
                ),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
