package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.movtery.zalithlauncher.R

/**
 * Abre um site dentro do launcher (WebView), para usar um site externo sem sair do app.
 * O endereço fica salvo. Alguns sites podem não funcionar dentro do app (login com Google, por exemplo).
 */
object KzWebAppStore {
    private const val PREFS = "kz_web"

    /** Endereço padrão do estúdio; a pessoa pode trocar no campo e o novo endereço fica salvo. */
    const val DEFAULT_URL = "https://playmusictheory.net/play"

    fun load(context: Context): String = try {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("url", null) ?: DEFAULT_URL
    } catch (_: Exception) {
        DEFAULT_URL
    }

    fun save(context: Context, url: String) {
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("url", url).apply()
        } catch (_: Exception) {
        }
    }

    /** Acrescenta https:// quando a pessoa cola só o domínio. */
    fun normalize(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        return if (t.startsWith("http://") || t.startsWith("https://")) t else "https://$t"
    }
}

@Composable
fun KzWebAppScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var address by remember { mutableStateOf(KzWebAppStore.load(context)) }
    //Abre direto o endereço salvo (ou o padrão) ao entrar na tela
    var openUrl by remember { mutableStateOf(KzWebAppStore.normalize(address)) }

    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                singleLine = true,
                modifier = Modifier.weight(1f),
                placeholder = { Text(stringResource(R.string.rpl_web_hint)) }
            )
            Button(onClick = {
                val url = KzWebAppStore.normalize(address)
                if (url != null) {
                    KzWebAppStore.save(context, url)
                    openUrl = url
                }
            }) {
                Text(stringResource(R.string.rpl_web_open))
            }
        }

        val url = openUrl
        if (url == null) {
            Text(
                stringResource(R.string.rpl_web_empty),
                modifier = Modifier.padding(12.dp)
            )
        } else {
            Box(Modifier.weight(1f)) {
                key(url) {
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
                                loadUrl(url)
                                holder[0] = this
                            }
                        }
                    )
                }
            }
        }
    }
}
