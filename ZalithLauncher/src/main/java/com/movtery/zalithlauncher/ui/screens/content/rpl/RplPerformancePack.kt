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
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.enums.RplProfile
import com.movtery.zalithlauncher.viewmodel.ErrorViewModel

/**
 * Kz Launcher: mod sets (Modrinth) for the profile chosen in the renderer screen, installed into one Fabric instance.
 * Performance: speed mods. Quality: visual mods. Manual: nothing, the player chooses.
 * Shaders are not included: pick one in the Shaders tab (Iris is part of both sets).
 * The gain in FPS depends on the device, the shader and the renderer; it is not measured here.
 */
object RplPerformancePack {
    private val performance: List<Pair<String, String>> = listOf(
        "sodium" to "Sodium",
        "lithium" to "Lithium",
        "ferrite-core" to "FerriteCore",
        "immediatelyfast" to "ImmediatelyFast",
        "entityculling" to "Entity Culling",
        "iris" to "Iris"
    )

    private val quality: List<Pair<String, String>> = listOf(
        "iris" to "Iris",
        "continuity" to "Continuity",
        "lambdynamiclights" to "LambDynamicLights"
    )

    /** Game versions the sets are made for (Fabric) */
    private val gameVersions = setOf("1.20.2", "1.21.1")

    /** Modrinth slugs and the names shown while installing, for a profile */
    fun modsFor(profile: RplProfile): List<Pair<String, String>> = when (profile) {
        RplProfile.MANUAL -> emptyList()
        RplProfile.PERFORMANCE -> performance
        RplProfile.QUALITY -> quality
        RplProfile.POTATO -> emptyList()
    }

    /** Only Fabric instances of the chosen game versions get the button, and only when the profile has mods */
    fun supports(version: Version): Boolean {
        if (!version.isValid()) return false
        if (modsFor(LauncherSettings.rplProfile.getValue()).isEmpty()) return false
        val info = version.getVersionInfo() ?: return false
        return info.primaryLoader?.loader == ModLoader.FABRIC && info.minecraftVersion in gameVersions
    }

    /** Installs the newest build of each mod of the current profile that matches the instance */
    fun install(version: Version, submitError: (ErrorViewModel.ThrowableMessage) -> Unit) {
        downloadDependenciesForVersions(
            requests = modsFor(LauncherSettings.rplProfile.getValue()).map { (slug, title) ->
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
