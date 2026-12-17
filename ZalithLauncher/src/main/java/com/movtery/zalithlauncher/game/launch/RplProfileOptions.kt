/*
 * Redmi Performance Launcher (unofficial modified version of Zalith Launcher 2)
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

import com.movtery.zalithlauncher.setting.enums.RplProfile

/**
 * Writes the chosen preset into the loaded options. Keys follow Minecraft 1.20+;
 * the game ignores keys it does not know.
 */
fun MCOptions.applyRplProfile(profile: RplProfile) {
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
    }
    values.forEach { (key, value) -> set(key, value) }
}
