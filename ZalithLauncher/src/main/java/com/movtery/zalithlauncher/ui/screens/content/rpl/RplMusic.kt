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
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.mutableIntStateOf
import com.movtery.zalithlauncher.path.PathManager
import com.movtery.zalithlauncher.setting.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.IOException

/**
 * Background music for the launcher screens.
 * The chosen audio file is copied to private storage and played in a loop while the launcher is on screen.
 * It pauses when the launcher goes to the background (for example when the game starts).
 */
object RplMusic {
    /** Bumped when the file changes so the dialog refreshes */
    val revision = mutableIntStateOf(0)

    private var player: MediaPlayer? = null
    private var foreground = false

    private fun file(): File = File(File(PathManager.DIR_FILES_PRIVATE, "rpl_music").also { it.mkdirs() }, "background_music")

    fun hasFile(): Boolean = file().let { it.isFile && it.length() > 0 }

    /** Copies the picked audio file, checks that it can be played and starts playing it */
    suspend fun import(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val tmp = File(file().parentFile, "background_music.tmp")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("cannot open $uri")
            input.use { source -> tmp.outputStream().use { out -> source.copyTo(out) } }

            //refuses files that are not playable audio
            val probe = MediaPlayer()
            try {
                FileInputStream(tmp).use { probe.setDataSource(it.fd) }
                probe.prepare()
            } finally {
                probe.release()
            }

            release()
            val target = file()
            target.delete()
            if (!tmp.renameTo(target)) tmp.copyTo(target, overwrite = true)
        } finally {
            tmp.delete()
        }

        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment ?: "audio"

        LauncherSettings.rplMusicName.save(name)
        LauncherSettings.rplMusicEnabled.save(true)
        revision.intValue++
        withContext(Dispatchers.Main) { apply() }
        name
    }

    fun remove() {
        release()
        file().delete()
        LauncherSettings.rplMusicName.save("")
        revision.intValue++
    }

    /** Called by the main activity when it appears and disappears */
    fun setForeground(value: Boolean) {
        foreground = value
        apply()
    }

    /** Makes the player match the settings and whether the launcher is on screen */
    @Synchronized
    fun apply() {
        val shouldPlay = foreground && LauncherSettings.rplMusicEnabled.getValue() && hasFile()
        if (!shouldPlay) {
            runCatching { player?.takeIf { it.isPlaying }?.pause() }
            return
        }
        try {
            val current = player ?: MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                FileInputStream(file()).use { setDataSource(it.fd) }
                isLooping = true
                prepare()
            }.also { player = it }
            val volume = LauncherSettings.rplMusicVolume.getValue() / 100f
            current.setVolume(volume, volume)
            if (!current.isPlaying) current.start()
        } catch (_: Exception) {
            release()
        }
    }

    @Synchronized
    fun release() {
        runCatching { player?.release() }
        player = null
    }
}
