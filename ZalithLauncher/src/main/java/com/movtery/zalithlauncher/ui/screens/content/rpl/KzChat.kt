package com.movtery.zalithlauncher.ui.screens.content.rpl

import java.util.Locale
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.text.style.TextAlign
import com.movtery.zalithlauncher.setting.LauncherSettings
import androidx.compose.material3.AlertDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.movtery.zalithlauncher.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Kz Launcher: one line of a conversation. Kept in memory for the app session only. */
class KzChatMessage(
    val fromAssistant: Boolean,
    val text: String,
    val time: Long,
    val animate: Boolean,
    /** Id of the assistant who wrote it, when it's not the chat's own character */
    val speakerId: String? = null,
    /** A centered system line, such as "Mizuha está chamando Raiko..." */
    val note: Boolean = false
)

/** Conversations per assistant, in memory: reopening a chat keeps its history while the app session lasts. */
object KzChatSessions {
    private val analyzedLogs = HashSet<String>()

    /** True the first time this log (path and last change) is sent in this app session. */
    fun markLogAnalyzed(path: String): Boolean = analyzedLogs.add("$path:${File(path).lastModified()}")

    private val sessions = HashMap<String, SnapshotStateList<KzChatMessage>>()

    fun of(characterId: String): SnapshotStateList<KzChatMessage> =
        sessions.getOrPut(characterId) { mutableStateListOf() }

    private val themeHits = HashMap<String, Int>()

    /** Which level of the assistant's explanation to use now: 0, 1 or 2, one deeper for each repeated question */
    fun nextThemeLayer(characterId: String): Int {
        val n = themeHits.getOrDefault(characterId, 0)
        themeHits[characterId] = n + 1
        return minOf(n, 2)
    }
}

/** Accent color of each assistant: used for the neon border and the glow. */
fun kzAccent(characterId: String): Color = when (characterId) {
    "mayu" -> Color(0xFF8B5CF6)
    "raiko" -> Color(0xFFFF3B3B)
    "mizuha" -> Color(0xFF38BDF8)
    "shiori" -> Color(0xFFC4B5FD)
    "senji" -> Color(0xFF22D3EE)
    "takeru" -> Color(0xFFFACC15)
    "hikari" -> Color(0xFFFBBF24)
    "reina" -> Color(0xFFF472B6)
    "azuki" -> Color(0xFFFB7185)
    "hayato" -> Color(0xFF60A5FA)
    "ayame" -> Color(0xFF34D399)
    "kiyoshi" -> Color(0xFF818CF8)
    "mizuki" -> Color(0xFF7DD3FC)
    "ryota" -> Color(0xFF4ADE80)
    "koharu" -> Color(0xFFF9A8D4)
    "kohaku" -> Color(0xFFF87171)
    "natsumi" -> Color(0xFFA3E635)
    "itsuki" -> Color(0xFFE879F9)
    "kaori" -> Color(0xFF67E8F9)
    "hoshi" -> Color(0xFF93C5FD)
    else -> Color.White
}

/** One question and its answer. A question matches when one of its keywords starts a word. */
private class KzTopic(val keywords: List<String>, val answer: Int)

