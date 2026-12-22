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

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.R
import kotlinx.coroutines.launch

/** Biblioteca de músicas: salvar, tocar/pausar, colocar no wallpaper, remover e ajustar a velocidade */
@Composable
fun RplMusicLibraryDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val revision = RplMusic.revision.intValue
    val names = remember(revision) { RplMusic.names() }
    val current = remember(revision) { RplMusic.currentIndex() }
    val playing = remember(revision) { RplMusic.isPlaying() }
    var speed by remember(revision) { mutableStateOf(RplMusic.speed()) }
    var menuFor by remember { mutableIntStateOf(-1) }
    var error by remember { mutableStateOf(false) }

    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                error = try {
                    RplMusic.import(context, uri)
                    false
                } catch (_: Exception) {
                    true
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.rpl_lib_close)) }
        },
        title = { Text(stringResource(R.string.rpl_lib_title)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { pick.launch(arrayOf("audio/*")) }) {
                    Text(stringResource(R.string.rpl_lib_add))
                }
                if (error) {
                    Text(stringResource(R.string.rpl_music_error_file))
                }
                if (names.isEmpty()) {
                    Text(stringResource(R.string.rpl_lib_empty))
                }
                names.forEachIndexed { i, name ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            if (i == current) {
                                RplMusic.togglePlay()
                            } else {
                                com.movtery.zalithlauncher.setting.LauncherSettings.rplMusicEnabled.save(true)
                                RplMusic.select(i)
                            }
                        }) {
                            Text(if (i == current && playing) "❚❚" else "▶")
                        }
                        Text(
                            text = name,
                            modifier = Modifier.weight(1f),
                            fontWeight = if (i == current) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(4.dp))
                        Column {
                            TextButton(onClick = { menuFor = i }) { Text("⋮") }
                            DropdownMenu(expanded = menuFor == i, onDismissRequest = { menuFor = -1 }) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.rpl_lib_to_wallpaper)) },
                                    onClick = {
                                        menuFor = -1
                                        RplMusic.setAsWallpaperMusic(i)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.rpl_lib_remove)) },
                                    onClick = {
                                        menuFor = -1
                                        RplMusic.remove(i)
                                    }
                                )
                            }
                        }
                    }
                }
                Text(stringResource(R.string.rpl_lib_speed) + ": " + String.format("%.2f", speed) + "x")
                Slider(
                    value = speed,
                    onValueChange = { speed = it },
                    onValueChangeFinished = { RplMusic.setSpeed(speed) },
                    valueRange = 0.5f..2f
                )
            }
        }
    )
}
