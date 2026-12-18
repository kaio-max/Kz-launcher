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

package com.movtery.zalithlauncher

import com.movtery.zalithlauncher.path.GLOBAL_CLIENT
import com.movtery.zalithlauncher.path.URL_PROJECT_INFO
import com.movtery.zalithlauncher.upgrade.GithubContentApi
import com.movtery.zalithlauncher.utils.isChinaMainland
import com.movtery.zalithlauncher.utils.network.NamedTextSource
import com.movtery.zalithlauncher.utils.network.safeBodyAsJson
import com.movtery.zalithlauncher.utils.network.withRetry
import com.movtery.zalithlauncher.utils.string.decodeBase64
import io.ktor.client.request.*

private val encoded = byteArrayOf(90, 97, 108, 105, 116, 104, 32, 76, 97, 117, 110, 99, 104, 101, 114)
fun launcherName(): String = String(encoded, Charsets.UTF_8)

/**
 * Data source for the project info files.
 * Kz Launcher only reads them from the maintainer's own repository (no third-party mirrors).
 */
@Suppress("UNUSED_PARAMETER")
fun projectInfoSources(
    path: String,
    mainland: Boolean = isChinaMainland()
): List<NamedTextSource> {
    // GitHub Contents API, the file content is wrapped in base64
    val github = source("github") {
        val api = GLOBAL_CLIENT.get("$URL_PROJECT_INFO/$path").safeBodyAsJson<GithubContentApi>()
        decodeBase64(api.content)
    }
    return listOf(github)
}

private fun source(name: String, fetch: suspend () -> String) = NamedTextSource(name) {
    withRetry(logTag = "ProjectInfo-$name", maxRetries = 2) { fetch() }
}