/** Offline Q&A per assistant: each one answers only about its own topic. Raiko's answers are below. */
private val KzTopics: Map<String, List<KzTopic>> = mapOf(
    "mayu" to listOf(
        KzTopic(listOf("automát", "recomend", "sugest"), R.string.rpl_kb_mayu_1),
        KzTopic(listOf("o que você faz", "o que vc faz", "o que voce faz", "pra que serve", "para que serve"), R.string.rpl_kb_mayu_2),
        KzTopic(listOf("processador", "cpu", "helio", "snapdragon"), R.string.rpl_kb_mayu_3),
        KzTopic(listOf("gpu", "placa de vídeo", "placa de video", "mali", "adreno"), R.string.rpl_kb_mayu_4),
        KzTopic(listOf("memória", "memoria", "ram"), R.string.rpl_kb_mayu_5),
        KzTopic(listOf("versão do android", "versao do android", "sistema android"), R.string.rpl_kb_mayu_6),
        KzTopic(listOf("compatível", "compativel", "compatibilidade"), R.string.rpl_kb_mayu_7),
        KzTopic(listOf("renderizador", "renderer", "mobileglues", "zink"), R.string.rpl_kb_mayu_8),
        KzTopic(listOf("perfil", "perfis"), R.string.rpl_kb_mayu_9),
        KzTopic(listOf("resolução", "resolucao"), R.string.rpl_kb_mayu_10),
        KzTopic(listOf("java"), R.string.rpl_kb_mayu_11),
        KzTopic(listOf("fps", "contador"), R.string.rpl_kb_mayu_12),
        KzTopic(listOf("temperatura", "esquent", "quente"), R.string.rpl_kb_mayu_13),
        KzTopic(listOf("preset", "presets"), R.string.rpl_kb_mayu_14),
        KzTopic(listOf("distância", "distancia", "render distance", "view distance"), R.string.rpl_kb_mayu_15),
        KzTopic(listOf("partícula", "particula", "partículas", "particulas"), R.string.rpl_kb_mayu_16),
        KzTopic(listOf("sombra", "sombras", "iluminação", "iluminacao"), R.string.rpl_kb_mayu_17),
        KzTopic(listOf("shader", "shaders"), R.string.rpl_kb_mayu_18),
        KzTopic(listOf("mod", "mods"), R.string.rpl_kb_mayu_19),
        KzTopic(listOf("log"), R.string.rpl_kb_mayu_20),
        KzTopic(listOf("backup"), R.string.rpl_kb_mayu_21),
        KzTopic(listOf("nuvem", "sincroniz"), R.string.rpl_kb_mayu_22),
        KzTopic(listOf("benchmark", "teste de desempenho"), R.string.rpl_kb_mayu_23),
        KzTopic(listOf("crash", "travou", "fechou"), R.string.rpl_kb_mayu_24),
        KzTopic(listOf("grátis", "gratis", "pagar", "pago"), R.string.rpl_kb_mayu_25),
        KzTopic(listOf("chave", "api key", "gemini"), R.string.rpl_kb_mayu_26),
        KzTopic(listOf("modrinth", "curseforge", "baixar mod"), R.string.rpl_kb_mayu_27),
        KzTopic(listOf("quem é você", "quem é vc", "quem e voce", "você é ia", "vc é ia", "voce e ia"), R.string.rpl_kb_mayu_28),
        KzTopic(listOf("recursos", "funções", "funcoes", "o que tem"), R.string.rpl_kb_mayu_29),
        KzTopic(listOf("não faz", "nao faz", "limite", "limites"), R.string.rpl_kb_mayu_30),
    ),
    "mizuha" to listOf(KzTopic(listOf("mod", "instal"), R.string.rpl_kb_mizuha_1), KzTopic(listOf("conflit", "optifine", "sodium", "embeddium"), R.string.rpl_kb_mizuha_2)),
    "shiori" to listOf(KzTopic(listOf("shader", "sombra", "iris"), R.string.rpl_kb_shiori_1), KzTopic(listOf("não aparece", "nao aparece", "não funciona", "nao funciona"), R.string.rpl_kb_shiori_2)),
    "senji" to listOf(
        KzTopic(listOf("log", "erro", "error"), R.string.rpl_kb_senji_1),
        KzTopic(listOf("fechou sozinho", "fecha sozinho", "fechando sozinho", "fechou do nada"), R.string.rpl_kb_senji_2),
        KzTopic(listOf("memória", "memoria", "outofmemory", "sem ram"), R.string.rpl_kb_senji_3),
        KzTopic(listOf("unsupportedclass", "versão do java", "versao do java", "java antigo"), R.string.rpl_kb_senji_4),
        KzTopic(listOf("tela preta", "tela escura"), R.string.rpl_kb_senji_5),
        KzTopic(listOf("mixin"), R.string.rpl_kb_senji_6),
        KzTopic(listOf("dependência", "dependencia", "falta um mod", "which is missing"), R.string.rpl_kb_senji_7),
        KzTopic(listOf("fabric 1.21", "versão do mod", "versao do mod", "versão errada", "versao errada"), R.string.rpl_kb_senji_8),
        KzTopic(listOf("fps", "lento", "travando", "travou", "engasgando"), R.string.rpl_kb_senji_9),
        KzTopic(listOf("aquece", "esquent", "quente", "temperatura"), R.string.rpl_kb_senji_10),
    ),
    "takeru" to listOf(KzTopic(listOf("comando", "console", "terminal"), R.string.rpl_kb_takeru_1)),
    "hikari" to listOf(KzTopic(listOf("botão", "botao", "toque", "touch", "controle", "editor"), R.string.rpl_kb_hikari_1)),
    "reina" to listOf(KzTopic(listOf("baixar", "download", "marketplace", "loja"), R.string.rpl_kb_reina_1)),
    "azuki" to listOf(KzTopic(listOf("ia", "inteligência artificial", "assistente", "chatgpt"), R.string.rpl_kb_azuki_1)),
    "hayato" to listOf(KzTopic(listOf("seguro", "segur", "restaur", "padrão", "padrao", "reset"), R.string.rpl_kb_hayato_1)),
    "ayame" to listOf(KzTopic(listOf("trav", "fech", "recuper", "congel", "crash"), R.string.rpl_kb_ayame_1)),
    "kiyoshi" to listOf(KzTopic(listOf("versão", "versao", "isolament", "pasta", "separ"), R.string.rpl_kb_kiyoshi_1)),
    "mizuki" to listOf(KzTopic(listOf("nuvem", "cloud", "sincron", "online"), R.string.rpl_kb_mizuki_1)),
    "ryota" to listOf(KzTopic(listOf("benchmark", "teste", "medir", "pontu"), R.string.rpl_kb_ryota_1)),
    "koharu" to listOf(KzTopic(listOf("compat", "suporta", "funciona com", "loader"), R.string.rpl_kb_koharu_1)),
    "kohaku" to listOf(KzTopic(listOf("recurso", "resource", "textura"), R.string.rpl_kb_kohaku_1)),
    "natsumi" to listOf(KzTopic(listOf("gráfico", "grafico", "histórico", "historico", "linha do tempo"), R.string.rpl_kb_natsumi_1)),
    "itsuki" to listOf(KzTopic(listOf("prever", "previs", "crash"), R.string.rpl_kb_itsuki_1)),
    "kaori" to listOf(KzTopic(listOf("instal", "install"), R.string.rpl_kb_kaori_1)),
    "hoshi" to listOf(KzTopic(listOf("backup", "copiar", "cópia", "copia", "salvar", "mundo"), R.string.rpl_kb_hoshi_1))
)

