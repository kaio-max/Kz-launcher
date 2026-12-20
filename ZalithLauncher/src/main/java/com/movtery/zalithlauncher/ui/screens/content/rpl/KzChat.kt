package com.movtery.zalithlauncher.ui.screens.content.rpl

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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.movtery.zalithlauncher.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Kz Launcher: one line of a conversation. Kept in memory for the app session only. */
class KzChatMessage(
    val fromAssistant: Boolean,
    val text: String,
    val time: Long,
    val animate: Boolean
)

/** Conversations per assistant, in memory: reopening a chat keeps its history while the app session lasts. */
object KzChatSessions {
    private val sessions = HashMap<String, SnapshotStateList<KzChatMessage>>()

    fun of(characterId: String): SnapshotStateList<KzChatMessage> =
        sessions.getOrPut(characterId) { mutableStateListOf() }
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

/**
 * Offline answers by keywords. There is no AI model in the app yet: the answers are the launcher's own steps.
 * Only Raiko (Performance Engine) has detailed answers for now.
 */
private object KzAssistantBrain {
    fun reply(context: Context, character: KzCharacter, input: String): String {
        if (character.id != "raiko") {
            return context.getString(R.string.rpl_chat_generic, character.role)
        }
        val t = input.lowercase()
        val answer = when {
            t.contains("resolu") -> R.string.rpl_chat_raiko_res
            t.contains("fps") -> R.string.rpl_chat_raiko_fps
            t.contains("perfil") || t.contains("otimi") || t.contains("desempenho") -> R.string.rpl_chat_raiko_profile
            Regex("\\bram\\b").containsMatchIn(t) || t.contains("memória") || t.contains("memoria") -> R.string.rpl_chat_raiko_ram
            t.contains("renderer") || t.contains("renderiz") || t.contains("mobileglues") || t.contains("zink") -> R.string.rpl_chat_raiko_renderer
            else -> R.string.rpl_chat_raiko_fallback
        }
        return context.getString(answer)
    }
}

private fun avatarUrl(characterId: String) = "file:///android_asset/kz/characters/$characterId.webp"

/**
 * Kz Launcher: chat with one assistant. Glass bubbles over the wallpaper, a greeting when the chat is new,
 * and the reply appears with a short typing effect.
 */
@Composable
fun KzChatScreen(characterId: String, modifier: Modifier = Modifier) {
    val character = KzCharacters.firstOrNull { it.id == characterId } ?: return
    val context = LocalContext.current
    val accent = kzAccent(character.id)
    val messages = remember(characterId) { KzChatSessions.of(characterId) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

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
                delay(650)
                messages.add(
                    KzChatMessage(true, KzAssistantBrain.reply(context, character, text), System.currentTimeMillis(), animate = true)
                )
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
                modifier = Modifier.size(40.dp).clip(CircleShape).border(1.dp, accent, CircleShape),
                contentScale = ContentScale.Crop
            )
            Column {
                Text(text = character.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(text = character.role, style = MaterialTheme.typography.labelSmall, color = accent)
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages) { message ->
                ChatBubble(message = message, characterName = character.name, avatarId = character.id, accent = accent)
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
                    .shadow(
                        elevation = if (message.fromAssistant) 8.dp else 0.dp,
                        shape = shape,
                        ambientColor = accent,
                        spotColor = accent
                    )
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
