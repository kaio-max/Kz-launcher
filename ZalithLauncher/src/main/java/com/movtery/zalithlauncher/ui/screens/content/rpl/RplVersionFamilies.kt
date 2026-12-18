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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.versioninfo.MinecraftVersion
import com.movtery.zalithlauncher.game.versioninfo.MinecraftVersions
import com.movtery.zalithlauncher.ui.components.LittleTextLabel
import com.movtery.zalithlauncher.utils.formatDate
import kotlin.random.Random

/**
 * Release versions of Minecraft that share a family: 26, 1.21, 1.20, ...
 * @param versions newest first
 */
class VersionFamily(
    val key: String,
    val versions: List<MinecraftVersion>
) {
    val latest: MinecraftVersion get() = versions.first()

    /** Year of the oldest release in the family */
    val year: String get() = versions.last().version.releaseTime.take(4)

    val displayKey: String get() = if (key == OTHER_KEY) "?" else key
}

private const val OTHER_KEY = "other"
private val FAMILY_REGEX = Regex("""^(1\.\d+|\d+)(?:[.\-].*)?$""")

/** Update names of the families, as published for each Minecraft release line */
private val FAMILY_NAMES = mapOf(
    "1.21" to "Tricky Trials",
    "1.20" to "Trails & Tales",
    "1.19" to "The Wild Update",
    "1.18" to "Caves & Cliffs: Part II",
    "1.17" to "Caves & Cliffs: Part I",
    "1.16" to "Nether Update",
    "1.15" to "Buzzy Bees",
    "1.14" to "Village & Pillage",
    "1.13" to "Update Aquatic",
    "1.12" to "World of Color Update",
    "1.11" to "Exploration Update",
    "1.10" to "Frostburn Update",
    "1.9" to "Combat Update",
    "1.8" to "Bountiful Update",
    "1.7" to "The Update that Changed the World",
    "1.6" to "Horse Update",
    "1.5" to "Redstone Update",
    "1.4" to "Pretty Scary Update",
    "1.0" to "Adventure Update"
)

/** Groups versions by family; families are newest first, the catch-all family goes last */
fun List<MinecraftVersion>.groupIntoFamilies(): List<VersionFamily> {
    val groups = LinkedHashMap<String, MutableList<MinecraftVersion>>()
    for (version in this) {
        val key = FAMILY_REGEX.find(version.version.id)?.groupValues?.get(1) ?: OTHER_KEY
        groups.getOrPut(key) { mutableListOf() }.add(version)
    }
    return groups
        .map { (key, list) -> VersionFamily(key, list.sortedByDescending { it.version.releaseTime }) }
        .sortedWith(
            compareBy<VersionFamily> { it.key == OTHER_KEY }
                .thenByDescending { it.latest.version.releaseTime }
        )
}

@Composable
private fun familyTitle(family: VersionFamily): String {
    val name = FAMILY_NAMES[family.key]
    val drops = family.key.toIntOrNull()?.takeIf { it in 26..99 }
    return when {
        name != null -> name
        drops != null -> stringResource(R.string.rpl_family_drops, "20$drops")
        family.key == OTHER_KEY -> stringResource(R.string.rpl_family_other)
        else -> stringResource(R.string.rpl_family_year, family.year)
    }
}

@Composable
private fun familyCount(family: VersionFamily): String {
    val count = family.versions.size
    return if (count == 1) {
        stringResource(R.string.rpl_family_count_one)
    } else {
        stringResource(R.string.rpl_family_count, count)
    }
}

/**
 * Original cover art for a family: a block-built landscape, unique per family and tinted by the app theme
 */
@Composable
private fun FamilyArt(
    seed: String,
    modifier: Modifier = Modifier
) {
    val tint = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF2A2A2F), Color(0xFF0B0B0D))))

        val random = Random(seed.hashCode())
        val columns = 14
        val cell = size.width / columns

        //sun / moon block
        drawRect(
            color = Color.White.copy(alpha = 0.85f),
            topLeft = Offset(size.width * 0.72f, size.height * 0.12f),
            size = Size(cell * 1.4f, cell * 1.4f)
        )

        var level = 0.45f + random.nextFloat() * 0.2f
        for (column in 0 until columns) {
            level = (level + (random.nextFloat() - 0.5f) * 0.14f).coerceIn(0.40f, 0.78f)
            var y = (size.height * level / cell).toInt() * cell
            var row = 0
            while (y < size.height) {
                val color = if (row == 0) {
                    tint.copy(alpha = 0.9f)
                } else {
                    Color.White.copy(alpha = if ((column + row) % 2 == 0) 0.10f else 0.16f)
                }
                drawRect(
                    color = color,
                    topLeft = Offset(column * cell, y),
                    size = Size(cell - 1f, cell - 1f)
                )
                y += cell
                row++
            }
        }
    }
}