/** One area per assistant, explained in three levels: each repeated question in the session goes one level deeper */
private class KzTheme(val keywords: List<String>, val layers: List<Int>, val first: Boolean)

private val KzThemes: Map<String, KzTheme> = mapOf(
    "mayu" to KzTheme(listOf("ajuda", "o que você faz", "o que vc faz", "como funciona"), listOf(R.string.rpl_theme_mayu_1, R.string.rpl_theme_mayu_2, R.string.rpl_theme_mayu_3), first = true),
    "raiko" to KzTheme(listOf("desempenho", "otimiz", "mais leve", "fluido", "travando"), listOf(R.string.rpl_theme_raiko_1, R.string.rpl_theme_raiko_2, R.string.rpl_theme_raiko_3), first = false),
    "mizuha" to KzTheme(listOf("mod"), listOf(R.string.rpl_theme_mizuha_1, R.string.rpl_theme_mizuha_2, R.string.rpl_theme_mizuha_3), first = true),
    "shiori" to KzTheme(listOf("shader", "sombra", "iluminação", "iluminacao"), listOf(R.string.rpl_theme_shiori_1, R.string.rpl_theme_shiori_2, R.string.rpl_theme_shiori_3), first = true),
    "senji" to KzTheme(listOf("erro", "log", "crash", "fechou", "travou", "fechando"), listOf(R.string.rpl_theme_senji_1, R.string.rpl_theme_senji_2, R.string.rpl_theme_senji_3), first = true),
    "takeru" to KzTheme(listOf("comando", "atalho", "navegar"), listOf(R.string.rpl_theme_takeru_1, R.string.rpl_theme_takeru_2, R.string.rpl_theme_takeru_3), first = true),
    "hikari" to KzTheme(listOf("controle", "botão", "botao", "toque", "hud"), listOf(R.string.rpl_theme_hikari_1, R.string.rpl_theme_hikari_2, R.string.rpl_theme_hikari_3), first = true),
    "reina" to KzTheme(listOf("download", "baixar", "loja", "marketplace"), listOf(R.string.rpl_theme_reina_1, R.string.rpl_theme_reina_2, R.string.rpl_theme_reina_3), first = true),
    "azuki" to KzTheme(listOf("assistente", "inteligência artificial", "conversar"), listOf(R.string.rpl_theme_azuki_1, R.string.rpl_theme_azuki_2, R.string.rpl_theme_azuki_3), first = true),
    "hayato" to KzTheme(listOf("seguro", "segurança", "proteger", "restaurar", "padrão", "resetar"), listOf(R.string.rpl_theme_hayato_1, R.string.rpl_theme_hayato_2, R.string.rpl_theme_hayato_3), first = true),
    "ayame" to KzTheme(listOf("recuper", "trav", "congel", "não abre", "nao abre", "sumiu"), listOf(R.string.rpl_theme_ayame_1, R.string.rpl_theme_ayame_2, R.string.rpl_theme_ayame_3), first = true),
    "kiyoshi" to KzTheme(listOf("versão", "versao", "isolamento", "atualizar", "downgrade"), listOf(R.string.rpl_theme_kiyoshi_1, R.string.rpl_theme_kiyoshi_2, R.string.rpl_theme_kiyoshi_3), first = true),
    "mizuki" to KzTheme(listOf("perfil", "perfis", "configurações salvas"), listOf(R.string.rpl_theme_mizuki_1, R.string.rpl_theme_mizuki_2, R.string.rpl_theme_mizuki_3), first = true),
    "ryota" to KzTheme(listOf("benchmark", "medir", "quantos fps", "fps"), listOf(R.string.rpl_theme_ryota_1, R.string.rpl_theme_ryota_2, R.string.rpl_theme_ryota_3), first = true),
    "koharu" to KzTheme(listOf("compatível", "compativel", "compatibilidade", "funciona com"), listOf(R.string.rpl_theme_koharu_1, R.string.rpl_theme_koharu_2, R.string.rpl_theme_koharu_3), first = true),
    "kohaku" to KzTheme(listOf("ram", "memória", "memoria", "cpu", "armazenamento", "recurso"), listOf(R.string.rpl_theme_kohaku_1, R.string.rpl_theme_kohaku_2, R.string.rpl_theme_kohaku_3), first = true),
    "natsumi" to KzTheme(listOf("histórico", "historico", "gráfico", "grafico", "evolução", "evolucao"), listOf(R.string.rpl_theme_natsumi_1, R.string.rpl_theme_natsumi_2, R.string.rpl_theme_natsumi_3), first = true),
    "itsuki" to KzTheme(listOf("crash", "previs", "prever", "vai dar erro", "vai travar"), listOf(R.string.rpl_theme_itsuki_1, R.string.rpl_theme_itsuki_2, R.string.rpl_theme_itsuki_3), first = true),
    "kaori" to KzTheme(listOf("instalar", "instalação", "instalacao", "install", "modpack"), listOf(R.string.rpl_theme_kaori_1, R.string.rpl_theme_kaori_2, R.string.rpl_theme_kaori_3), first = true),
    "hoshi" to KzTheme(listOf("backup", "cópia", "copia", "perder mundo", "mundo"), listOf(R.string.rpl_theme_hoshi_1, R.string.rpl_theme_hoshi_2, R.string.rpl_theme_hoshi_3), first = true)
)

