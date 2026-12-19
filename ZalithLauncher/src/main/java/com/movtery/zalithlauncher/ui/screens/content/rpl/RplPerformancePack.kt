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

import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.download.addon.downloadDependenciesForVersions
import com.movtery.zalithlauncher.game.download.addon.platform.Platform
import com.movtery.zalithlauncher.game.download.addon.platform.PlatformClasses
import com.movtery.zalithlauncher.game.download.addon.DependencyRequest
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel

/**
 * Kz Launcher: a set of performance mods (Modrinth) installed into one Fabric instance in one tap.
 * Shaders are not included: pick a light one in the Shaders tab after installing (Iris is part of the set).
 * The gain in FPS depends on the device, the shader and the renderer; it is not measured here.
 */
object RplPerformancePack {
    /** Modrinth slugs and the names shown while installing */
    private val mods: List<Pair<String, String>> = listOf(
        "sodium" to "Sodium",
        "lithium" to "Lithium",
        "ferrite-core" to "FerriteCore",
        "immediatelyfast" to "ImmediatelyFast",
        "entityculling" to "Entity Culling",
        "iris" to "Iris"
    )

    /** Game versions the pack is made for (Fabric) */
    private val gameVersions = setOf("1.20.2", "1.21.1")

    /** Only Fabric instances of the chosen game versions get the button */
    fun supports(version: Version): Boolean {
        if (!version.isValid()) return false
        val info = version.getVersionInfo() ?: return false
        return info.primaryLoader?.loader == ModLoader.FABRIC && info.minecraftVersion in gameVersions
    }

    /** Installs the newest build of each mod that matches the instance */
    fun install(version: Version, submitError: (ErrorViewModel.ThrowableMessage) -> Unit) {
        downloadDependenciesForVersions(
            requests = mods.map { (slug, title) ->
                DependencyRequest(
                    platform = Platform.MODRINTH,
                    projectId = slug,
                    versionId = null,
                    classes = PlatformClasses.MOD,
                    projectTitle = title
                )
            },
            versions = listOf(version),
            submitError = submitError
        )
    }
}
