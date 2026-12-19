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

import android.net.Uri

/**
 * Banners of the Java Edition updates, loaded when needed from the Minecraft Wiki (images by Mojang Studios).
 * Families without a banner here keep the drawn landscape.
 */
object RplCovers {
    private const val BASE = "https://minecraft.wiki/images/"

    private val java = mapOf(
        "1.21" to "1.21_banner.jpg",
        "1.20" to "1.20_banner.jpg",
        "1.19" to "1.19_banner.jpg",
        "1.18" to "Java_Edition_1.17.jpg",
        "1.17" to "Java_Edition_1.17.jpg",
        "1.15" to "BuzzyBeesJava.jpg",
        "1.13" to "Update_Aquatic.jpeg",
        "1.12" to "World_of_Color_Update.png",
        "1.11" to "ExplorationUpdateJava.png"
    )

    fun url(familyKey: String): String? = java[familyKey]?.let { BASE + Uri.encode(it) }
}
