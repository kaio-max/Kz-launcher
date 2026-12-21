package com.movtery.zalithlauncher.ui.screens.content.rpl.table

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Um dos 20 assistentes da tela Personagens.
 *
 * [bodyAsset] é o caminho dentro de app/src/main/assets: corpo inteiro, sentado,
 * fundo transparente (WebP com alpha), cerca de 512 px de altura.
 */
@Immutable
data class CharacterEntry(
    val id: String,
    val name: String,
    val role: String,
    val accent: Color,
    val bodyAsset: String = "kz/characters/$id.webp",
)

object CharacterCatalog {
    val all: List<CharacterEntry> = listOf(
        CharacterEntry("mayu", "Mayu", "Intelligence Engine", Color(0xFFA070FF)),
        CharacterEntry("raiko", "Raiko", "Performance Engine", Color(0xFFFF3B5C)),
        CharacterEntry("mizuha", "Mizuha", "Mod Manager", Color(0xFF4D8DFF)),
        CharacterEntry("shiori", "Shiori", "Shader Center", Color(0xFF8FC4FF)),
        CharacterEntry("senji", "Senji", "Diagnostics", Color(0xFF3BA9FF)),
        CharacterEntry("takeru", "Takeru", "Command Center", Color(0xFFFF7AD0)),
        CharacterEntry("hikari", "Hikari", "Touch Studio", Color(0xFFFFB347)),
        CharacterEntry("reina", "Reina", "Marketplace", Color(0xFFE05CFF)),
        CharacterEntry("azuki", "Azuki", "AI Assistant", Color(0xFFFF6FB5)),
        CharacterEntry("hayato", "Hayato", "Safe Mode", Color(0xFF5AA0FF)),
        CharacterEntry("ayame", "Ayame", "Game Recovery", Color(0xFF9D7BFF)),
        CharacterEntry("kiyoshi", "Kiyoshi", "Version Manager", Color(0xFF6B8CFF)),
        CharacterEntry("mizuki", "Mizuki", "Cloud Profiles", Color(0xFF7FB2FF)),
        CharacterEntry("ryota", "Ryota", "Benchmark System", Color(0xFF3DFF8A)),
        CharacterEntry("koharu", "Koharu", "Compatibility Scanner", Color(0xFFFF7ACB)),
        CharacterEntry("kohaku", "Kohaku", "Resource Analyzer", Color(0xFFFF4D6A)),
        CharacterEntry("natsumi", "Natsumi", "Performance Timeline", Color(0xFF39E58C)),
        CharacterEntry("itsuki", "Itsuki", "Crash Predictor", Color(0xFFFF6BD6)),
        CharacterEntry("kaori", "Kaori", "Smart Installer", Color(0xFF4F7CFF)),
        CharacterEntry("hoshi", "Hoshi", "Backup System", Color(0xFF4A7DFF)),
    )
}
