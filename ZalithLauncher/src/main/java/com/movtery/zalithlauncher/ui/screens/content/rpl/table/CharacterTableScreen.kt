package com.movtery.zalithlauncher.ui.screens.content.rpl.table

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

/*
 * CAMADAS (de trás para a frente) e quanto cada uma se mexe com a inclinação:
 *
 *   1. Sala       desenhada em código   profundidade 0.15  (skyline + brilho na cor do personagem)
 *   2. Mesa       desenhada em código   profundidade 0.40  (tampo com linhas de perspectiva)
 *   3. Brilho     desenhado em código   profundidade 0.70  (luz no chão, embaixo do personagem)
 *   4. Personagem 1 WebP por personagem profundidade 1.00  (+ respiração)
 *   5. Balão      desenhado em código   profundidade 1.70  (vidro translúcido, flutua)
 *
 * Só o item 4 é arte externa. Tudo o resto é código, então não pesa no APK nem na RAM.
 * Layout pensado para paisagem (1600x720), mas funciona em retrato.
 */

private object Motion {
    const val TILT_DP = 16f
    const val TILT_Y_FACTOR = 0.5f

    const val DEPTH_ROOM = 0.15f
    const val DEPTH_DESK = 0.40f
    const val DEPTH_GLOW = 0.70f
    const val DEPTH_BODY = 1.00f
    const val DEPTH_BUBBLE = 1.70f

    const val BREATH_Y = 0.012f
    const val BREATH_X = 0.004f
    const val BREATH_MS = 4200

    const val BUBBLE_DRIFT = 0.12f

    const val CHAT_MS = 380
    const val CHAT_PANEL_FRACTION = 0.56f
    /** Quanto do ecrã o personagem desliza para a esquerda ao abrir o chat. */
    const val CHAT_SLIDE = 0.28f
    const val CHAT_BODY_GROW = 0.12f

    const val ART_HEIGHT_PX = 512
    const val BODY_HEIGHT_FRACTION = 0.74f
    const val FLOOR_PADDING_DP = 28f
    const val DESK_TOP_FRACTION = 0.70f
}

private val TWO_PI = (2.0 * PI).toFloat()

/**
 * Tela Personagens: cena de mesa 2D com um personagem por "cadeira".
 *
 * @param chatContent conteúdo do chat do personagem aberto. Ligue aqui o sistema real dos
 *   20 assistentes; o padrão só mostra uma saudação.
 */
@Composable
fun CharacterTableScreen(
    modifier: Modifier = Modifier,
    entries: List<CharacterEntry> = CharacterCatalog.all,
    chatContent: @Composable (CharacterEntry) -> Unit = { CharacterChatPlaceholder(it) },
) {
    val motionOn = rememberMotionEnabled()
    val tilt = rememberTiltState(enabled = motionOn)
    val breath = rememberBreathPhase(enabled = motionOn)
    val pagerState = rememberPagerState { entries.size }
    val scope = rememberCoroutineScope()

    var openIndex by rememberSaveable { mutableStateOf<Int?>(null) }
    var lastOpen by rememberSaveable { mutableIntStateOf(0) }

    val chatState = animateFloatAsState(
        targetValue = if (openIndex != null) 1f else 0f,
        animationSpec = tween(Motion.CHAT_MS, easing = FastOutSlowInEasing),
        label = "chat",
    )
    val chatProgress: () -> Float = remember { { chatState.value } }
    val panelVisible by remember {
        derivedStateOf { openIndex != null || chatState.value > 0.001f }
    }

    BackHandler(enabled = openIndex != null) { openIndex = null }

    BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) {
        val density = LocalDensity.current
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val pageWidth = minOf(maxHeight * 0.55f, maxWidth * 0.80f)
        val pageWidthPx = with(density) { pageWidth.toPx() }
        val sidePad = (maxWidth - pageWidth) / 2f

        val accent = animateColorAsState(
            targetValue = entries[pagerState.currentPage].accent,
            animationSpec = tween(450),
            label = "accent",
        )

        TableBackdrop(
            accent = accent,
            tilt = tilt,
            scrollPos = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            pageWidthPx = pageWidthPx,
        )

        // Escurece só o fundo; os personagens ficam por cima e não escurecem.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = chatProgress() * 0.45f }
                .background(Color.Black),
        )

        val focusPage = openIndex ?: lastOpen

        // O Pager só compõe as páginas visíveis (a central e as vizinhas na tela),
        // então só esses bitmaps existem na memória.
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = sidePad),
            pageSize = PageSize.Fixed(pageWidth),
            userScrollEnabled = openIndex == null,
            key = { entries[it].id },
        ) { page ->
            CharacterPage(
                entry = entries[page],
                page = page,
                isFocus = page == focusPage,
                pagerState = pagerState,
                tilt = tilt,
                breath = breath,
                chatProgress = chatProgress,
                pageWidthPx = pageWidthPx,
                screenWidthPx = screenWidthPx,
                onPageClick = {
                    when {
                        openIndex != null -> openIndex = null
                        page == pagerState.currentPage -> {
                            lastOpen = page
                            openIndex = page
                        }
                        else -> scope.launch { pagerState.animateScrollToPage(page) }
                    }
                },
            )
        }

        if (panelVisible) {
            ChatPanel(
                entry = entries[focusPage],
                progress = chatProgress,
                onClose = { openIndex = null },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(Motion.CHAT_PANEL_FRACTION)
                    .padding(12.dp),
                content = chatContent,
            )
        }
    }
}

