package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.ui.screens.content.rpl.table.CharacterCatalog
import com.movtery.zalithlauncher.ui.screens.content.rpl.table.CharacterEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Estado salvo do Kz Rest. Tudo é gravado assim que muda, então continua salvo ao sair da tela. */
object KzRestStore {
    private const val PREFS = "kz_rest"
    const val MAX_CHARACTERS = 4 // limite para não pesar a RAM do Redmi 13C

    data class State(val characters: List<String>, val music: String?, val wallpaper: String?)

    fun load(context: Context): State = try {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        State(
            characters = p.getString("chars", "").orEmpty()
                .split(',').filter { it.isNotBlank() }.distinct().take(MAX_CHARACTERS),
            music = p.getString("music", null),
            wallpaper = p.getString("wallpaper", null)
        )
    } catch (_: Exception) {
        State(emptyList(), null, null)
    }

    fun save(context: Context, state: State) {
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("chars", state.characters.joinToString(","))
                .putString("music", state.music)
                .putString("wallpaper", state.wallpaper)
                .apply()
        } catch (_: Exception) {
            // Sem armazenamento: a tela continua funcionando, só não guarda.
        }
    }
}

@Composable
fun KzRestScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(KzRestStore.load(context)) }
    var showPicker by remember { mutableStateOf(false) }
    var fullNote by remember { mutableStateOf(false) }
    var musicError by remember { mutableStateOf(false) }

    fun update(new: KzRestStore.State) {
        state = new
        KzRestStore.save(context, new)
    }

    val pickMusic = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persistAccess(context, uri)
            update(state.copy(music = uri.toString()))
        }
    }
    val pickWallpaper = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persistAccess(context, uri)
            update(state.copy(wallpaper = uri.toString()))
        }
    }

    // Um player só para a música escolhida; liberado ao sair da tela.
    val player = remember(state.music) {
        state.music?.let { m ->
            try {
                MediaPlayer().apply {
                    setDataSource(context, Uri.parse(m))
                    isLooping = true
                    prepare()
                }
            } catch (_: Exception) {
                null
            }
        }
    }
    var playing by remember(state.music) { mutableStateOf(false) }
    DisposableEffect(player) {
        onDispose { try { player?.release() } catch (_: Exception) {} }
    }
    LaunchedEffect(state.music, player) { musicError = state.music != null && player == null }

    val wallpaper by produceState<ImageBitmap?>(null, state.wallpaper) {
        value = state.wallpaper?.let { withContext(Dispatchers.IO) { decodeWallpaper(context, it) } }
    }

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF0B0B12))) {
        wallpaper?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        }

        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { pickMusic.launch(arrayOf("audio/*")) }) {
                    Text(stringResource(R.string.rpl_rest_music))
                }
                Button(onClick = { pickWallpaper.launch(arrayOf("image/*")) }) {
                    Text(stringResource(R.string.rpl_rest_wallpaper))
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = { fullNote = false; showPicker = true }) {
                    Text(stringResource(R.string.rpl_rest_add))
                }
            }

            if (state.music != null && player != null) {
                Spacer(Modifier.height(10.dp))
                Button(onClick = {
                    if (playing) player.pause() else player.start()
                    playing = !playing
                }) {
                    Text(stringResource(if (playing) R.string.rpl_rest_pause else R.string.rpl_rest_play))
                }
            }
            if (musicError) {
                Text(stringResource(R.string.rpl_rest_music_error), fontSize = 12.sp, color = Color.White)
            }

            Spacer(Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth().height(260.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                for (i in 0 until KzRestStore.MAX_CHARACTERS) {
                    val id = state.characters.getOrNull(i)
                    val entry = id?.let { k -> CharacterCatalog.all.firstOrNull { it.id == k } }
                    if (entry != null) {
                        PlacedCharacter(entry, onRemove = {
                            update(state.copy(characters = state.characters - entry.id))
                        })
                    } else {
                        EmptySlot(onAdd = { fullNote = false; showPicker = true })
                    }
                }
            }
            if (fullNote) {
                Text(
                    stringResource(R.string.rpl_rest_full, KzRestStore.MAX_CHARACTERS),
                    fontSize = 12.sp,
                    color = Color.White,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = { TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.rpl_rest_close)) } },
            title = { Text(stringResource(R.string.rpl_rest_pick_title)) },
            text = {
                // Lista preguiçosa: só os personagens visíveis são carregados.
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.height(360.dp)
                ) {
                    items(CharacterCatalog.all, key = { it.id }) { entry ->
                        Column(
                            modifier = Modifier
                                .padding(4.dp)
                                .clickable {
                                    when {
                                        entry.id in state.characters -> Unit
                                        state.characters.size >= KzRestStore.MAX_CHARACTERS -> fullNote = true
                                        else -> {
                                            update(state.copy(characters = state.characters + entry.id))
                                            showPicker = false
                                        }
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AvatarImage(entry.id, Modifier.size(64.dp))
                            Text(entry.name, fontSize = 11.sp)
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun PlacedCharacter(entry: CharacterEntry, onRemove: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AvatarImage(entry.id, Modifier.fillMaxHeight(0.75f).aspectRatio(1f))
        Text(entry.name, fontSize = 12.sp, color = Color.White, modifier = Modifier.padding(top = 4.dp))
        TextButton(onClick = onRemove) { Text(stringResource(R.string.rpl_rest_remove)) }
    }
}

@Composable
private fun EmptySlot(onAdd: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        Modifier
            .fillMaxHeight(0.6f)
            .aspectRatio(0.7f)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
            .clickable(onClick = onAdd),
        contentAlignment = Alignment.Center
    ) {
        Text("+", fontSize = 28.sp, color = Color.White)
    }
}

@Composable
private fun AvatarImage(id: String, modifier: Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, id) {
        value = withContext(Dispatchers.IO) {
            try {
                context.assets.open("kz/characters/$id.webp").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            } catch (_: Exception) {
                null
            }
        }
    }
    val shape = RoundedCornerShape(16.dp)
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(shape).border(1.dp, Color.White.copy(alpha = 0.3f), shape)
        )
    } else {
        Box(modifier.clip(shape).background(Color.White.copy(alpha = 0.06f)))
    }
}

private fun persistAccess(context: Context, uri: Uri) {
    try {
        context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: Exception) {
        // Alguns provedores não permitem acesso persistente; a imagem ainda pode abrir nesta sessão.
    }
}

private fun decodeWallpaper(context: Context, uriString: String): ImageBitmap? = try {
    val uri = Uri.parse(uriString)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1080) sample *= 2
    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }?.asImageBitmap()
} catch (_: Exception) {
    null
}
