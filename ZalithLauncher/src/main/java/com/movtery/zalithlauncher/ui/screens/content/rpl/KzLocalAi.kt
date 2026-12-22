package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Kz Launcher: IA que roda no próprio celular (LiteRT-LM), sem chave e, depois de baixada, sem internet.
 * Vem desativada; o modelo não vai no APK e só é baixado quando o usuário ativa.
 */
object KzLocalAi {
    private const val MODEL_FILE = "qwen3_0.6b_nothink_q4_block32_ekv1280.litertlm"
    private const val MODEL_URL = "https://huggingface.co/litert-community/Qwen3-0.6B-int4/resolve/main/$MODEL_FILE"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()
    private var engine: Engine? = null

    /** Progresso do download de 0 a 100, ou null quando nada está sendo baixado */
    var progress by mutableStateOf<Int?>(null)
        private set
    var downloadFailed by mutableStateOf(false)
        private set
    /** Muda quando o modelo é baixado ou apagado, para a tela se atualizar */
    var revision by mutableStateOf(0)
        private set

    private fun modelFile(context: Context) = File(context.filesDir, "kz_ai/$MODEL_FILE")

    fun isDownloaded(context: Context): Boolean = modelFile(context).isFile

    /** Só celulares 64 bits com pelo menos uns 4 GB de RAM */
    fun isSupported(context: Context): Boolean {
        val info = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
        return Build.SUPPORTED_64_BIT_ABIS.isNotEmpty() && info.totalMem > 3_300_000_000L
    }

    /** Baixa o modelo; continua de onde parou se o download anterior foi interrompido */
    fun download(context: Context) {
        if (progress != null) return
        val target = modelFile(context.applicationContext)
        progress = 0
        downloadFailed = false
        scope.launch {
            val part = File(target.path + ".part")
            try {
                target.parentFile?.mkdirs()
                val done = if (part.isFile) part.length() else 0L
                val conn = URL(MODEL_URL).openConnection() as HttpURLConnection
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                if (done > 0) conn.setRequestProperty("Range", "bytes=$done-")
                try {
                    val code = conn.responseCode
                    check(code == 200 || code == 206) { "HTTP $code" }
                    val resumed = code == 206
                    var written = if (resumed) done else 0L
                    val length = conn.contentLengthLong
                    val total = if (length > 0) written + length else -1L
                    conn.inputStream.use { input ->
                        FileOutputStream(part, resumed).use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                output.write(buffer, 0, n)
                                written += n
                                if (total > 0) progress = (written * 100 / total).toInt()
                            }
                        }
                    }
                    check(total < 0 || written == total) { "incomplete" }
                } finally {
                    conn.disconnect()
                }
                check(part.renameTo(target)) { "rename" }
                revision++
            } catch (e: Exception) {
                downloadFailed = true
            } finally {
                progress = null
            }
        }
    }

    /** Apaga o modelo e libera o espaço */
    fun delete(context: Context) {
        val file = modelFile(context.applicationContext)
        scope.launch {
            lock.withLock {
                closeEngine()
                file.delete()
                File(file.path + ".part").delete()
            }
            revision++
        }
    }

    /** Tira o modelo da memória, por exemplo quando o jogo abre ou o chat fecha */
    fun release() {
        scope.launch { lock.withLock { closeEngine() } }
    }

    private fun closeEngine() {
        runCatching { engine?.close() }
        engine = null
    }

    /** @return a resposta, ou null se a IA do celular não conseguiu responder */
    suspend fun ask(context: Context, character: KzCharacter, history: List<KzChatMessage>): String? {
        val app = context.applicationContext
        val messages = history.filter { !it.note }
        val question = messages.lastOrNull { !it.fromAssistant }?.text ?: return null
        //o modelo aceita pouco texto: manda só as últimas falas, cortadas
        val previous = messages.dropLast(1).takeLast(4).dropWhile { it.fromAssistant }.map {
            val text = it.text.take(300)
            if (it.fromAssistant) Message.model(text) else Message.user(text)
        }
        val prompt = "Você é ${character.name}, assistente do Kz Launcher, um launcher de Minecraft Java para Android. " +
            "Sua área: ${character.role}. Responda em português do Brasil, em no máximo 4 frases. " +
            "Não invente menus nem funções. Se não souber, diga que não sabe."
        return withContext(Dispatchers.IO) {
            lock.withLock {
                try {
                    val file = modelFile(app)
                    if (!file.isFile) return@withLock null
                    val running = engine ?: Engine(
                        EngineConfig(modelPath = file.absolutePath, backend = Backend.CPU(), cacheDir = app.cacheDir.absolutePath)
                    ).also {
                        it.initialize()
                        engine = it
                    }
                    running.createConversation(
                        ConversationConfig(systemInstruction = Contents.of(prompt), initialMessages = previous)
                    ).use { conversation ->
                        conversation.sendMessage(question.take(600)).toString().trim().ifEmpty { null }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    closeEngine()
                    null
                }
            }
        }
    }
}