// --------------------------------------------------------------------------------------
// Página de um personagem: brilho no chão + corpo + balão
// --------------------------------------------------------------------------------------

@Composable
private fun CharacterPage(
    entry: CharacterEntry,
    page: Int,
    isFocus: Boolean,
    pagerState: PagerState,
    tilt: TiltState,
    breath: State<Float>,
    chatProgress: () -> Float,
    pageWidthPx: Float,
    screenWidthPx: Float,
    onPageClick: () -> Unit,
) {
    val phase = remember(page) { (page * 0.173f) % 1f }
    val focusFlag = if (isFocus) 1f else 0f
    // Distância desta página até o centro: 0 = centralizada, 1 = uma página para o lado.
    val offset: () -> Float = { (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction }
    val bitmap by rememberBodyBitmap(entry, Motion.ART_HEIGHT_PX)
    val bodyAlpha by animateFloatAsState(if (bitmap != null) 1f else 0f, tween(220), label = "bodyAlpha")

    Box(
        Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onPageClick,
            ),
    ) {
        // Camada 3: brilho no chão
        Canvas(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (Motion.FLOOR_PADDING_DP - 14f).dp)
                .fillMaxWidth(0.9f)
                .height(28.dp)
                .graphicsLayer {
                    val p = chatProgress()
                    val dist = abs(offset()).coerceAtMost(1f)
                    translationX = tilt.x * Motion.TILT_DP.dp.toPx() * Motion.DEPTH_GLOW * (1f - p * focusFlag)
                    alpha = (1f - dist * 0.5f) * (if (isFocus) 1f else 1f - p)
                },
        ) {
            val r = size.width / 2f
            scale(1f, size.height / size.width, pivot = center) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(entry.accent.copy(alpha = 0.40f), Color.Transparent),
                        center = center,
                        radius = r,
                    ),
                    radius = r,
                    center = center,
                )
            }
        }

        // Camada 4: personagem
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = Motion.FLOOR_PADDING_DP.dp)
                .fillMaxHeight(Motion.BODY_HEIGHT_FRACTION)
                .graphicsLayer {
                    val p = chatProgress()
                    val off = offset()
                    val dist = abs(off).coerceAtMost(1f)
                    val tiltPx = Motion.TILT_DP.dp.toPx()
                    val calm = 1f - p * focusFlag

                    transformOrigin = TransformOrigin(0.5f, 1f)
                    val s = (1f - 0.10f * dist) + Motion.CHAT_BODY_GROW * p * focusFlag
                    scaleX = s
                    scaleY = s
                    translationX = tilt.x * tiltPx * Motion.DEPTH_BODY * calm -
                        p * focusFlag * Motion.CHAT_SLIDE * screenWidthPx
                    translationY = tilt.y * tiltPx * Motion.TILT_Y_FACTOR * Motion.DEPTH_BODY * calm
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = (1f - 0.45f * dist) * (if (isFocus) 1f else 1f - p)
                },
        ) {
            val bmp = bitmap
            if (bmp != null) {
                val cardShape = RoundedCornerShape(32.dp)
                Image(
                    bitmap = bmp,
                    contentDescription = entry.name,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxHeight(0.82f)
                        .aspectRatio(1f)
                        .clip(cardShape)
                        .border(1.dp, entry.accent.copy(alpha = 0.5f), cardShape)
                        .graphicsLayer {
                            // Respiração: sobe e desce a partir dos pés, quase imperceptível.
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            val wave = sin((breath.value + phase) * TWO_PI)
                            scaleY = 1f + Motion.BREATH_Y * wave
                            scaleX = 1f - Motion.BREATH_X * wave
                            alpha = bodyAlpha
                        },
                )
            } else {
                BodyPlaceholder(entry)
            }
        }

        // Camada 5: balão
        ChatBubble(
            entry = entry,
            onClick = onPageClick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp)
                .graphicsLayer {
                    val p = chatProgress()
                    val off = offset()
                    val dist = abs(off).coerceAtMost(1f)
                    val tiltPx = Motion.TILT_DP.dp.toPx()
                    translationX = tilt.x * tiltPx * Motion.DEPTH_BUBBLE * (1f - p) -
                        off * pageWidthPx * Motion.BUBBLE_DRIFT
                    translationY = tilt.y * tiltPx * Motion.TILT_Y_FACTOR * Motion.DEPTH_BUBBLE * (1f - p) +
                        sin((breath.value + phase + 0.25f) * TWO_PI) * 3.dp.toPx()
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = ((1f - dist * 1.6f) * (1f - p)).coerceIn(0f, 1f)
                },
        )
    }
}

