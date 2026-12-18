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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.movtery.zalithlauncher.BuildKeys
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager
import com.movtery.zalithlauncher.path.URL_SUPPORT
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.setting.enums.RplProfile
import com.movtery.zalithlauncher.ui.base.BaseScreen
import com.movtery.zalithlauncher.ui.screens.NestedNavKey
import com.movtery.zalithlauncher.ui.screens.NormalNavKey
import com.movtery.zalithlauncher.ui.screens.content.FirstLoginMenu
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace
import com.movtery.zalithlauncher.ui.screens.content.elements.VersionIconImage
import com.movtery.zalithlauncher.ui.screens.content.navigateToDownload
import com.movtery.zalithlauncher.viewmodel.LocalBackgroundViewModel
import com.movtery.zalithlauncher.viewmodel.ScreenBackStackViewModel
import kotlinx.coroutines.launch

/** A "house" on the PS4-like row */
private sealed interface HomeTile {
    val key: String

    data object Mods : HomeTile {
        override val key: String = "content:mods"
    }

    data object Visuals : HomeTile {
        override val key: String = "content:visuals"
    }

    data class Game(val version: Version) : HomeTile {
        override val key: String = "version:" + version.getVersionName()
    }

    /** Minecraft Bedrock Edition: a separate app, so this opens the installed app (or its store page) */
    data object Bedrock : HomeTile {
        override val key: String = "bedrock"
    }

    data object Add : HomeTile {
        override val key: String = "add"
    }
}

private class TileAction(
    @StringRes val label: Int,
    val primary: Boolean,
    val onClick: () -> Unit
)

