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
import coil3.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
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
private class ArtPalette(
    val skyTop: Color,
    val skyBottom: Color,
    val sun: Color,
    val ground: Color,
    val deep: Color,
    val accent: Color,
    val stars: Boolean = false
)

private val DEFAULT_PALETTES = listOf(
    ArtPalette(Color(0xFF1B2A49), Color(0xFF5B7DB1), Color(0xFFFFF1B8), Color(0xFF5E9E4D), Color(0xFF2F5F3A), Color(0xFF3E8E41)),
    ArtPalette(Color(0xFF2B1B49), Color(0xFFB07CC6), Color(0xFFFFE6F2), Color(0xFF8A6FB5), Color(0xFF4A3A6A), Color(0xFFD9B8F0), true),
    ArtPalette(Color(0xFF0F2F3A), Color(0xFF3FA7A0), Color(0xFFE7FFF8), Color(0xFF3F8F7A), Color(0xFF1F5F55), Color(0xFF7FE0C8)),
    ArtPalette(Color(0xFF3A1F12), Color(0xFFE08A4B), Color(0xFFFFE2B0), Color(0xFFB5653A), Color(0xFF6A3A22), Color(0xFFF0A860))
)

/** Original colors for each family of versions (no Mojang artwork is used) */
private fun paletteFor(key: String): ArtPalette = when (key.removePrefix("1.").toIntOrNull()) {
    21 -> ArtPalette(Color(0xFF123B45), Color(0xFF4FB3A9), Color(0xFFFFF0C8), Color(0xFFB8693C), Color(0xFF6B3F2A), Color(0xFF3FD0B0))
    20 -> ArtPalette(Color(0xFF3B2A5A), Color(0xFFF2A9C6), Color(0xFFFFF4F8), Color(0xFFE79BB8), Color(0xFF8A5470), Color(0xFFFFC9DD))
    19 -> ArtPalette(Color(0xFF10261F), Color(0xFF3F7F5F), Color(0xFFE8FFD8), Color(0xFF4F7F3A), Color(0xFF244F33), Color(0xFF9B3B3B), true)
    18 -> ArtPalette(Color(0xFF0B1426), Color(0xFF3A5A8C), Color(0xFFDDE8FF), Color(0xFF4F5260), Color(0xFF2A2D38), Color(0xFFB88CE8), true)
    17 -> ArtPalette(Color(0xFF211838), Color(0xFF6A4FA3), Color(0xFFF0E4FF), Color(0xFF8A6A3A), Color(0xFF4A3A2A), Color(0xFFC79BFF), true)
    16 -> ArtPalette(Color(0xFF260808), Color(0xFF9B2A1E), Color(0xFFFFB45C), Color(0xFF6A1F1F), Color(0xFF3A1010), Color(0xFFFF7A2F), true)
    15 -> ArtPalette(Color(0xFF3A2A0A), Color(0xFFF0B429), Color(0xFFFFF6C8), Color(0xFFD9A21E), Color(0xFF8A6A12), Color(0xFFFFD45C))
    14 -> ArtPalette(Color(0xFF1A3A5A), Color(0xFF7EC8E3), Color(0xFFFFFBE0), Color(0xFF6FA84A), Color(0xFF3F6F32), Color(0xFFB07A44))
    13 -> ArtPalette(Color(0xFF062B4A), Color(0xFF1FA2D6), Color(0xFFE8FBFF), Color(0xFF2E7DA3), Color(0xFF164A6A), Color(0xFF7FE6F0))
    12 -> ArtPalette(Color(0xFF3A1F4A), Color(0xFFE98FBF), Color(0xFFFFF0F8), Color(0xFFE0A4C8), Color(0xFF8A4A7A), Color(0xFFFFD0E8))
    else -> DEFAULT_PALETTES[Math.floorMod(key.hashCode(), DEFAULT_PALETTES.size)]
}

