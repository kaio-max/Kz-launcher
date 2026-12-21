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

import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.shadow
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.contract.MediaPickerContract
import com.movtery.zalithlauncher.coroutine.Task
import com.movtery.zalithlauncher.coroutine.TaskSystem
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.androidText
import com.movtery.zalithlauncher.utils.string.getMessageOrToString
import com.movtery.zalithlauncher.viewmodel.BackgroundViewModel
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Lets the player change the launcher background from any screen:
 * presets, an own image/video from the gallery, or no background. The app colors follow the choice.
 */
@Composable
fun RplBackgroundDialog(
    backgroundViewModel: BackgroundViewModel,
    submitError: (ErrorViewModel.ThrowableMessage) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedId = LauncherSettings.rplBackgroundPreset.state
    //Kz Launcher: brilho e enquadramento do wallpaper da Home
    val brightness = LauncherSettings.homeWallpaperBrightness.state
    val homeWallpaper = rememberActiveHomeWallpaper()
    //Fundo da galeria (imagem) usado no editor quando a Home não tem foto própria
    val galleryFile = backgroundViewModel.backgroundFile
    val galleryBitmap by produceState<ImageBitmap?>(null, galleryFile, backgroundViewModel.isImage) {
        value = if (backgroundViewModel.isImage) {
            withContext(Dispatchers.IO) { decodeSampledFile(galleryFile.path) }
        } else null
    }
    val editBitmap = homeWallpaper ?: galleryBitmap
    var showFrameEditor by remember { mutableStateOf(false) }
    if (showFrameEditor && editBitmap != null) {
        RplFrameEditor(bitmap = editBitmap, onDismiss = { showFrameEditor = false })
    }
    val dim = LauncherSettings.launcherBackgroundDim.state
    val hasBackground = backgroundViewModel.isValid

    val importErrorText = stringResource(R.string.error_import_image)

    //music (for still and animated images) and the sound of video backgrounds
    val musicRevision = RplMusic.revision.intValue
    val musicName = LauncherSettings.rplMusicName.state
    val musicEnabled = LauncherSettings.rplMusicEnabled.state
    val musicVolume = LauncherSettings.rplMusicVolume.state
    val videoVolume = LauncherSettings.videoBackgroundVolume.state
    val hasMusic = musicRevision >= 0 && RplMusic.hasFile()
    //Kz Launcher: biblioteca de músicas (lista atualizada quando muda)
    val musicNames = remember(musicRevision) { RplMusic.names() }
    val musicCurrent = remember(musicRevision) { RplMusic.currentIndex() }
    val musicFailedText = stringResource(R.string.rpl_music_failed)
    val musicPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching { RplMusic.import(context, uri) }
                    .onFailure { Toast.makeText(context, musicFailedText, Toast.LENGTH_LONG).show() }
            }
        }
    }
    val filePicker = rememberLauncherForActivityResult(
        contract = MediaPickerContract(
            allowImages = true,
            allowVideos = true,
            allowMultiple = false
        )
    ) { result ->
        if (result != null) {
            TaskSystem.submitTask(
                Task.runTask(
                    dispatcher = Dispatchers.IO,
                    task = { task ->
                        task.updateMessage(androidText(R.string.settings_launcher_background_importing))
                        backgroundViewModel.import(context, result[0] /* single element, allowMultiple = false */)
                    },
                    onError = { th ->
                        backgroundViewModel.delete()
                        submitError(
                            ErrorViewModel.ThrowableMessage(
                                title = androidText(importErrorText),
                                message = androidText(th.getMessageOrToString())
                            )
                        )
                    }
                )
            )
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .widthIn(max = 720.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = stringResource(R.string.rpl_bg_title),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    modifier = Modifier.alpha(0.7f),
                    text = stringResource(R.string.rpl_bg_hint),
                    style = MaterialTheme.typography.bodySmall
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RplBackgrounds.Preset.entries.forEach { preset ->
                        PresetTile(
                            preset = preset,
                            selected = selectedId == preset.id,
                            onClick = { RplBackgrounds.applyPresetTheme(preset) }
                        )
                    }
                }

                //Kz Launcher: brilho do wallpaper da Home (no lugar da transparência dos painéis)
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            modifier = Modifier.weight(1f),
                            text = stringResource(R.string.rpl_bg_brightness),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "$brightness%",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Slider(
                        value = brightness.toFloat(),
                        onValueChange = { LauncherSettings.homeWallpaperBrightness.save(it.roundToInt()) },
                        valueRange = 20f..180f,
                        enabled = hasBackground || homeWallpaper != null
                    )
                }

                //Kz Launcher: darkening, for readability over a bright wallpaper
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.rpl_bg_dim),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "$dim%",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Slider(
                        value = dim.toFloat(),
                        onValueChange = { LauncherSettings.launcherBackgroundDim.save(it.roundToInt()) },
                        valueRange = 0f..70f,
                        enabled = hasBackground
                    )
                }

                //Music
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.rpl_music_title),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        modifier = Modifier.alpha(0.7f),
                        text = if (hasMusic) musicName.ifBlank { stringResource(R.string.rpl_music_chosen) }
                        else stringResource(R.string.rpl_music_none),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(onClick = { musicPicker.launch(arrayOf("audio/*")) }) {
                            Text(text = stringResource(R.string.rpl_music_pick))
                        }
                        OutlinedButton(
                            enabled = hasMusic,
                            onClick = { RplMusic.remove() }
                        ) {
                            Text(text = stringResource(R.string.rpl_music_remove))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(R.string.rpl_music_play),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Switch(
                            checked = musicEnabled,
                            enabled = hasMusic,
                            onCheckedChange = {
                                LauncherSettings.rplMusicEnabled.save(it)
                                RplMusic.apply()
                            }
                        )
                    }
                    //Kz Launcher: toque numa música para tocar; a atual vem marcada com ▶
                    if (musicNames.isNotEmpty()) {
                        //Busca simples: filtra as músicas da biblioteca pelo nome
                        var musicQuery by remember { mutableStateOf("") }
                        androidx.compose.material3.OutlinedTextField(
                            value = musicQuery,
                            onValueChange = { musicQuery = it },
                            singleLine = true,
                            label = { Text(text = stringResource(R.string.rpl_music_search)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Column {
                            musicNames.forEachIndexed { i, name ->
                                if (musicQuery.isBlank() || name.contains(musicQuery.trim(), ignoreCase = true)) {
                                    Text(
                                        text = (if (i == musicCurrent) "▶  " else "") + name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (i == musicCurrent) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { RplMusic.select(i) }
                                            .padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            modifier = Modifier.weight(1f),
                            text = stringResource(R.string.rpl_music_volume),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(text = "$musicVolume%", style = MaterialTheme.typography.labelMedium)
                    }
                    Slider(
                        value = musicVolume.toFloat(),
                        onValueChange = {
                            LauncherSettings.rplMusicVolume.save(it.roundToInt())
                            RplMusic.apply()
                        },
                        valueRange = 0f..100f,
                        enabled = hasMusic
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            modifier = Modifier.weight(1f),
                            text = stringResource(R.string.rpl_video_volume),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(text = "$videoVolume%", style = MaterialTheme.typography.labelMedium)
                    }
                    Slider(
                        value = videoVolume.toFloat(),
                        onValueChange = { LauncherSettings.videoBackgroundVolume.save(it.roundToInt()) },
                        valueRange = 0f..100f,
                        enabled = backgroundViewModel.isVideo
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(onClick = { filePicker.launch(Unit) }) {
                        Text(text = stringResource(R.string.rpl_bg_gallery))
                    }
                    OutlinedButton(
                        enabled = hasBackground,
                        onClick = {
                            scope.launch {
                                runCatching { RplBackgrounds.remove(backgroundViewModel) }
                            }
                        }
                    ) {
                        Text(text = stringResource(R.string.rpl_bg_remove))
                    }
                    //Kz Launcher: abre o editor de enquadramento (só arrastar e aproximar)
                    OutlinedButton(
                        enabled = editBitmap != null,
                        onClick = { showFrameEditor = true }
                    ) {
                        Text(text = stringResource(R.string.rpl_bg_frame))
                    }
                    //Kz Launcher: back to the first-run wallpaper and the default look
                    OutlinedButton(
                        onClick = {
                            LauncherSettings.backgroundBlur.save(0)
                            LauncherSettings.launcherBackgroundOpacity.save(80)
                            LauncherSettings.launcherBackgroundDim.save(0)
                            scope.launch {
                                runCatching { RplBackgrounds.applyPreset(backgroundViewModel, RplBackgrounds.Preset.BLACK) }
                            }
                        }
                    ) {
                        Text(text = stringResource(R.string.rpl_bg_restore))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text(text = stringResource(R.string.generic_close))
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetTile(
    preset: RplBackgrounds.Preset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    //Kz Launcher: the selected theme glows in its own color
    val neon = Color(preset.accent)
    Column(
        modifier = Modifier
            .width(72.dp)
            .clickable(onClick = onClick)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .shadow(
                    elevation = if (selected) 10.dp else 0.dp,
                    shape = shape,
                    ambientColor = neon,
                    spotColor = neon
                )
                .clip(shape)
                .background(Brush.linearGradient(listOf(Color(preset.top), Color(preset.bottom))))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) neon else Color.White.copy(alpha = 0.25f),
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    modifier = Modifier.size(16.dp),
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = Color.White
                )
            }
        }
        Text(
            text = stringResource(preset.label),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1
        )
    }
}