/** Enquanto a arte do personagem não existe: só um contorno discreto e o papel dele, sem letra gigante. */
@Composable
private fun BodyPlaceholder(entry: CharacterEntry) {
    val shape = RoundedCornerShape(32.dp)
    Box(
        Modifier
            .fillMaxHeight()
            .aspectRatio(0.6f)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, entry.accent.copy(alpha = 0.35f), shape),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Text(
            entry.role,
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 12.sp,
            modifier = Modifier.padding(bottom = 16.dp),
        )
    }
}

// --------------------------------------------------------------------------------------
// Balão de chat (vidro translúcido, sem blur: blur em tempo real pesa no Mali-G52)
// --------------------------------------------------------------------------------------

@Composable
private fun ChatBubble(entry: CharacterEntry, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(20.dp)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.08f))))
                .border(
                    1.dp,
                    Brush.verticalGradient(listOf(entry.accent.copy(alpha = 0.9f), Color.White.copy(alpha = 0.15f))),
                    shape,
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Canvas(Modifier.size(width = 24.dp, height = 8.dp)) {
                for (i in 0..2) {
                    drawCircle(
                        color = entry.accent.copy(alpha = 1f - i * 0.25f),
                        radius = 3.dp.toPx(),
                        center = Offset(4.dp.toPx() + i * 8.dp.toPx(), size.height / 2f),
                    )
                }
            }
            Text(entry.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Canvas(Modifier.size(width = 14.dp, height = 8.dp)) {
            val tail = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width / 2f, size.height)
                lineTo(size.width, 0f)
                close()
            }
            drawPath(tail, Color.White.copy(alpha = 0.10f))
            drawPath(tail, entry.accent.copy(alpha = 0.6f), style = Stroke(1.dp.toPx()))
        }
    }
}

// --------------------------------------------------------------------------------------
// Painel de chat (entra pela direita; o personagem desliza para a esquerda)
// --------------------------------------------------------------------------------------

@Composable
private fun ChatPanel(
    entry: CharacterEntry,
    progress: () -> Float,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (CharacterEntry) -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .graphicsLayer { translationX = (1f - progress()) * (size.width + 12.dp.toPx()) }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xEB1A1A22), Color(0xF00B0B10))))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(entry.accent.copy(alpha = 0.7f), Color.White.copy(alpha = 0.08f))),
                shape,
            )
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(entry.accent))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(entry.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(entry.role, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
            }
            Box(
                Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(12.dp)) {
                    val w = 1.5.dp.toPx()
                    drawLine(Color.White, Offset(0f, 0f), Offset(size.width, size.height), w, StrokeCap.Round)
                    drawLine(Color.White, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) { content(entry) }
    }
}

/** Troque pelo chat real. Não finge função: só se apresenta. */
@Composable
internal fun CharacterChatPlaceholder(entry: CharacterEntry) {
    Text(
        text = "Oi, eu sou ${entry.name}, da área ${entry.role}.",
        color = Color.White.copy(alpha = 0.85f),
        fontSize = 14.sp,
    )
}

// --------------------------------------------------------------------------------------
// Camadas 1 e 2: sala e mesa, desenhadas em código
// --------------------------------------------------------------------------------------

private class Tower(val x: Float, val w: Float, val h: Float, val a: Float)