/** Personality lines per assistant: greeting, thanks and what they say when they can't answer */
private class KzSay(val hello: Int, val thanks: Int, val fallback: Int)

private val KzSays: Map<String, KzSay> = mapOf(
    "mayu" to KzSay(R.string.rpl_say_mayu_hello, R.string.rpl_say_mayu_thanks, R.string.rpl_say_mayu_fallback),
    "raiko" to KzSay(R.string.rpl_say_raiko_hello, R.string.rpl_say_raiko_thanks, R.string.rpl_say_raiko_fallback),
    "mizuha" to KzSay(R.string.rpl_say_mizuha_hello, R.string.rpl_say_mizuha_thanks, R.string.rpl_say_mizuha_fallback),
    "shiori" to KzSay(R.string.rpl_say_shiori_hello, R.string.rpl_say_shiori_thanks, R.string.rpl_say_shiori_fallback),
    "senji" to KzSay(R.string.rpl_say_senji_hello, R.string.rpl_say_senji_thanks, R.string.rpl_say_senji_fallback),
    "takeru" to KzSay(R.string.rpl_say_takeru_hello, R.string.rpl_say_takeru_thanks, R.string.rpl_say_takeru_fallback),
    "hikari" to KzSay(R.string.rpl_say_hikari_hello, R.string.rpl_say_hikari_thanks, R.string.rpl_say_hikari_fallback),
    "reina" to KzSay(R.string.rpl_say_reina_hello, R.string.rpl_say_reina_thanks, R.string.rpl_say_reina_fallback),
    "azuki" to KzSay(R.string.rpl_say_azuki_hello, R.string.rpl_say_azuki_thanks, R.string.rpl_say_azuki_fallback),
    "hayato" to KzSay(R.string.rpl_say_hayato_hello, R.string.rpl_say_hayato_thanks, R.string.rpl_say_hayato_fallback),
    "ayame" to KzSay(R.string.rpl_say_ayame_hello, R.string.rpl_say_ayame_thanks, R.string.rpl_say_ayame_fallback),
    "kiyoshi" to KzSay(R.string.rpl_say_kiyoshi_hello, R.string.rpl_say_kiyoshi_thanks, R.string.rpl_say_kiyoshi_fallback),
    "mizuki" to KzSay(R.string.rpl_say_mizuki_hello, R.string.rpl_say_mizuki_thanks, R.string.rpl_say_mizuki_fallback),
    "ryota" to KzSay(R.string.rpl_say_ryota_hello, R.string.rpl_say_ryota_thanks, R.string.rpl_say_ryota_fallback),
    "koharu" to KzSay(R.string.rpl_say_koharu_hello, R.string.rpl_say_koharu_thanks, R.string.rpl_say_koharu_fallback),
    "kohaku" to KzSay(R.string.rpl_say_kohaku_hello, R.string.rpl_say_kohaku_thanks, R.string.rpl_say_kohaku_fallback),
    "natsumi" to KzSay(R.string.rpl_say_natsumi_hello, R.string.rpl_say_natsumi_thanks, R.string.rpl_say_natsumi_fallback),
    "itsuki" to KzSay(R.string.rpl_say_itsuki_hello, R.string.rpl_say_itsuki_thanks, R.string.rpl_say_itsuki_fallback),
    "kaori" to KzSay(R.string.rpl_say_kaori_hello, R.string.rpl_say_kaori_thanks, R.string.rpl_say_kaori_fallback),
    "hoshi" to KzSay(R.string.rpl_say_hoshi_hello, R.string.rpl_say_hoshi_thanks, R.string.rpl_say_hoshi_fallback)
)

