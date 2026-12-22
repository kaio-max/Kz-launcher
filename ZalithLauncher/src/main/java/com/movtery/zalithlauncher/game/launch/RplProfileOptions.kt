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


package com.movtery.zalithlauncher.game.launch

import android.content.Context
import com.movtery.zalithlauncher.context.copyAssetFile
import com.movtery.zalithlauncher.setting.enums.RplProfile
import java.io.File

/**
 * Writes the chosen preset into the loaded options. Keys follow Minecraft 1.20+;
 * the game ignores keys it does not know.
 * Before the first change, the original values are saved to a backup file;
 * choosing Manual restores them.
 */
fun MCOptions.applyRplProfile(profile: RplProfile, context: Context) {
    if (profile == RplProfile.MANUAL) {
        restoreRplOriginals()
        return
    }
    val values: Map<String, String> = when (profile) {
        RplProfile.MANUAL -> return
        RplProfile.PERFORMANCE -> mapOf(
            "enableVsync" to "false",
            "maxFps" to "260",
            "renderDistance" to "6",
            "simulationDistance" to "5",
            "graphicsMode" to "0",
            "renderClouds" to "\"false\"",
            "particles" to "2",
            "entityShadows" to "false",
            "ao" to "false",
            "mipmapLevels" to "0",
            "biomeBlendRadius" to "0",
            "entityDistanceScaling" to "0.75"
        )
        RplProfile.QUALITY -> mapOf(
            "enableVsync" to "false",
            "maxFps" to "90",
            "renderDistance" to "8",
            "simulationDistance" to "6",
            "graphicsMode" to "1",
            "renderClouds" to "\"fast\"",
            "particles" to "0",
            "entityShadows" to "true",
            "ao" to "true",
            "mipmapLevels" to "4",
            "biomeBlendRadius" to "2",
            "entityDistanceScaling" to "1.0"
        )
        RplProfile.POTATO -> mapOf(
            "enableVsync" to "false",
            "maxFps" to "120",
            "renderDistance" to "10",
            "simulationDistance" to "5",
            "graphicsMode" to "0",
            "renderClouds" to "\"false\"",
            "particles" to "2",
            "entityShadows" to "false",
            "ao" to "false",
            "mipmapLevels" to "0",
            "biomeBlendRadius" to "0",
            "entityDistanceScaling" to "0.5"
        )
    }
    rememberRplOriginals(values.keys + "resourcePacks")
    values.forEach { (key, value) -> set(key, value) }
    syncPotatoPack(context, enable = profile == RplProfile.POTATO)
}

private const val POTATO_PACK = "file/KzPotato.zip"

/** Liga o pacote de cores sólidas só no perfil Potato; nos outros perfis ele é removido */
private fun MCOptions.syncPotatoPack(context: Context, enable: Boolean) {
    val packFile = File(gameDirectory(), "resourcepacks/KzPotato.zip")
    val others = getAsList("resourcePacks").map { it.removeSurrounding("\"") }.filter { it != POTATO_PACK }
    if (enable) {
        packFile.parentFile?.mkdirs()
        runCatching {
            context.assets.open("game/kz_potato.zip").use { input ->
                packFile.outputStream().use { input.copyTo(it) }
            }
        }
        set("resourcePacks", others + POTATO_PACK)
    } else {
        packFile.delete()
        if (getAsList("resourcePacks").any { it.contains("KzPotato") }) set("resourcePacks", others)
    }
}

private const val ABSENT = "__absent__"

/** Salva o valor original de cada chave, só na primeira vez (não sobrescreve um backup existente) */
private fun MCOptions.rememberRplOriginals(keys: Set<String>) {
    val file = rplBackupFile()
    if (file.exists()) return
    val lines = keys.map { key -> "$key:${get(key) ?: ABSENT}" }
    runCatching { file.writeText(lines.joinToString("\n")) }
}

/** Devolve as opções originais guardadas e apaga o backup */
private fun MCOptions.restoreRplOriginals() {
    val file = rplBackupFile()
    if (!file.exists()) return
    runCatching {
        file.readLines().forEach { line ->
            val idx = line.indexOf(':')
            if (idx <= 0) return@forEach
            val key = line.take(idx)
            val value = line.substring(idx + 1)
            if (value == ABSENT) remove(key) else set(key, value)
        }
    }
    file.delete()
    File(gameDirectory(), "resourcepacks/KzPotato.zip").delete()
}
