package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.widget.ImageView
import android.widget.VideoView
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.screens.content.rpl.table.CharacterCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/** Personagem colocado na tela. fx/fy: posição de 0 a 1 dentro da área livre (sem sair da tela). */
data class RestPlaced(val id: String, val fx: Float, val fy: Float)

/** Estado salvo do Kz Rest. Gravado assim que muda, então continua salvo ao sair da tela. */
object KzRestStore {
    private const val PREFS = "kz_rest"
    const val MAX_CHARACTERS = 4 // limite para não pesar a RAM do Redmi 13C

    data class State(val placed: List<RestPlaced>, val music: String?, val wallpaper: String?)

    fun load(context: Context): State = try {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val placed = p.getString("placed", "").orEmpty().split(';')
            .mapNotNull { item ->
                val parts = item.split('|')
                if (parts.size != 3) return@mapNotNull null
                val fx = parts[1].toFloatOrNull() ?: return@mapNotNull null
                val fy = parts[2].toFloatOrNull() ?: return@mapNotNull null
                RestPlaced(parts[0], fx.coerceIn(0f, 1f), fy.coerceIn(0f, 1f))
            }
            .distinctBy { it.id }
            .take(MAX_CHARACTERS)
        State(
            placed = placed,
            music = p.getString("music", null),
            wallpaper = p.getString("wallpaper", null)
        )
    } catch (_: Exception) {
        State(emptyList(), null, null)
    }

    fun save(context: Context, state: State) {
        try {
            val encoded = state.placed.joinToString(";") {
                String.format(Locale.US, "%s|%.4f|%.4f", it.id, it.fx, it.fy)
            }
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString("placed", encoded)
                .putString("music", state.music)
                .putString("wallpaper", state.wallpaper)
                .apply()
        } catch (_: Exception) {
            // Sem armazenamento: a tela continua funcionando, só não guarda.
        }
    }
}