private object KzAssistantBrain {
    /** Greeting words and the text each one gets back (the first matching word wins; time-of-day greetings come first) */
    private val greetings = listOf(
        "bom dia" to "Bom dia!", "boa tarde" to "Boa tarde!", "boa noite" to "Boa noite!",
        "e aí" to "E aí!", "e ai" to "E aí!", "eai" to "E aí!", "eae" to "Eae!", "opa" to "Opa!", "salve" to "Salve!",
        "olá" to "Olá!", "ola" to "Olá!", "oi" to "Oi!"
    )
    /** How-are-you questions: answered with the greeting template without a greeting word */
    private val howAreYou = listOf("tudo bem", "tudo bom", "tudo certo", "tudo joia", "como vc está", "como você está", "como voce esta", "como vc esta")
    private val thanksWords = listOf("obrigad", "valeu", "brigad", "tchau", "até mais", "ate mais")

    private fun matches(input: String, keyword: String) =
        Regex("(?<!\\p{L})" + Regex.escape(keyword)).containsMatchIn(input)

    /** Raiko's own topics, or null when the question is not about them */
    private fun raikoTopic(t: String): Int? = when {
        matches(t, "mod") && listOf("otimiz", "melhor", "desempenho", "performance", "fps").any { t.contains(it) } -> R.string.rpl_chat_raiko_mods
        t.contains("resolu") -> R.string.rpl_chat_raiko_res
        t.contains("fps") -> R.string.rpl_chat_raiko_fps
        t.contains("perfil") || t.contains("otimi") || t.contains("desempenho") -> R.string.rpl_chat_raiko_profile
        Regex("\\bram\\b").containsMatchIn(t) || t.contains("memória") || t.contains("memoria") -> R.string.rpl_chat_raiko_ram
        t.contains("renderer") || t.contains("renderiz") || t.contains("mobileglues") || t.contains("zink") -> R.string.rpl_chat_raiko_renderer
        else -> null
    }

    /** Contas simples com dois números (ex.: 59 vezes 4). Hífen e barra só com espaços, para não confundir com datas. */
    private val mathRx = Regex("""(\d+(?:[.,]\d+)?)\s*(dividido por|vezes|mais|menos|x|\*|×|\+|/|-)\s*(\d+(?:[.,]\d+)?)""")