@Composable
private fun VersionFamilyCard(
    family: VersionFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .height(150.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
    ) {
        FamilyArt(seed = family.key, modifier = Modifier.matchParentSize())
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = family.displayKey,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = familyTitle(family),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LittleTextLabel(text = familyCount(family))
                Text(
                    text = stringResource(R.string.rpl_family_latest, family.latest.version.id),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Grid of family cards; tapping one calls [onOpen] */
@Composable
fun VersionFamilyGrid(
    families: List<VersionFamily>,
    onOpen: (VersionFamily) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(12.dp)
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 240.dp),
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(families, key = { it.key }) { family ->
            VersionFamilyCard(
                family = family,
                onClick = { onOpen(family) }
            )
        }
    }
}

@Composable
private fun NumberedVersionCard(
    number: Int,
    version: MinecraftVersion,
    isLatest: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                modifier = Modifier.alpha(0.45f),
                text = number.toString().padStart(2, '0'),
                style = MaterialTheme.typography.titleLarge
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = version.version.id,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    modifier = Modifier.alpha(0.7f),
                    text = formatDate(
                        input = version.version.releaseTime,
                        pattern = stringResource(R.string.date_format)
                    ),
                    style = MaterialTheme.typography.labelMedium
                )
            }
            if (isLatest) {
                LittleTextLabel(text = stringResource(R.string.rpl_family_newest))
            }
        }
    }
}

/**
 * Dialog of one family: info panel on the left, numbered version cards on the right.
 * Tapping a version calls [onPick].
 */
@Composable
fun VersionFamilyDialog(
    family: VersionFamily,
    hint: String,
    onDismiss: () -> Unit,
    onPick: (MinecraftVersion) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.34f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            modifier = Modifier.alpha(0.6f),
                            text = stringResource(R.string.rpl_family_category),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = family.displayKey,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = familyTitle(family),
                            style = MaterialTheme.typography.titleMedium
                        )
                        FamilyArt(
                            seed = family.key,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Text(
                            text = familyCount(family),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            modifier = Modifier.alpha(0.7f),
                            text = hint,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(onClick = onDismiss) {
                        Text(text = stringResource(R.string.generic_close))
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.66f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(family.versions, key = { _, version -> version.version.id }) { index, version ->
                        NumberedVersionCard(
                            number = index + 1,
                            version = version,
                            isLatest = index == 0,
                            onClick = { onPick(version) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Version picker made of family cards, used by the resource searches (mods, modpacks, shaders, textures).
 * @param onPick receives the id of the chosen Minecraft version
 */
@Composable
fun VersionFamilyPickerDialog(
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    val allVersions by MinecraftVersions.allVersions.collectAsStateWithLifecycle()
    val families = remember(allVersions) {
        allVersions.filter { it.type == MinecraftVersion.Type.Release }.groupIntoFamilies()
    }
    var openedKey by remember { mutableStateOf<String?>(null) }
    val opened = families.firstOrNull { it.key == openedKey }

    LaunchedEffect(Unit) {
        if (MinecraftVersions.allVersions.value.isEmpty()) {
            runCatching { MinecraftVersions.refreshVersions(false) }
        }
    }

    if (opened != null) {
        VersionFamilyDialog(
            family = opened,
            hint = stringResource(R.string.rpl_family_hint_search),
            onDismiss = { openedKey = null },
            onPick = { onPick(it.version.id) }
        )
    } else {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .fillMaxHeight(0.86f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                if (families.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = stringResource(R.string.rpl_family_loading))
                    }
                } else {
                    VersionFamilyGrid(
                        families = families,
                        onOpen = { openedKey = it.key },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