private val SquareSize = 88.dp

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

    // Conversa entre os personagens da mesa, usando a chave do Gemini salva no app.
    val apiKey = remember { LauncherSettings.rplGeminiKey.getValue() }
    var bubble by remember { mutableStateOf<Pair<String, String>?>(null) }
    // Aviso na tela quando a conversa não acontece (sem chave ou a IA não respondeu)
    var aiStatus by remember { mutableStateOf<String?>(null) }
    val placedIds = state.placed.map { it.id }
    LaunchedEffect(placedIds.joinToString(), apiKey) {
        if (placedIds.size < 2) {
            aiStatus = null
            return@LaunchedEffect
        }
        if (apiKey.isBlank()) {
            aiStatus = "Sem chave de IA. Abra um personagem em Personagens, toque em Chave de IA e cole a chave."
            return@LaunchedEffect
        }
        val recent = mutableListOf<String>()
        var turn = 0
        delay(2_000) // primeira fala logo ao colocar os personagens
        while (true) {
            val speakerId = placedIds[turn % placedIds.size]
            turn++
            val speaker = KzCharacters.firstOrNull { it.id == speakerId } ?: continue
            val others = placedIds.filter { it != speakerId }
                .mapNotNull { id -> KzCharacters.firstOrNull { it.id == id }?.name }
            val prompt = "Você é ${speaker.name} numa mesa com ${others.joinToString(", ")}. " +
                "Diga UMA fala curta (até 2 frases), no seu jeito, para eles, sobre algo do dia a dia, " +
                "como o trabalho ser difícil ou cansativo. Sem aspas, sem começar com o seu nome." +
                (if (recent.isNotEmpty()) " Falas recentes: ${recent.takeLast(4).joinToString(" | ")}" else "")
            val reply = KzAiClient.ask(
                apiKey,
                speaker,
                listOf(KzChatMessage(false, prompt, System.currentTimeMillis(), animate = false)),
                allowHandoff = false
            )
            val text = reply?.text?.trim().orEmpty()
            if (text.isNotBlank()) {
                val line = text.take(160)
                recent += "${speaker.name}: $line"
                aiStatus = null
                bubble = speakerId to line
                delay(10_000)
                bubble = null
            } else {
                aiStatus = "A IA não respondeu. Confira a chave em Personagens > Chave de IA, ou o limite diário do Gemini."
            }
            delay(15_000) // espera antes da próxima fala
        }
    }

    // Tela inteira: fundo opaco (ou o wallpaper escolhido) cobrindo toda a área.
    Box(modifier = modifier.fillMaxSize().background(Color(0xFF0B0B12))) {
        state.wallpaper?.let { uriString ->
            RestWallpaper(uriString, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        }

        // Área onde os quadrados podem ser arrastados. Tudo fica dentro dos limites.
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val areaW = with(density) { maxWidth.toPx() }
            val areaH = with(density) { maxHeight.toPx() }
            val squarePx = with(density) { SquareSize.toPx() }
            val freeW = (areaW - squarePx).coerceAtLeast(1f)
            val freeH = (areaH - squarePx).coerceAtLeast(1f)

            state.placed.forEach { p ->
                key(p.id) {
                    PlacedSquare(
                        bubble = bubble?.takeIf { it.first == p.id }?.second,
                        placed = p,
                        freeW = freeW,
                        freeH = freeH,
                        onDrag = { dx, dy ->
                            val updated = state.placed.map { item ->
                                if (item.id == p.id) {
                                    item.copy(
                                        fx = (item.fx + dx / freeW).coerceIn(0f, 1f),
                                        fy = (item.fy + dy / freeH).coerceIn(0f, 1f)
                                    )
                                } else item
                            }
                            state = state.copy(placed = updated)
                        },
                        onDragEnd = { KzRestStore.save(context, state) },
                        onRemove = { update(state.copy(placed = state.placed.filter { it.id != p.id })) }
                    )
                }
            }

            // Botões no topo: Música, Wallpaper e +
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { pickMusic.launch(arrayOf("audio/*")) }) {
                    Text(stringResource(R.string.rpl_rest_music))
                }
                Button(onClick = { pickWallpaper.launch(arrayOf("image/*", "video/*")) }) {
                    Text(stringResource(R.string.rpl_rest_wallpaper))
                }
                Spacer(Modifier.weight(1f))
                Button(onClick = { fullNote = false; showPicker = true }) {
                    Text(stringResource(R.string.rpl_rest_add))
                }
            }

            Column(Modifier.padding(start = 16.dp, top = 84.dp)) {
                if (state.music != null && player != null) {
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
                if (fullNote) {
                    Text(
                        stringResource(R.string.rpl_rest_full, KzRestStore.MAX_CHARACTERS),
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                aiStatus?.let { msg ->
                    Text(
                        msg,
                        fontSize = 12.sp,
                        color = Color(0xFFFFB4AB),
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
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
                                        state.placed.any { it.id == entry.id } -> Unit
                                        state.placed.size >= KzRestStore.MAX_CHARACTERS -> fullNote = true
                                        else -> {
                                            val spot = DEFAULT_SPOTS[state.placed.size % DEFAULT_SPOTS.size]
                                            update(state.copy(placed = state.placed + RestPlaced(entry.id, spot.first, spot.second)))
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

/** Posições iniciais (fração da área livre) para os primeiros quadrados. */
private val DEFAULT_SPOTS = listOf(
    0.10f to 0.55f,
    0.60f to 0.55f,
    0.10f to 0.25f,
    0.60f to 0.25f,
)

@Composable
private fun PlacedSquare(
    bubble: String?,
    placed: RestPlaced,
    freeW: Float,
    freeH: Float,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    onRemove: () -> Unit,
) {
    val dragState by rememberUpdatedState(onDrag)
    val endState by rememberUpdatedState(onDragEnd)
    Box(
        modifier = Modifier
            .offset { IntOffset((placed.fx * freeW).roundToInt(), (placed.fy * freeH).roundToInt()) }
            .size(SquareSize)
            .pointerInput(placed.id) {
                detectDragGestures(
                    onDragEnd = { endState() },
                    onDragCancel = { endState() }
                ) { change, drag ->
                    change.consume()
                    dragState(drag.x, drag.y)
                }
            }
    ) {
        AvatarImage(placed.id, Modifier.fillMaxSize())
        // Balão da fala, acima do quadrado
        bubble?.let { text ->
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-58).dp)
                    .widthIn(max = 200.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(text, fontSize = 11.sp, color = Color.White, maxLines = 3)
            }
        }
        // Botão remover no canto superior direito (não arrasta)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(2.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Text("×", fontSize = 14.sp, color = Color.White)
        }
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

/** Fundo do Kz Rest: foto, GIF animado ou vídeo. Vídeo toca em loop e sem som. */
@Composable
private fun RestWallpaper(uriString: String, modifier: Modifier) {
    val context = LocalContext.current
    val mime by produceState<String?>(null, uriString) {
        value = withContext(Dispatchers.IO) {
            try { context.contentResolver.getType(Uri.parse(uriString)) } catch (_: Exception) { null }
        }
    }
    val kind = mime
    when {
        kind == null -> Box(modifier)
        kind.startsWith("video/") -> key(uriString) {
            val holder = remember { arrayOfNulls<VideoView>(1) }
            DisposableEffect(Unit) { onDispose { holder[0]?.stopPlayback() } }
            AndroidView(
                modifier = modifier,
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(uriString))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            mp.setVolume(0f, 0f)
                            start()
                        }
                        holder[0] = this
                    }
                }
            )
        }
        kind == "image/gif" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P -> key(uriString) {
            AndroidView(
                modifier = modifier,
                factory = { ctx ->
                    ImageView(ctx).apply {
                        scaleType = ImageView.ScaleType.CENTER_CROP
                        try {
                            val drawable = ImageDecoder.decodeDrawable(
                                ImageDecoder.createSource(ctx.contentResolver, Uri.parse(uriString))
                            )
                            setImageDrawable(drawable)
                            (drawable as? AnimatedImageDrawable)?.start()
                        } catch (_: Exception) {
                            // GIF que não abre: fica o fundo escuro
                        }
                    }
                }
            )
        }
        else -> {
            val bitmap by produceState<ImageBitmap?>(null, uriString) {
                value = withContext(Dispatchers.IO) { decodeWallpaper(context, uriString) }
            }
            bitmap?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = modifier
                )
            }
        }
    }
}