@Composable
fun RplHomeScreen(
    backStackViewModel: ScreenBackStackViewModel,
    navigateToVersions: (Version) -> Unit,
    onLaunchGame: (Version?) -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenWallpaper: () -> Unit = {}
) {
    BaseScreen(
        screenKey = NormalNavKey.LauncherMain,
        currentKey = backStackViewModel.mainScreen.currentKey
    ) { _ ->
        val versions by VersionsManager.versions.collectAsStateWithLifecycle()
        val currentVersion by VersionsManager.currentVersion.collectAsStateWithLifecycle()

        val tiles: List<HomeTile> = buildList {
            add(HomeTile.Mods)
            add(HomeTile.Visuals)
            versions.forEach { add(HomeTile.Game(it)) }
            add(HomeTile.Bedrock)
            add(HomeTile.Add)
        }

        var selectedKey by rememberSaveable { mutableStateOf<String?>(null) }
        val currentKey = currentVersion?.let { "version:" + it.getVersionName() }
        val selected = tiles.firstOrNull { it.key == selectedKey }
            ?: tiles.firstOrNull { it.key == currentKey }
            ?: tiles.first()

        val listState = rememberLazyListState()
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        var showPix by remember { mutableStateOf(false) }

        fun indexOfCurrent(): Int = tiles.indexOfFirst { it.key == currentKey }

        //Bring the current version into view when the list first loads
        LaunchedEffect(versions.isNotEmpty()) {
            val index = indexOfCurrent()
            if (index > 2) listState.scrollToItem(index - 2)
        }

        //Navigation: every entry opens a real launcher screen
        val openVersions: () -> Unit = {
            backStackViewModel.mainScreen.removeAndNavigateTo(
                remove = NestedNavKey.VersionSettings::class,
                screenKey = NormalNavKey.VersionsManager
            )
        }
        val openInstall: () -> Unit = { backStackViewModel.navigateToDownload() }
        val openMods: () -> Unit = {
            backStackViewModel.navigateToDownload(backStackViewModel.downloadModScreen)
        }
        val openModPacks: () -> Unit = {
            backStackViewModel.navigateToDownload(backStackViewModel.downloadModPackScreen)
        }
        val openShaders: () -> Unit = {
            backStackViewModel.navigateToDownload(backStackViewModel.downloadShadersScreen)
        }
        val openTextures: () -> Unit = {
            backStackViewModel.navigateToDownload(backStackViewModel.downloadResourcePackScreen)
        }
        val openAccounts: () -> Unit = {
            backStackViewModel.mainScreen.navigateTo(
                screenKey = NormalNavKey.AccountManager(FirstLoginMenu.NONE)
            )
        }
        val openSettings: () -> Unit = {
            backStackViewModel.mainScreen.removeAndNavigateTo(
                removes = backStackViewModel.clearBeforeNavKeys,
                screenKey = backStackViewModel.settingsScreen
            )
        }
        val goHome: () -> Unit = {
            selectedKey = currentKey
            val index = indexOfCurrent().coerceAtLeast(0)
            scope.launch { listState.animateScrollToItem((index - 2).coerceAtLeast(0)) }
        }

        fun launch(version: Version) {
            if (VersionsManager.saveVersion(version)) onLaunchGame(version)
        }

        fun actionsOf(tile: HomeTile): List<TileAction> = when (tile) {
            HomeTile.Mods -> listOf(
                TileAction(R.string.rpl_mods, true, openMods),
                TileAction(R.string.rpl_modpacks, false, openModPacks)
            )
            HomeTile.Visuals -> listOf(
                TileAction(R.string.rpl_shaders, true, openShaders),
                TileAction(R.string.rpl_textures, false, openTextures)
            )
            is HomeTile.Game -> if (tile.version.isValid()) {
                listOf(
                    TileAction(R.string.rpl_play, true) { launch(tile.version) },
                    TileAction(R.string.rpl_options, false) { navigateToVersions(tile.version) }
                )
            } else {
                listOf(TileAction(R.string.rpl_manage, true, openVersions))
            }
            HomeTile.Bedrock -> listOf(
                TileAction(R.string.rpl_bedrock_open, true) { RplBedrock.open(context) }
            )
            HomeTile.Add -> listOf(
                TileAction(R.string.rpl_install, true, openInstall),
                TileAction(R.string.rpl_manage, false, openVersions)
            )
        }

        if (showPix) {
            RplPixDialog(
                onDismiss = { showPix = false },
                onOpenProfile = { onOpenLink(URL_SUPPORT) }
            )
        }

        CompositionLocalProvider(LocalContentColor provides Color.White) {
            val hasCustomBackground = LocalBackgroundViewModel.current?.isValid == true

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    //keeps white text readable over the player's own background
                    .background(if (hasCustomBackground) Color.Black.copy(alpha = 0.35f) else Color.Transparent)
                    .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
            ) {
                Sidebar(
                    modifier = Modifier
                        .width(148.dp)
                        .fillMaxHeight(),
                    onHome = goHome,
                    onVersions = openVersions,
                    onDownloads = openInstall,
                    onMods = openMods,
                    onShaders = openShaders,
                    onTextures = openTextures,
                    onModPacks = openModPacks,
                    onAccounts = openAccounts,
                    onSettings = openSettings,
                    onWeb = { onOpenLink(BuildKeys.URL_HOME) },
                    onDonate = { showPix = true },
                    onWallpaper = onOpenWallpaper
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 12.dp)
                ) {
                    val bigTile = (maxHeight * 0.44f).coerceIn(104.dp, 184.dp)
                    val smallTile = bigTile * 0.74f

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            //Kz Launcher: squares to put a photo as the home wallpaper
                            HomeWallpaperShelf(modifier = Modifier.weight(1f))
                            AccountChip(onClick = openAccounts)
                        }

                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(bigTile),
                            state = listState,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(tiles, key = { it.key }) { tile ->
                                val isSelected = tile.key == selected.key
                                val size by animateDpAsState(
                                    targetValue = if (isSelected) bigTile else smallTile,
                                    label = "rplTile"
                                )
                                Tile(
                                    tile = tile,
                                    size = size,
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelected) {
                                            //second tap opens the selected house
                                            actionsOf(tile).first().onClick()
                                        } else {
                                            selectedKey = tile.key
                                            if (tile is HomeTile.Game) VersionsManager.saveVersion(tile.version)
                                        }
                                    }
                                )
                            }
                        }

                        TileInfo(tile = selected, actions = actionsOf(selected))

                        ProfileSelector()
                    }
                }
            }
        }
    }
}

