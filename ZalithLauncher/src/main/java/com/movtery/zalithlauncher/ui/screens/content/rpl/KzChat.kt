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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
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
    val ramMb = remember { KzHardware.read(context).ramTotalMb }
    var model by remember { mutableStateOf(KzAiClient.currentModel(ramMb)) }
    var localOn by remember { mutableStateOf(LauncherSettings.kzLocalAi.getValue()) }
    var showLocalDialog by remember { mutableStateOf(false) }
    val localReady = remember(KzLocalAi.revision) { KzLocalAi.isDownloaded(context) }
    //a IA do celular sai da memória quando o chat fecha ou quando outra tela (o jogo) toma o lugar
    DisposableEffect(Unit) { onDispose { KzLocalAi.release() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { KzLocalAi.release() }
    var showKeyDialog by remember { mutableStateOf(false) }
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
                    !useLocal && KzAiClient.cloudAvailable(key) -> KzAiClient.ask(key, model, character, messages.toList())
                    else -> null
                }
                val now = System.currentTimeMillis()
                if (first == null) {
                    val notice = when {
                        useLocal -> R.string.kz_local_ai_failed
                        !KzAiClient.cloudAvailable(key) -> R.string.rpl_ai_needs_key
                        else -> R.string.rpl_ai_unavailable
                    }
                    messages.add(KzChatMessage(true, context.getString(notice, KzAiClient.lastError ?: "sem detalhe"), now, animate = false, note = true))
                } else if (first.handoffTo == null) {
                    messages.add(KzChatMessage(true, first.text, now, animate = true))
                } else {
                    val target = KzCharacters.first { it.id == first.handoffTo }
                    //o personagem atual passa a conversa com a frase de passagem
                    messages.add(KzChatMessage(true, first.text, now, animate = true))
                    messages.add(KzChatMessage(true, context.getString(R.string.rpl_chat_handoff_calling, character.name, target.name), now, animate = false, note = true))
                    delay(900)
                    val second = KzAiClient.ask(key, model, target, messages.toList(), allowHandoff = false, previousSpeaker = character.name)
                    messages.add(KzChatMessage(true, context.getString(R.string.rpl_chat_handoff_joined, target.name), System.currentTimeMillis(), animate = false, note = true))
                    val answer = second?.text ?: context.getString(R.string.rpl_ai_unavailable, KzAiClient.lastError ?: "sem detalhe")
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
                        KzAiClient.cloudAvailable(keySaved) -> stringResource(R.string.rpl_ai_on)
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
            var modelDraft by remember { mutableStateOf(model) }
            AlertDialog(
                onDismissRequest = { showKeyDialog = false },
                title = { Text(text = stringResource(R.string.rpl_ai_key_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(text = stringResource(R.string.rpl_ai_key_note), style = MaterialTheme.typography.bodySmall)
                        Column {
                            val recommended = KzAiClient.recommendedFor(ramMb).id
                            KzAiClient.GEMMAS.forEach { g ->
                                TextButton(onClick = { modelDraft = g.id }) {
                                    val mark = if (modelDraft == g.id) "● " else "○ "
                                    val tag = if (g.id == recommended) "  (${stringResource(R.string.rpl_ai_recommended)})" else ""
                                    Text(text = mark + g.label + tag, style = MaterialTheme.typography.bodySmall, color = accent)
                                }
                            }
                        }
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
                        LauncherSettings.kzGemmaModel.save(modelDraft)
                        model = modelDraft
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
