package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/** Endereço do estúdio de música, aberto dentro do launcher em tela cheia. */
private const val STUDIO_URL = "https://playmusictheory.net/play"

/**
 * Abre o estúdio de música dentro do launcher (WebView), ocupando a tela inteira.
 * Alguns recursos do site podem não funcionar dentro do app (login com Google, por exemplo).
 */
@Composable
fun KzWebAppScreen(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        key(STUDIO_URL) {
            val holder = remember { arrayOfNulls<WebView>(1) }
            DisposableEffect(Unit) {
                onDispose { holder[0]?.destroy() }
            }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(STUDIO_URL)
                        holder[0] = this
                    }
                }
            )
        }
    }
}