@Composable
private fun Sidebar(
    modifier: Modifier,
    onHome: () -> Unit,
    onVersions: () -> Unit,
    onDownloads: () -> Unit,
    onMods: () -> Unit,
    onShaders: () -> Unit,
    onTextures: () -> Unit,
    onModPacks: () -> Unit,
    onAccounts: () -> Unit,
    onSettings: () -> Unit,
    onWeb: () -> Unit,
    onDonate: () -> Unit,
    onWallpaper: () -> Unit
) {
    Column(
        modifier = modifier
            .rplGlass(RoundedCornerShape(18.dp))
            .verticalScroll(rememberScrollState())
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        SidebarItem(R.drawable.ic_home_filled, R.string.rpl_home, onHome, selected = true)
        SidebarItem(R.drawable.ic_list_alt_check_outlined, R.string.rpl_versions, onVersions)
        SidebarItem(R.drawable.ic_download_2_filled, R.string.rpl_downloads, onDownloads)
        SidebarItem(R.drawable.ic_extension_outlined, R.string.rpl_mods, onMods)
        SidebarItem(R.drawable.ic_lightbulb, R.string.rpl_shaders, onShaders)
        SidebarItem(R.drawable.ic_image_outlined, R.string.rpl_textures, onTextures)
        SidebarItem(R.drawable.ic_package_2_outlined, R.string.rpl_modpacks, onModPacks)
        SidebarItem(R.drawable.ic_person_filled, R.string.rpl_accounts, onAccounts)
        SidebarItem(R.drawable.ic_settings_filled, R.string.rpl_settings, onSettings)
        WallpaperSquareItem(onClick = onWallpaper)
        SidebarItem(R.drawable.ic_public, R.string.rpl_web, onWeb)
        SidebarItem(R.drawable.ic_favorite_filled, R.string.rpl_donate, onDonate)
    }
}