    private fun mathAnswer(context: Context, t: String): String? {
        val m = mathRx.find(t) ?: return null
        val op = m.groupValues[2]
        if ((op == "-" || op == "/") && !m.value.contains(' ')) return null
        val a = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val b = m.groupValues[3].replace(',', '.').toDoubleOrNull() ?: return null
        val result = when (op) {
            "vezes", "x", "*", "×" -> a * b
            "mais", "+" -> a + b
            "menos", "-" -> a - b
            else -> {
                if (b == 0.0) return context.getString(R.string.rpl_math_zero)
                a / b
            }
        }
        val shown = if (result % 1.0 == 0.0) result.toLong().toString()
        else String.format(Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
        return context.getString(R.string.rpl_math_result, m.groupValues[1], op, m.groupValues[3], shown)
    }

    fun reply(context: Context, character: KzCharacter, input: String): String {
        val t = input.lowercase()
        val say = KzSays[character.id]
        val parts = mutableListOf<String>()
        mathAnswer(context, t)?.let { parts += it }
        if (say != null) {
            val greeting = greetings.firstOrNull { matches(t, it.first) }
            if (greeting != null) parts += context.getString(say.hello, greeting.second)
            else if (howAreYou.any { matches(t, it) }) parts += context.getString(say.hello, "").trim()
            else if (thanksWords.any { matches(t, it) }) parts += context.getString(say.thanks)
        }
        val theme = KzThemes[character.id]
        val themeText = if (theme != null && theme.keywords.any { matches(t, it) }) {
            context.getString(theme.layers[KzChatSessions.nextThemeLayer(character.id)])
        } else null
        val specific = if (character.id == "raiko") raikoTopic(t)?.let { context.getString(it) }
        else KzTopics[character.id]?.firstOrNull { topic -> topic.keywords.any { matches(t, it) } }?.answer?.let { context.getString(it) }
        val topicText = if (theme?.first == false) (specific ?: themeText) else (themeText ?: specific)
        if (topicText != null) parts += topicText
        if (parts.isEmpty()) {
            parts += if (say != null) context.getString(say.fallback) else context.getString(R.string.rpl_chat_fallback, character.role)
        }
        return parts.joinToString(" ")
    }
}

private fun avatarUrl(characterId: String) = "file:///android_asset/kz/characters/$characterId.webp"

/**
 * Kz Launcher: chat with one assistant. Glass bubbles over the wallpaper, a greeting when the chat is new,
 * and the reply appears with a short typing effect.
 */
@Composable
fun KzChatScreen(characterId: String, logPath: String? = null, modifier: Modifier = Modifier) {
    val character = KzCharacters.firstOrNull { it.id == characterId } ?: return
    val context = LocalContext.current
    val accent = kzAccent(character.id)
    val messages = remember(characterId) { KzChatSessions.of(characterId) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var keySaved by remember { mutableStateOf(LauncherSettings.rplGeminiKey.getValue()) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var localOn by remember { mutableStateOf(LauncherSettings.kzLocalAi.getValue()) }
    var showLocalDialog by remember { mutableStateOf(false) }
    val localReady = remember(KzLocalAi.revision) { KzLocalAi.isDownloaded(context) }
    //a IA do celular sai da memória quando o chat fecha ou quando outra tela (o jogo) toma o lugar
    DisposableEffect(Unit) { onDispose { KzLocalAi.release() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { KzLocalAi.release() }
    var avatarAnim by remember { mutableStateOf(LauncherSettings.kzAvatarAnimation.getValue()) }
    val bob by rememberInfiniteTransition(label = "avatarBob").animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(animation = tween(1400, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "avatarBobY"
    )

    LaunchedEffect(characterId) {
        if (messages.isEmpty()) {
            val greeting = if (character.id == "raiko") {
                context.getString(R.string.rpl_chat_greeting_raiko, character.name)
            } else {
                context.getString(R.string.rpl_chat_greeting, character.name, character.role)
            }
            messages.add(KzChatMessage(true, greeting, System.currentTimeMillis(), animate = true))
        }
    }
    LaunchedEffect(characterId, logPath) {
        val path = logPath ?: return@LaunchedEffect
        if (!KzChatSessions.markLogAnalyzed(path)) return@LaunchedEffect
        messages.add(KzChatMessage(false, context.getString(R.string.rpl_log_sent), System.currentTimeMillis(), animate = false))
        busy = true
        delay(650)
        val reply = withContext(Dispatchers.IO) { KzLogAnalyzer.analyze(context, File(path)) }
        messages.add(KzChatMessage(true, reply, System.currentTimeMillis(), animate = true))
        busy = false
    }
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    val send: () -> Unit = {
        val text = draft.trim()
        if (text.isNotEmpty() && !busy) {
            draft = ""
            messages.add(KzChatMessage(false, text, System.currentTimeMillis(), animate = false))
            busy = true
            scope.launch {
                val key = keySaved
                val useLocal = localOn && KzLocalAi.isDownloaded(context)
                val local = if (useLocal) KzLocalAi.ask(context, character, messages.toList()) else null
                val first = when {
                    local != null -> KzAiReply(local, null)
                    !useLocal && key.isNotBlank() -> KzAiClient.ask(key, character, messages.toList())
                    else -> null
                }
                val now = System.currentTimeMillis()
                if (first == null) {
                    if (useLocal || key.isNotBlank()) {
                        val notice = if (useLocal) R.string.kz_local_ai_failed else R.string.rpl_ai_unavailable
                        messages.add(KzChatMessage(true, context.getString(notice), now, animate = false, note = true))
                    }
                    delay(650)
                    messages.add(KzChatMessage(true, KzAssistantBrain.reply(context, character, text), now, animate = true))
                } else if (first.handoffTo == null) {
                    messages.add(KzChatMessage(true, first.text, now, animate = true))
                } else {
                    val target = KzCharacters.first { it.id == first.handoffTo }
                    //o personagem atual passa a conversa com a frase de passagem
                    messages.add(KzChatMessage(true, first.text, now, animate = true))
                    messages.add(KzChatMessage(true, context.getString(R.string.rpl_chat_handoff_calling, character.name, target.name), now, animate = false, note = true))
                    delay(900)
                    val second = KzAiClient.ask(key, target, messages.toList(), allowHandoff = false, previousSpeaker = character.name)
                    messages.add(KzChatMessage(true, context.getString(R.string.rpl_chat_handoff_joined, target.name), System.currentTimeMillis(), animate = false, note = true))
                    val answer = second?.text ?: KzAssistantBrain.reply(context, target, text)
                    messages.add(KzChatMessage(true, answer, System.currentTimeMillis(), animate = true, speakerId = target.id))
                }
                busy = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AsyncImage(
                model = avatarUrl(character.id),
                contentDescription = character.name,
                modifier = Modifier.offset(y = if (avatarAnim) bob.dp else 0.dp).size(40.dp).clip(CircleShape).border(1.dp, accent, CircleShape),
                contentScale = ContentScale.Crop
            )
            Column {
                Text(text = character.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(text = character.role, style = MaterialTheme.typography.labelSmall, color = accent)
                Text(
                    text = when {
                        localOn && localReady -> stringResource(R.string.kz_local_ai_on)
                        keySaved.isNotBlank() -> stringResource(R.string.rpl_ai_on)
                        else -> stringResource(R.string.rpl_ai_off)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            TextButton(onClick = {
                avatarAnim = !avatarAnim
                LauncherSettings.kzAvatarAnimation.save(avatarAnim)
            }) {
                Text(
                    text = stringResource(if (avatarAnim) R.string.rpl_chat_anim_on else R.string.rpl_chat_anim_off),
                    color = accent,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            TextButton(onClick = { showLocalDialog = true }) {
                val percent = KzLocalAi.progress
                Text(
                    text = if (percent != null) stringResource(R.string.kz_local_ai_downloading, percent)
                    else stringResource(R.string.kz_local_ai_button),
                    color = accent
                )
            }
            TextButton(onClick = { showKeyDialog = true }) {
                Text(text = stringResource(R.string.rpl_ai_key_button), color = accent)
            }
        }

        if (showLocalDialog) {
            val supported = KzLocalAi.isSupported(context)
            val percent = KzLocalAi.progress
            fun setLocal(on: Boolean) {
                LauncherSettings.kzLocalAi.save(on)
                localOn = on
            }
            AlertDialog(
                onDismissRequest = { showLocalDialog = false },
                title = { Text(text = stringResource(if (localOn) R.string.kz_local_ai_button else R.string.kz_local_ai_confirm_title)) },
                text = {
                    Text(
                        text = when {
                            !supported -> stringResource(R.string.kz_local_ai_unsupported)
                            percent != null -> stringResource(R.string.kz_local_ai_downloading, percent)
                            KzLocalAi.downloadFailed -> stringResource(R.string.kz_local_ai_download_failed)
                            else -> stringResource(R.string.kz_local_ai_warning)
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                confirmButton = {
                    if (supported) {
                        if (localOn && (localReady || percent != null)) {
                            TextButton(onClick = {
                                setLocal(false)
                                showLocalDialog = false
                            }) { Text(text = stringResource(R.string.kz_local_ai_disable)) }
                        } else {
                            TextButton(onClick = {
                                setLocal(true)
                                if (!localReady) KzLocalAi.download(context)
                                showLocalDialog = false
                            }) { Text(text = stringResource(R.string.kz_local_ai_enable)) }
                        }
                    }
                },
                dismissButton = {
                    Row {
                        if (localReady) {
                            TextButton(onClick = {
                                setLocal(false)
                                KzLocalAi.delete(context)
                                showLocalDialog = false
                            }) { Text(text = stringResource(R.string.kz_local_ai_delete)) }
                        }
                        TextButton(onClick = { showLocalDialog = false }) { Text(text = stringResource(R.string.rpl_ai_key_cancel)) }
                    }
                }
            )
        }

        if (showKeyDialog) {
            var keyDraft by remember { mutableStateOf(keySaved) }
            AlertDialog(
                onDismissRequest = { showKeyDialog = false },
                title = { Text(text = stringResource(R.string.rpl_ai_key_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = stringResource(R.string.rpl_ai_key_note), style = MaterialTheme.typography.bodySmall)
                        TextField(
                            value = keyDraft,
                            onValueChange = { keyDraft = it },
                            singleLine = true,
                            placeholder = { Text(text = stringResource(R.string.rpl_ai_key_hint), style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val value = keyDraft.trim()
                        LauncherSettings.rplGeminiKey.save(value)
                        keySaved = value
                        showKeyDialog = false
                    }) { Text(text = stringResource(R.string.rpl_ai_key_save)) }
                },
                dismissButton = {
                    TextButton(onClick = { showKeyDialog = false }) { Text(text = stringResource(R.string.rpl_ai_key_cancel)) }
                }
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { message ->
                if (message.note) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                } else {
                    val speaker = message.speakerId?.let { id -> KzCharacters.firstOrNull { it.id == id } } ?: character
                    ChatBubble(message = message, characterName = speaker.name, avatarId = speaker.id, accent = kzAccent(speaker.id))
                }
            }
        }

        if (busy) {
            Text(text = "...", style = MaterialTheme.typography.labelMedium, color = accent)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val fieldShape = RoundedCornerShape(12.dp)
            TextField(
                value = draft,
                onValueChange = { draft = it },
                modifier = Modifier
                    .weight(1f)
                    .clip(fieldShape)
                    .border(1.dp, accent.copy(alpha = 0.5f), fieldShape),
                placeholder = {
                    Text(text = stringResource(R.string.rpl_chat_input_hint), style = MaterialTheme.typography.bodySmall)
                },
                textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.White),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.06f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = accent
                )
            )
            TextButton(onClick = send, enabled = draft.isNotBlank() && !busy) {
                Text(text = stringResource(R.string.rpl_chat_send), color = accent)
            }
        }
    }
}

@Composable
private fun ChatBubble(message: KzChatMessage, characterName: String, avatarId: String, accent: Color) {
    val shape = RoundedCornerShape(12.dp)
    val who = if (message.fromAssistant) characterName else stringResource(R.string.rpl_chat_you)
    val time = DateFormat.format("HH:mm", message.time).toString()
    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + slideInVertically { it / 3 }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.fromAssistant) Arrangement.Start else Arrangement.End,
            verticalAlignment = Alignment.Bottom
        ) {
            if (message.fromAssistant) {
                AsyncImage(
                    model = avatarUrl(avatarId),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp).clip(CircleShape).border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.size(6.dp))
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .clip(shape)
                    .background(Color.White.copy(alpha = 0.07f))
                    .border(
                        1.dp,
                        if (message.fromAssistant) accent.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.25f),
                        shape
                    )
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "$who  $time",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (message.fromAssistant) accent else Color.White.copy(alpha = 0.6f)
                )
                TypedText(text = message.text, animate = message.animate)
            }
        }
    }
}

/** Reveals the text a couple of letters at a time when the message is new; history is shown at once. */
@Composable
private fun TypedText(text: String, animate: Boolean) {
    var shown by remember(text) { mutableStateOf(if (animate) "" else text) }
    LaunchedEffect(text, animate) {
        if (animate) {
            var i = 0
            while (i < text.length) {
                i = minOf(text.length, i + 2)
                shown = text.substring(0, i)
                delay(18)
            }
        }
    }
    Text(text = shown, style = MaterialTheme.typography.bodySmall, color = Color.White)
}
