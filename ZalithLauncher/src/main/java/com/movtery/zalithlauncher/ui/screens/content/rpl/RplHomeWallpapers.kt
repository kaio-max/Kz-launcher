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

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Wallpapers that only show behind the home screen (a small shelf of photo slots).
 * The photos are copied to the app's private storage, so they keep working if the original is deleted.
 */
object RplHomeWallpapers {
    const val SLOTS = 3

    /** Bumped whenever a slot file changes, so the UI reloads the pictures */
    val revision = mutableIntStateOf(0)

    private fun dir(): File = File(PathManager.DIR_FILES_PRIVATE, "rpl_home").also { it.mkdirs() }

    fun slotFile(slot: Int): File = File(dir(), "slot_$slot.img")

    fun has(slot: Int): Boolean = slotFile(slot).let { it.isFile && it.length() > 0 }

    /** Copies the picked image into [slot] and starts using it on the home screen */
    suspend fun import(context: Context, uri: Uri, slot: Int) = withContext(Dispatchers.IO) {
        require(slot in 0 until SLOTS)
        val tmp = File(dir(), "slot_$slot.tmp")
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("cannot open $uri")
            input.use { source -> tmp.outputStream().use { out -> source.copyTo(out) } }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(tmp.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("not an image")

            val target = slotFile(slot)
            target.delete()
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
            }
        } finally {
            tmp.delete()
        }
        LauncherSettings.rplHomeWallpaperSlot.save(slot)
        revision.intValue++
    }

    fun remove(slot: Int) {
        slotFile(slot).delete()
        if (LauncherSettings.rplHomeWallpaperSlot.getValue() == slot) {
            LauncherSettings.rplHomeWallpaperSlot.save(-1)
        }
        revision.intValue++
    }

    fun use(slot: Int) {
        if (has(slot)) LauncherSettings.rplHomeWallpaperSlot.save(slot)
    }

    fun stopUsing() {
        LauncherSettings.rplHomeWallpaperSlot.save(-1)
    }

    /** Decodes with a sampling factor so big photos do not eat memory */
    fun decode(file: File, maxSide: Int): Bitmap? {
        if (!file.isFile) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }
}

/** The wallpaper chosen for the home screen, or null when none is in use */
@Composable
fun rememberActiveHomeWallpaper(): ImageBitmap? {
    val slot = LauncherSettings.rplHomeWallpaperSlot.state
    val revision = RplHomeWallpapers.revision.intValue
    val bitmap by produceState<ImageBitmap?>(initialValue = null, slot, revision) {
        value = if (slot in 0 until RplHomeWallpapers.SLOTS) {
            withContext(Dispatchers.IO) {
                runCatching {
                    RplHomeWallpapers.decode(RplHomeWallpapers.slotFile(slot), 1920)?.asImageBitmap()
                }.getOrNull()
            }
        } else null
    }
    return bitmap
}

@Composable
private fun rememberSlotThumbnail(slot: Int): ImageBitmap? {
    val revision = RplHomeWallpapers.revision.intValue
    val bitmap by produceState<ImageBitmap?>(initialValue = null, slot, revision) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (RplHomeWallpapers.has(slot)) {
                    RplHomeWallpapers.decode(RplHomeWallpapers.slotFile(slot), 256)?.asImageBitmap()
                } else null
            }.getOrNull()
        }
    }
    return bitmap
}

/**
 * A row of square slots with a photo icon. Tap an empty slot to choose a photo,
 * tap a filled one to use it as the home wallpaper, swap it or delete it.
 */
@Composable
fun HomeWallpaperShelf(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val active = LauncherSettings.rplHomeWallpaperSlot.state
    var menuSlot by remember { mutableIntStateOf(-1) }
    var pickingSlot by remember { mutableIntStateOf(-1) }

    val failedText = stringResource(R.string.rpl_wallpaper_import_failed)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val slot = pickingSlot
        pickingSlot = -1
        if (uri != null && slot in 0 until RplHomeWallpapers.SLOTS) {
            scope.launch {
                runCatching { RplHomeWallpapers.import(context, uri, slot) }
                    .onFailure { Toast.makeText(context, failedText, Toast.LENGTH_SHORT).show() }
            }
        }
    }
    val pick: (Int) -> Unit = { slot ->
        pickingSlot = slot
        picker.launch(arrayOf("image/*"))
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(RplHomeWallpapers.SLOTS) { slot ->
            WallpaperSlot(
                slot = slot,
                isActive = active == slot,
                onClick = {
                    if (RplHomeWallpapers.has(slot)) menuSlot = slot else pick(slot)
                }
            )
        }
    }

    if (menuSlot in 0 until RplHomeWallpapers.SLOTS) {
        val slot = menuSlot
        Dialog(
            onDismissRequest = { menuSlot = -1 },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .widthIn(max = 420.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.rpl_wallpaper_slot_title, slot + 1),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        modifier = Modifier.alpha(0.7f),
                        text = stringResource(R.string.rpl_wallpaper_slot_hint),
                        style = MaterialTheme.typography.bodySmall
                    )
                    WholePictureSwitch()
                    if (active == slot) {
                        FilledTonalButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                RplHomeWallpapers.stopUsing()
                                menuSlot = -1
                            }
                        ) { Text(stringResource(R.string.rpl_wallpaper_stop)) }
                    } else {
                        FilledTonalButton(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                RplHomeWallpapers.use(slot)
                                menuSlot = -1
                            }
                        ) { Text(stringResource(R.string.rpl_wallpaper_use)) }
                    }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            menuSlot = -1
                            pick(slot)
                        }
                    ) { Text(stringResource(R.string.rpl_wallpaper_replace)) }
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            RplHomeWallpapers.remove(slot)
                            menuSlot = -1
                        }
                    ) { Text(stringResource(R.string.rpl_wallpaper_delete)) }
                    TextButton(
                        modifier = Modifier.align(Alignment.End),
                        onClick = { menuSlot = -1 }
                    ) { Text(stringResource(R.string.generic_close)) }
                }
            }
        }
    }
}

@Composable
private fun WallpaperSlot(
    slot: Int,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val thumbnail = rememberSlotThumbnail(slot)
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(
                width = if (isActive) 2.dp else 1.dp,
                color = if (isActive) Color.White else Color.White.copy(alpha = 0.30f),
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                modifier = Modifier
                    .size(20.dp)
                    .alpha(0.85f),
                painter = painterResource(R.drawable.ic_image_outlined),
                contentDescription = null
            )
        }
    }
}

/** Framing of the wallpaper: the whole picture (blurred copy behind it) or filling the screen */
@Composable
fun WholePictureSwitch(modifier: Modifier = Modifier) {
    val whole = LauncherSettings.rplWallpaperWhole.state
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.rpl_wallpaper_whole),
                style = MaterialTheme.typography.labelLarge
            )
            Text(
                modifier = Modifier.alpha(0.7f),
                text = stringResource(R.string.rpl_wallpaper_whole_hint),
                style = MaterialTheme.typography.bodySmall
            )
        }
        Switch(
            checked = whole,
            onCheckedChange = { LauncherSettings.rplWallpaperWhole.save(it) }
        )
    }
}