private fun buildSkyline(): List<Tower> {
    val rnd = Random(20)
    val out = ArrayList<Tower>()
    var x = 0f
    while (x < 1f) {
        val w = 0.015f + rnd.nextFloat() * 0.035f
        out += Tower(x, w, 0.25f + rnd.nextFloat() * 0.6f, 0.025f + rnd.nextFloat() * 0.05f)
        x += w + rnd.nextFloat() * 0.01f
    }
    return out
}

private fun wrap(v: Float, period: Float): Float {
    val m = v % period
    return if (m < 0f) m + period else m
}

@Composable
private fun TableBackdrop(
    accent: State<Color>,
    tilt: TiltState,
    scrollPos: () -> Float,
    pageWidthPx: Float,
    modifier: Modifier = Modifier,
) {
    val skyline = remember { buildSkyline() }

    // Tudo é lido dentro do Canvas (fase de desenho): inclinar ou arrastar não recompõe nada.
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val tiltPx = Motion.TILT_DP.dp.toPx()
        val travel = scrollPos() * pageWidthPx
        val deskTop = h * Motion.DESK_TOP_FRACTION
        val glow = accent.value

        // 1) Sala
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF050507), Color(0xFF121218)), startY = 0f, endY = deskTop),
            size = Size(w, deskTop),
        )
        val glowCenter = Offset(w / 2f + tilt.x * tiltPx * Motion.DEPTH_ROOM, deskTop * 0.55f)
        val glowRadius = w * 0.45f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(glow.copy(alpha = 0.30f), Color.Transparent),
                center = glowCenter,
                radius = glowRadius,
            ),
            radius = glowRadius,
            center = glowCenter,
        )
        val roomShift = wrap(-travel * 0.06f + tilt.x * tiltPx * Motion.DEPTH_ROOM, w)
        for (tile in -1..0) {
            for (t in skyline) {
                val bh = t.h * deskTop * 0.6f
                drawRect(
                    color = Color.White.copy(alpha = t.a),
                    topLeft = Offset(roomShift + tile * w + t.x * w, deskTop - bh),
                    size = Size(t.w * w, bh),
                )
            }
        }

        // 2) Mesa
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF16161D), Color(0xFF060608)), startY = deskTop, endY = h),
            topLeft = Offset(0f, deskTop),
            size = Size(w, h - deskTop),
        )
        drawLine(glow.copy(alpha = 0.55f), Offset(0f, deskTop), Offset(w, deskTop), strokeWidth = 2.dp.toPx())

        val deskShift = tilt.x * tiltPx * Motion.DEPTH_DESK
        val vx = w / 2f + deskShift * 0.5f
        val period = w / 7f
        val lineShift = wrap(-travel * 0.30f + deskShift, period)
        for (i in -10..10) {
            val xb = vx + i * period + lineShift
            val xt = vx + (xb - vx) * 0.35f
            drawLine(Color.White.copy(alpha = 0.06f), Offset(xt, deskTop), Offset(xb, h), strokeWidth = 1.dp.toPx())
        }
        for (k in 1..4) {
            val t = k / 4f
            val y = deskTop + (h - deskTop) * t * t
            drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
        }
    }
}

// --------------------------------------------------------------------------------------
// Movimento e carregamento de imagem
// --------------------------------------------------------------------------------------

/** Respeita "Escala de duração da animação = desativada" nas opções do desenvolvedor. */
@Composable
private fun rememberMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
    }
}

/** Uma única animação compartilhada por todos os personagens (cada um só soma um deslocamento de fase). */
@Composable
private fun rememberBreathPhase(enabled: Boolean): State<Float> {
    if (!enabled) return remember { mutableFloatStateOf(0f) }
    val transition = rememberInfiniteTransition(label = "breath")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(Motion.BREATH_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
}

/**
 * Decodifica o corpo do personagem fora da thread principal e o solta quando a página
 * sai da composição. Retorna null enquanto carrega ou se o arquivo não existir.
 */
@Composable
private fun rememberBodyBitmap(entry: CharacterEntry, targetHeightPx: Int): State<ImageBitmap?> {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(initialValue = null, entry.id, targetHeightPx) {
        value = withContext(Dispatchers.IO) {
            decodeAssetScaled(context, entry.bodyAsset, targetHeightPx)?.asImageBitmap()
        }
    }
}

private fun decodeAssetScaled(context: Context, path: String, targetHeightPx: Int): Bitmap? = try {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }

    var sample = 1
    while (bounds.outHeight / (sample * 2) >= targetHeightPx) sample *= 2

    val options = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888 // precisa de alpha
    }
    context.assets.open(path).use { BitmapFactory.decodeStream(it, null, options) }
} catch (_: IOException) {
    null
}