/** Square button right under Settings: opens the wallpaper dialog (still, animated, video, music) */
@Composable
private fun WallpaperSquareItem(onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val square = RoundedCornerShape(9.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(square)
                .background(Brush.linearGradient(listOf(RplBlue, RplPurple)))
                .border(1.dp, Color.White.copy(alpha = 0.35f), square),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                modifier = Modifier.size(20.dp),
                painter = painterResource(R.drawable.ic_photo_library_outlined),
                contentDescription = null
            )
        }
        Text(
            text = stringResource(R.string.rpl_wallpaper_square),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SidebarItem(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit,
    selected: Boolean = false
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) Brush.horizontalGradient(listOf(RplBlue, RplPurple))
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            modifier = Modifier.size(18.dp),
            painter = painterResource(icon),
            contentDescription = null
        )
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccountChip(onClick: () -> Unit) {
    val account0 by AccountsManager.currentAccountFlow.collectAsStateWithLifecycle()
    val account = account0

    Row(
        modifier = Modifier
            .rplGlass(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (account != null) {
            PlayerFace(account = account, avatarSize = 28.dp)
            Column(modifier = Modifier.widthIn(max = 120.dp)) {
                Text(
                    text = account.username,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = getAccountTypeName(account),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
        } else {
            Icon(
                modifier = Modifier.size(24.dp),
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null
            )
            Text(
                text = stringResource(R.string.rpl_add_account),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun Tile(
    tile: HomeTile,
    size: Dp,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .size(size)
            .rplGlass(RoundedCornerShape(16.dp), highlighted = selected)
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        val iconSize = size * 0.38f
        when (tile) {
            HomeTile.Mods -> TileIcons(R.drawable.ic_extension_outlined, R.drawable.ic_package_2_outlined, size * 0.28f)
            HomeTile.Visuals -> TileIcons(R.drawable.ic_lightbulb, R.drawable.ic_image_outlined, size * 0.28f)
            is HomeTile.Game -> VersionIconImage(
                version = tile.version,
                modifier = Modifier.size(iconSize)
            )
            HomeTile.Bedrock -> Icon(
                modifier = Modifier.size(iconSize),
                painter = painterResource(R.drawable.ic_sports_esports_outlined),
                contentDescription = null
            )
            HomeTile.Add -> Icon(
                modifier = Modifier.size(iconSize),
                painter = painterResource(R.drawable.ic_add),
                contentDescription = null
            )
        }
        Text(
            text = tileTitle(tile),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TileIcons(@DrawableRes first: Int, @DrawableRes second: Int, size: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(modifier = Modifier.size(size), painter = painterResource(first), contentDescription = null)
        Icon(modifier = Modifier.size(size), painter = painterResource(second), contentDescription = null)
    }
}

@Composable
private fun tileTitle(tile: HomeTile): String = when (tile) {
    HomeTile.Mods -> stringResource(R.string.rpl_tile_mods)
    HomeTile.Visuals -> stringResource(R.string.rpl_tile_visuals)
    is HomeTile.Game -> tile.version.getVersionName()
    HomeTile.Bedrock -> stringResource(R.string.rpl_tile_bedrock)
    HomeTile.Add -> stringResource(R.string.rpl_tile_add)
}

@Composable
private fun tileSubtitle(tile: HomeTile): String = when (tile) {
    HomeTile.Mods -> stringResource(R.string.rpl_tile_mods_desc)
    HomeTile.Visuals -> stringResource(R.string.rpl_tile_visuals_desc)
    HomeTile.Add -> stringResource(R.string.rpl_tile_add_desc)
    HomeTile.Bedrock -> {
        val context = LocalContext.current
        if (RplBedrock.isInstalled(context)) stringResource(R.string.rpl_tile_bedrock_installed)
        else stringResource(R.string.rpl_tile_bedrock_missing)
    }
    is HomeTile.Game -> {
        val info = tile.version.getVersionInfo()
        if (!tile.version.isValid() || info == null) {
            stringResource(R.string.rpl_invalid)
        } else {
            val loader = info.primaryLoader
            if (loader == null) "Minecraft " + info.minecraftVersion
            else "Minecraft " + info.minecraftVersion + " • " + loader.loader.displayName + " " + loader.version
        }
    }
}

@Composable
private fun TileInfo(tile: HomeTile, actions: List<TileAction>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tileTitle(tile),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tileSubtitle(tile),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        actions.forEach { action ->
            PillButton(
                text = stringResource(action.label),
                primary = action.primary,
                onClick = action.onClick
            )
        }
    }
}

@Composable
private fun PillButton(text: String, primary: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    val surface = if (primary) {
        Modifier
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(RplBlue, RplPurple, RplPink)))
    } else {
        Modifier.rplGlass(shape)
    }
    Text(
        modifier = surface
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        text = text,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1
    )
}

@Composable
private fun ProfileSelector() {
    val profile = LauncherSettings.rplProfile.state

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RplProfile.entries.forEach { entry ->
                PillButton(
                    text = stringResource(
                        when (entry) {
                            RplProfile.MANUAL -> R.string.rpl_profile_manual
                            RplProfile.PERFORMANCE -> R.string.rpl_profile_performance
                            RplProfile.QUALITY -> R.string.rpl_profile_quality
                        }
                    ),
                    primary = entry == profile,
                    onClick = { LauncherSettings.rplProfile.save(entry) }
                )
            }
        }
        Spacer(modifier = Modifier.height(0.dp))
        Text(
            text = stringResource(
                when (profile) {
                    RplProfile.MANUAL -> R.string.rpl_profile_manual_desc
                    RplProfile.PERFORMANCE -> R.string.rpl_profile_performance_desc
                    RplProfile.QUALITY -> R.string.rpl_profile_quality_desc
                }
            ),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f)
        )
    }
}
