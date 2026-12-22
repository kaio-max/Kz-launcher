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

package com.movtery.zalithlauncher.ui.screens.game.elements

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.game.launch.MCOptions
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.ui.components.MenuSwitchButton

/** Prefixo que o Minecraft usa para pacotes de textura dentro de options.txt */
private const val PACK_PREFIX = "file/"

/**
 * Kz Launcher: lista os pacotes de textura da versão atual, para ligar ou desligar
 * dentro do próprio jogo. A escolha é gravada em options.txt e vale na próxima abertura.
 */
@Composable
fun GameQuickTextures(
    version: Version,
    modifier: Modifier = Modifier,
) {
    val packDir = remember(version) { java.io.File(version.getGameDir(), "resourcepacks") }
    val packNames = remember(version) {
        mutableStateListOf<String>().apply {
            addAll(
                packDir.listFiles()
                    ?.filter { it.name.endsWith(".zip") || it.isDirectory }
                    ?.map { it.name }
                    ?.sorted()
                    ?: emptyList()
            )
        }
    }
    var enabledPacks by remember(version) {
        mutableStateOf(MCOptions.getAsList("resourcePacks").map { it.removeSurrounding("\"") }.toSet())
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Texturas da versão (vale na próxima abertura do jogo)",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
        if (packNames.isEmpty()) {
            Text(
                text = "Nenhum pacote de textura nesta versão.",
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        packNames.forEach { name ->
            val key = PACK_PREFIX + name
            val on = key in enabledPacks
            MenuSwitchButton(
                modifier = Modifier.fillMaxWidth(),
                text = name,
                switch = on,
                onSwitch = { checked ->
                    val updated = if (checked) enabledPacks + key else enabledPacks - key
                    enabledPacks = updated
                    // Mantém a ordem atual do options.txt e só acrescenta/remove este pacote
                    val current = MCOptions.getAsList("resourcePacks").map { it.removeSurrounding("\"") }
                    val next = if (checked) (current + key).distinct() else current.filter { it != key }
                    MCOptions.set("resourcePacks", next)
                    MCOptions.save()
                },
            )
        }
    }
}
