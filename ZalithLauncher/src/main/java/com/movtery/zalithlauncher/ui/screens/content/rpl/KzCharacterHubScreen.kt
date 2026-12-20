package com.movtery.zalithlauncher.ui.screens.content.rpl

import androidx.compose.foundation.clickable
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.movtery.zalithlauncher.R

/**
 * Kz Launcher: one assistant. This is only data (no image, no state), so 20 entries cost almost no RAM.
 * The avatar is a file in assets and is decoded only when its card is on screen.
 */
data class KzCharacter(
    val id: String,
    val name: String,
    val role: String,
    @StringRes val trait: Int
)

val KzCharacters: List<KzCharacter> = listOf(
    KzCharacter("mayu", "Mayu", "Intelligence Engine", R.string.rpl_char_mayu),
    KzCharacter("raiko", "Raiko", "Performance Engine", R.string.rpl_char_raiko),
    KzCharacter("mizuha", "Mizuha", "Mod Manager", R.string.rpl_char_mizuha),
    KzCharacter("shiori", "Shiori", "Shader Center", R.string.rpl_char_shiori),
    KzCharacter("senji", "Senji", "Diagnostics", R.string.rpl_char_senji),
    KzCharacter("takeru", "Takeru", "Command Center", R.string.rpl_char_takeru),
    KzCharacter("hikari", "Hikari", "Touch Studio", R.string.rpl_char_hikari),
    KzCharacter("reina", "Reina", "Marketplace", R.string.rpl_char_reina),
    KzCharacter("azuki", "Azuki", "AI Assistant", R.string.rpl_char_azuki),
    KzCharacter("hayato", "Hayato", "Safe Mode", R.string.rpl_char_hayato),
    KzCharacter("ayame", "Ayame", "Game Recovery", R.string.rpl_char_ayame),
    KzCharacter("kiyoshi", "Kiyoshi", "Version Manager", R.string.rpl_char_kiyoshi),
    KzCharacter("mizuki", "Mizuki", "Cloud Profiles", R.string.rpl_char_mizuki),
    KzCharacter("ryota", "Ryota", "Benchmark System", R.string.rpl_char_ryota),
    KzCharacter("koharu", "Koharu", "Compatibility Scanner", R.string.rpl_char_koharu),
    KzCharacter("kohaku", "Kohaku", "Resource Analyzer", R.string.rpl_char_kohaku),
    KzCharacter("natsumi", "Natsumi", "Performance Timeline", R.string.rpl_char_natsumi),
    KzCharacter("itsuki", "Itsuki", "Crash Predictor", R.string.rpl_char_itsuki),
    KzCharacter("kaori", "Kaori", "Smart Installer", R.string.rpl_char_kaori),
    KzCharacter("hoshi", "Hoshi", "Backup System", R.string.rpl_char_hoshi)
)

/** Kz Launcher: the assistants hub. The grid is lazy, so only the visible cards load their avatar. */
@Composable
fun KzCharacterHubScreen(onOpenCharacter: (String) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(KzCharacters, key = { it.id }) { character ->
            KzCharacterCard(character, onClick = { onOpenCharacter(character.id) })
        }
    }
}

@Composable
private fun KzCharacterCard(character: KzCharacter, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.7f))
            .border(1.dp, Color.Gray.copy(alpha = 0.6f), shape)
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        AsyncImage(
            model = "file:///android_asset/kz/characters/${character.id}.webp",
            contentDescription = character.name,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
        Text(
            text = character.name,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White
        )
        Text(
            text = character.role,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f)
        )
        Text(
            text = stringResource(character.trait),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.9f)
        )
    }
}