/** Original block landscape: themed sky, sun, clouds, two layers of hills and little trees */
@Composable
private fun FamilyArt(
    seed: String,
    modifier: Modifier = Modifier
) {
    val palette = remember(seed) { paletteFor(seed) }
    Canvas(modifier = modifier) {
        drawRect(brush = Brush.verticalGradient(listOf(palette.skyTop, palette.skyBottom)))

        val random = Random(seed.hashCode())
        val columns = 16
        val cell = size.width / columns

        if (palette.stars) {
            repeat(16) {
                drawRect(
                    color = Color.White.copy(alpha = 0.35f + random.nextFloat() * 0.5f),
                    topLeft = Offset(random.nextFloat() * size.width, random.nextFloat() * size.height * 0.45f),
                    size = Size(cell * 0.18f, cell * 0.18f)
                )
            }
        }

        //sun / moon with a soft glow
        val sunCenter = Offset(size.width * 0.74f, size.height * 0.26f)
        drawCircle(color = palette.sun.copy(alpha = 0.16f), radius = cell * 3.2f, center = sunCenter)
        drawCircle(color = palette.sun.copy(alpha = 0.22f), radius = cell * 2.2f, center = sunCenter)
        drawRect(
            color = palette.sun,
            topLeft = Offset(sunCenter.x - cell * 0.8f, sunCenter.y - cell * 0.8f),
            size = Size(cell * 1.6f, cell * 1.6f)
        )

        //blocky clouds
        repeat(3) {
            val cx = random.nextFloat() * size.width * 0.8f
            val cy = size.height * (0.08f + random.nextFloat() * 0.22f)
            drawRect(Color.White.copy(alpha = 0.22f), Offset(cx, cy), Size(cell * 3f, cell * 0.8f))
            drawRect(Color.White.copy(alpha = 0.22f), Offset(cx + cell * 0.8f, cy - cell * 0.6f), Size(cell * 1.6f, cell * 0.7f))
        }

        //back hills
        var back = 0.58f
        for (column in 0 until columns) {
            back = (back + (random.nextFloat() - 0.5f) * 0.10f).coerceIn(0.50f, 0.70f)
            val top = (size.height * back / cell).toInt() * cell
            drawRect(
                color = palette.deep.copy(alpha = 0.85f),
                topLeft = Offset(column * cell, top),
                size = Size(cell, size.height - top)
            )
        }

        //front terrain with a bright top row and darker cubes below
        var level = 0.70f
        for (column in 0 until columns) {
            level = (level + (random.nextFloat() - 0.5f) * 0.10f).coerceIn(0.66f, 0.84f)
            var y = (size.height * level / cell).toInt() * cell
            var row = 0
            val columnTop = y
            while (y < size.height) {
                val color = when {
                    row == 0 -> palette.ground
                    (column + row) % 2 == 0 -> palette.deep.copy(alpha = 0.95f)
                    else -> palette.deep.copy(alpha = 0.78f)
                }
                drawRect(
                    color = color,
                    topLeft = Offset(column * cell, y),
                    size = Size(cell - 1f, cell - 1f)
                )
                y += cell
                row++
            }
            //a few little trees on the front row
            if (column in 1 until columns - 1 && random.nextFloat() < 0.22f) {
                drawRect(Color(0xFF5A3B22), Offset(column * cell + cell * 0.35f, columnTop - cell * 1.6f), Size(cell * 0.3f, cell * 1.6f))
                drawRect(palette.accent, Offset(column * cell - cell * 0.6f, columnTop - cell * 2.6f), Size(cell * 2.2f, cell * 1.2f))
                drawRect(palette.accent.copy(alpha = 0.8f), Offset(column * cell - cell * 0.1f, columnTop - cell * 3.3f), Size(cell * 1.2f, cell * 0.8f))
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
        //banner from the Minecraft Wiki when there is one; the drawn art stays underneath until it loads
        var coverLoaded by remember(family.key) { mutableStateOf(false) }
        RplCovers.url(family.key, bedrock = false)?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                onSuccess = { coverLoaded = true }
            )
        }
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
            if (!coverLoaded) {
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
            } else {
                //the banner already carries the title, so only the number stays as a small label
                LittleTextLabel(text = family.displayKey)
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
