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

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.movtery.zalithlauncher.R

/**
 * Banners of the Minecraft updates, loaded when needed from the Minecraft Wiki (images by Mojang Studios).
 * Families without a banner here keep the drawn landscape.
 */
object RplCovers {
    private const val BASE = "https://minecraft.wiki/images/"

    private val java = mapOf(
        "1.21" to "1.21_banner.jpg",
        "1.20" to "1.20_banner.jpg",
        "1.19" to "1.19_banner.jpg",
        "1.18" to "Java_Edition_1.17.jpg",
        "1.17" to "Java_Edition_1.17.jpg",
        "1.15" to "BuzzyBeesJava.jpg",
        "1.13" to "Update_Aquatic.jpeg",
        "1.12" to "World_of_Color_Update.png",
        "1.11" to "ExplorationUpdateJava.png"
    )

    private val bedrock = mapOf(
        "1.21" to "1.21_Bedrock_Banner.jpeg",
        "1.20" to "Bedrock_1.20.0_banner.jpg",
        "1.19" to "1.19BedrockBanner.jpg",
        "1.18" to "Bedrock_Edition_1.17.0.jpg",
        "1.17" to "Bedrock_Edition_1.17.0.jpg"
    )

    fun url(familyKey: String, bedrock: Boolean): String? =
        (if (bedrock) this.bedrock else java)[familyKey]?.let { BASE + Uri.encode(it) }

    /** "1.21.80.3" -> "1.21" */
    fun familyOfVersionName(versionName: String?): String? {
        val parts = versionName?.split('.') ?: return null
        return if (parts.size >= 2 && parts[0] == "1") parts[0] + "." + parts[1] else null
    }
}

/** Java / Bedrock switch shown in the version list header */
@Composable
fun EditionToggle(
    bedrock: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    val base = LocalContentColor.current
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    Row(
        modifier = modifier
            .clip(shape)
            .background(base.copy(alpha = 0.10f))
            .border(1.dp, base.copy(alpha = 0.22f), shape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        listOf(false to R.string.rpl_edition_java, true to R.string.rpl_edition_bedrock).forEach { (isBedrock, label) ->
            val selected = bedrock == isBedrock
            Text(
                modifier = Modifier
                    .clip(shape)
                    .background(if (selected) primary else Color.Transparent)
                    .clickable { onChange(isBedrock) }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                text = stringResource(label),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) onPrimary else base,
                maxLines = 1
            )
        }
    }
}

/**
 * What can really be done with Bedrock: it is a different app, so it cannot be installed or
 * switched by this launcher. The panel shows the installed version and opens the app (or the store).
 */
@Composable
fun BedrockPanel(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val installedVersion = remember { RplBedrock.installedVersion(context) }
    val installed = installedVersion != null || RplBedrock.isInstalled(context)
    val coverKey = RplCovers.familyOfVersionName(installedVersion) ?: "1.21"
    val coverUrl = RplCovers.url(coverKey, bedrock = true)
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(260.dp)
                .height(150.dp)
                .clip(shape)
                .background(Color(0xFF1D2B3A))
                .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
        ) {
            if (coverUrl != null) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            Text(
                text = stringResource(R.string.rpl_bedrock_title),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = if (installedVersion != null) stringResource(R.string.rpl_bedrock_installed, installedVersion)
                else if (installed) stringResource(R.string.rpl_bedrock_installed_unknown)
                else stringResource(R.string.rpl_bedrock_missing),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                modifier = Modifier.alpha(0.75f),
                text = stringResource(R.string.rpl_bedrock_note),
                style = MaterialTheme.typography.bodySmall
            )
            FilledTonalButton(
                modifier = Modifier.fillMaxWidth(0.6f),
                onClick = { RplBedrock.open(context) }
            ) {
                Text(
                    text = stringResource(
                        if (installed) R.string.rpl_bedrock_open else R.string.rpl_bedrock_store
                    )
                )
            }
        }
    }
}
