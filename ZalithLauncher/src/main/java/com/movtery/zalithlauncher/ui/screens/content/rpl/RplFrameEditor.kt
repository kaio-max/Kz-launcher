package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.movtery.zalithlauncher.R

/** Enquadramento do wallpaper da Home: zoom (1x a 4x) e posição, como frações da tela. */
data class RplFrame(val scale: Float = 1f, val ox: Float = 0f, val oy: Float = 0f)

object KzFrameStore {
    private const val PREFS = "kz_wallpaper_frame_v2" //nova chave: enquadramentos antigos são ignorados

    /** Valor atual, lido pela Home e atualizado pelo editor. */
    val current = mutableStateOf(RplFrame())

    fun load(context: Context): RplFrame = try {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Limita de novo ao carregar: nunca deixa uma borda descoberta
        val scale = p.getFloat("scale", 1f).coerceIn(1f, 4f)
        val maxOff = (scale - 1f) / 2f
        RplFrame(
            scale = scale,
            ox = p.getFloat("ox", 0f).coerceIn(-maxOff, maxOff),
            oy = p.getFloat("oy", 0f).coerceIn(-maxOff, maxOff)
        )
    } catch (_: Exception) {
        RplFrame()
    }

    fun save(context: Context, frame: RplFrame) {
        current.value = frame
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putFloat("scale", frame.scale)
                .putFloat("ox", frame.ox)
                .putFloat("oy", frame.oy)
                .apply()
        } catch (_: Exception) {
        }
    }
}

/** Aplica enquadramento (zoom e posição) e brilho ao fundo, seja a foto da Home ou o fundo da galeria. */
fun Modifier.rplWallpaperAdjust(frame: RplFrame, brightness: Int): Modifier = this
    .graphicsLayer {
        scaleX = frame.scale
        scaleY = frame.scale
        translationX = frame.ox * size.width
        translationY = frame.oy * size.height
    }
    .drawWithContent {
        drawContent()
        if (brightness < 100) {
            drawRect(Color.Black, alpha = ((100 - brightness) / 100f).coerceIn(0f, 0.9f))
        } else if (brightness > 100) {
            // Plus soma luz à imagem: deixa as cores mais claras sem apagar o contraste
            drawRect(Color.White, alpha = ((brightness - 100) / 100f * 0.6f).coerceIn(0f, 0.6f), blendMode = BlendMode.Plus)
        }
    }

/** Decodifica a imagem da galeria reduzida, para o editor de enquadramento. */
fun decodeSampledFile(path: String?): ImageBitmap? {
    if (path == null) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1080) sample *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

/** Tela cheia: a foto aparece sem opções. Só dá para arrastar e aproximar, e tem Salvar e Redefinir padrão. */
@Composable
fun RplFrameEditor(bitmap: ImageBitmap, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val start = KzFrameStore.current.value
    var scale by remember { mutableStateOf(start.scale) }
    var ox by remember { mutableStateOf(start.ox) }
    var oy by remember { mutableStateOf(start.oy) }
    var areaW by remember { mutableFloatStateOf(1f) }
    var areaH by remember { mutableFloatStateOf(1f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onSizeChanged { areaW = it.width.toFloat(); areaH = it.height.toFloat() }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = newScale
                        // Limite: a foto nunca pode deixar uma borda da tela descoberta
                        val maxOff = (newScale - 1f) / 2f
                        ox = (ox + pan.x / areaW).coerceIn(-maxOff, maxOff)
                        oy = (oy + pan.y / areaH).coerceIn(-maxOff, maxOff)
                    }
                }
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = ox * size.width
                        translationY = oy * size.height
                    }
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = {
                    scale = 1f
                    ox = 0f
                    oy = 0f
                }) {
                    Text(stringResource(R.string.rpl_fr_reset))
                }
                Button(onClick = {
                    KzFrameStore.save(context, RplFrame(scale, ox, oy))
                    onDismiss()
                }) {
                    Text(stringResource(R.string.rpl_fr_save))
                }
            }
        }
    }
}
