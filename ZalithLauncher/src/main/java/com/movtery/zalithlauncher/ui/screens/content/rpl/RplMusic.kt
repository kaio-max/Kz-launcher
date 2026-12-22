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
import android.media.PlaybackParams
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
 * Biblioteca de músicas de fundo do launcher.
 * Cada música escolhida é copiada para o armazenamento privado e fica guardada na lista.
 * Toca a música selecionada; quando ela acaba, passa para a próxima da lista (e volta ao início no fim).
 * Pausa quando o launcher vai para o segundo plano (por exemplo, quando o jogo abre).
 */
object RplMusic {
    /** Muda quando a lista muda, para a tela se atualizar */
    val revision = mutableIntStateOf(0)

    private var player: MediaPlayer? = null
    private var foreground = false

    private class Track(val file: String, val name: String)

    private fun dir(): File = File(PathManager.DIR_FILES_PRIVATE, "rpl_music").also { it.mkdirs() }

    private fun libraryFile(): File = File(dir(), "library.txt")

    /** Lê a lista. Primeira linha = índice da música atual; depois "arquivo<TAB>nome". */
    private fun readLibrary(): Pair<List<Track>, Int> {
        val lib = libraryFile()
        if (!lib.isFile) {
            // Migração: a música única de versões antigas
            val old = File(dir(), "background_music")
            if (old.isFile && old.length() > 0) {
                val name = LauncherSettings.rplMusicName.getValue().ifBlank { "audio" }
                return listOf(Track("background_music", name)) to 0
            }
            return emptyList<Track>() to 0
        }
        val lines = runCatching { lib.readLines() }.getOrDefault(emptyList())
        val index = lines.firstOrNull()?.toIntOrNull() ?: 0
        val tracks = lines.drop(1).mapNotNull { line ->
            val parts = line.split('\t')
            if (parts.size >= 2) Track(parts[0], parts.drop(1).joinToString(" ")) else null
        }
        return tracks to index
    }

    private fun writeLibrary(tracks: List<Track>, index: Int) {
        val body = buildString {
            appendLine(index)
            tracks.forEach { appendLine("${it.file}\t${it.name.replace('\t', ' ').replace('\n', ' ')}") }
        }
        libraryFile().writeText(body)
    }

    private fun trackFile(track: Track): File = File(dir(), track.file)

    /** Nomes das músicas, na ordem da lista */
    fun names(): List<String> = readLibrary().first.map { it.name }

    /** Índice da música que está tocando/selecionada */
    fun currentIndex(): Int = readLibrary().second

    fun hasFile(): Boolean {
        val (tracks, index) = readLibrary()
        return tracks.isNotEmpty() && trackFile(tracks[index.coerceIn(0, tracks.size - 1)]).let { it.isFile && it.length() > 0 }
    }

    /** Copia o arquivo escolhido, confere se toca, adiciona à lista e seleciona */
    suspend fun import(context: Context, uri: Uri): String = withContext(Dispatchers.IO) {
        val target = File(dir(), "track_${System.currentTimeMillis()}.audio")
        val tmp = File(dir(), "import.tmp")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("cannot open $uri")
            input.use { source -> tmp.outputStream().use { out -> source.copyTo(out) } }

            //recusa arquivos que não são áudio tocável
            val probe = MediaPlayer()
            try {
                FileInputStream(tmp).use { probe.setDataSource(it.fd) }
                probe.prepare()
            } finally {
                probe.release()
            }
            if (!tmp.renameTo(target)) tmp.copyTo(target, overwrite = true)
        } finally {
            tmp.delete()
        }

        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment ?: "audio"

        val (tracks, _) = readLibrary()
        // Se a lista veio da migração, grava a música antiga antes de acrescentar a nova
        val list = tracks + Track(target.name, name)
        writeLibrary(list, list.size - 1)
        LauncherSettings.rplMusicName.save(name)
        LauncherSettings.rplMusicEnabled.save(true)
        revision.intValue++
        withContext(Dispatchers.Main) { restart() }
        name
    }

    /** Toca a música da posição escolhida */
    fun select(position: Int) {
        val (tracks, _) = readLibrary()
        if (position !in tracks.indices) return
        writeLibrary(tracks, position)
        LauncherSettings.rplMusicName.save(tracks[position].name)
        revision.intValue++
        restart()
    }

    /** Vai para a próxima música (volta ao início no fim da lista) */
    fun next() {
        val (tracks, index) = readLibrary()
        if (tracks.isEmpty()) return
        select((index + 1) % tracks.size)
    }

    /** Remove a música da posição (ou a atual) da lista */
    fun remove(position: Int? = null) {
        val (tracks, index) = readLibrary()
        if (tracks.isEmpty()) return
        val at = (position ?: index).coerceIn(0, tracks.size - 1)
        release()
        trackFile(tracks[at]).delete()
        val rest = tracks.filterIndexed { i, _ -> i != at }
        val newIndex = if (rest.isEmpty()) 0 else at.coerceAtMost(rest.size - 1)
        writeLibrary(rest, newIndex)
        LauncherSettings.rplMusicName.save(rest.getOrNull(newIndex)?.name ?: "")
        revision.intValue++
        restart()
    }

    /** Velocidade de reprodução (0.5x a 2x), guardada no próprio armazenamento do app */
    private fun speedFile(): File = File(dir(), "speed.txt")

    fun speed(): Float = runCatching { speedFile().readText().trim().toFloat() }
        .getOrDefault(1f).coerceIn(0.5f, 2f)

    fun setSpeed(value: Float) {
        val v = value.coerceIn(0.5f, 2f)
        runCatching { speedFile().writeText(v.toString()) }
        runCatching { player?.playbackParams = PlaybackParams().setSpeed(v) }
        revision.intValue++
    }

    /** Se alguma música está tocando agora */
    fun isPlaying(): Boolean = runCatching { player?.isPlaying == true }.getOrDefault(false)

    /** Toca ou pausa a música atual (da posição selecionada) */
    fun togglePlay() {
        val p = player
        if (p != null && runCatching { p.isPlaying }.getOrDefault(false)) {
            runCatching { p.pause() }
        } else {
            LauncherSettings.rplMusicEnabled.save(true)
            apply()
        }
        revision.intValue++
    }

    /** Coloca a música da posição como a música do wallpaper e toca */
    fun setAsWallpaperMusic(position: Int) {
        LauncherSettings.rplMusicEnabled.save(true)
        select(position)
    }

    /** Chamado pela activity quando ela aparece e some */
    fun setForeground(value: Boolean) {
        foreground = value
        apply()
    }

    private fun restart() {
        release()
        apply()
    }

    /** Faz o player combinar com as configurações e com a tela visível */
    @Synchronized
    fun apply() {
        val (tracks, index) = readLibrary()
        val shouldPlay = foreground && LauncherSettings.rplMusicEnabled.getValue() && tracks.isNotEmpty()
        if (!shouldPlay) {
            runCatching { player?.takeIf { it.isPlaying }?.pause() }
            return
        }
        val track = tracks[index.coerceIn(0, tracks.size - 1)]
        try {
            val current = player ?: MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                FileInputStream(trackFile(track)).use { setDataSource(it.fd) }
                // Com uma música só, repete sozinha; com várias, passa para a próxima
                isLooping = tracks.size == 1
                setOnCompletionListener { next() }
                prepare()
            }.also { player = it }
            val volume = LauncherSettings.rplMusicVolume.getValue() / 100f
            current.setVolume(volume, volume)
            runCatching { current.playbackParams = PlaybackParams().setSpeed(speed()) }
            if (!current.isPlaying) current.start()
            revision.intValue++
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
