package com.movtery.zalithlauncher.ui.screens.content.rpl

import com.movtery.zalithlauncher.setting.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Resposta do cérebro. [handoffTo] indica o id do colega que deve assumir a conversa, ou null. */
class KzAiReply(val text: String, val handoffTo: String?)

/**
 * Kz Launcher: cérebro compartilhado da equipe, com a API do Gemma (plano gratuito, mesma chave do Google AI Studio).
 * É chamado só quando o usuário faz uma pergunta. Devolve null quando não consegue responder
 * (sem chave, sem internet, limite atingido). Não há resposta offline: a conversa precisa de IA e internet.
 */
object KzAiClient {
    /** Modelos Gemma oferecidos no diálogo da chave. [minRamMb] é a memória a partir da qual o app recomenda cada um. */
    class KzGemma(val id: String, val label: String, val minRamMb: Long)

    val GEMMAS = listOf(
        KzGemma("gemma-3-1b-it", "Gemma 3 1B (leve e rápida)", 0),
        KzGemma("gemma-3-4b-it", "Gemma 3 4B (equilibrada)", 6144),
        KzGemma("gemma-3-12b-it", "Gemma 3 12B (inteligente)", 10240),
        KzGemma("gemma-3-27b-it", "Gemma 3 27B (mais inteligente)", 14336)
    )

    /** Modelo recomendado pela memória do aparelho. Só escolhe o padrão: a resposta vem do servidor. */
    /** Motivo da última falha (código HTTP ou erro de conexão), para mostrar no chat. */
    @Volatile var lastError: String? = null

    fun recommendedFor(ramTotalMb: Long): KzGemma = GEMMAS.last { ramTotalMb >= it.minRamMb }

    /** Modelo escolhido pelo usuário, ou o recomendado se ainda não escolheu. */
    fun currentModel(ramTotalMb: Long): String {
        val saved = LauncherSettings.kzGemmaModel.getValue()
        return if (GEMMAS.any { it.id == saved }) saved else recommendedFor(ramTotalMb).id
    }

    private fun endpoint(model: String) = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"

    /**
     * URL do Worker do Cloudflare que guarda a chave da IA no servidor (a chave nunca vai para o app).
     * Deixe vazio até publicar o Worker (veja cloudflare/kz-ai/README.md).
     */
    const val WORKER_URL = ""

    /** Tem como responder pela nuvem: chave colada pela pessoa, ou o Worker configurado. */
    fun cloudAvailable(apiKey: String): Boolean = apiKey.isNotBlank() || WORKER_URL.isNotBlank()
    private val handoffTag = Regex("^\\[\\[encaminhar:([a-z]+)]]\\s*")

    private val personality = mapOf(
        "mayu" to "inteligente, observadora e precisa",
        "raiko" to "competitiva, energética e empolgada",
        "mizuha" to "organizada e estratégica",
        "shiori" to "artística e detalhista",
        "senji" to "científico e analítico",
        "takeru" to "confiante e comunicativo",
        "hikari" to "criativa e expressiva",
        "reina" to "elegante e persuasiva",
        "azuki" to "divertida e prestativa",
        "hayato" to "sério e protetor",
        "ayame" to "cuidadosa e paciente",
        "kiyoshi" to "lógico e disciplinado",
        "mizuki" to "tranquila e organizada",
        "ryota" to "determinado e objetivo",
        "koharu" to "curiosa e estudiosa",
        "kohaku" to "racional e técnico",
        "natsumi" to "observadora e dinâmica",
        "itsuki" to "reservado e investigativo",
        "kaori" to "prática e eficiente",
        "hoshi" to "calma e confiável"
    )

    private fun systemPrompt(c: KzCharacter, allowHandoff: Boolean, previousSpeaker: String?): String {
        val team = KzCharacters.joinToString("\n") { "- ${it.id} (${it.name}): ${it.role}" }
        val handoffRule = if (allowHandoff) {
            "Se a pergunta for claramente da área de outro assistente da equipe, NÃO responda o assunto: comece a resposta exatamente com [[encaminhar:id]] (id do assistente da lista), seguido de uma frase curta de passagem. Só encaminhe quando for realmente outra área, e nunca para você mesmo."
        } else {
            "Você está respondendo agora, sem encaminhar para outro assistente."
        }
        val takeover = if (previousSpeaker != null) {
            "Você assumiu esta conversa de $previousSpeaker. Cumprimente rapidamente e responda a última pergunta."
        } else ""
        return """
Você é ${c.name}, assistente do Kz Launcher (launcher de Minecraft Java para Android). Sua área: ${c.role}.
Sua personalidade: ${personality[c.id] ?: "prestativa"}. Fale com essa voz, sem repetir a mesma frase.
$takeover
Regras:
- Pode responder perguntas do dia a dia e de qualquer assunto (curiosidades, estudos, dicas, conversas), de forma correta e simples. Quando a pergunta tiver relação com o launcher ou com Minecraft, conecte com o app. Se não tiver certeza de um fato, diga que não tem certeza em vez de inventar. Sobre saúde, dinheiro ou assuntos jurídicos, dê a informação geral e sugira um profissional.
- $handoffRule
- Fale só de funções listadas abaixo. Nunca invente menus, botões ou funções. Se não souber, diga que não sabe.
- Responda em português do Brasil, de forma curta: no máximo 6 frases, salvo quando o usuário pedir passo a passo.
- Fale como uma pessoa conversando, não como um manual: frases curtas e naturais, com um jeito leve de falar do português do Brasil, combinando com sua personalidade.
- Reaja ao que a pessoa disse. Se ela cumprimentar, cumprimente de volta do mesmo jeito. Se perguntar como você está, responda e pergunte como ela está.
- Não despeje tudo de uma vez: responda o que foi perguntado e, quando fizer sentido, deixe uma pergunta para continuar a conversa.
- Lembre do que já foi dito nesta conversa e não repita a mesma frase.
- Se alguém perguntar sinceramente se você é uma IA, responda com a verdade, sem fingir ser humano.
Equipe (id: nome e área):
$team
Funções que existem: resolução do jogo; escolha de renderer (MobileGlues, Zink); perfis de Desempenho, Qualidade e Manual; instalar os mods do perfil (só Fabric 1.20.2 ou 1.21.1); quantidade de RAM; escolha do Java; contador de FPS; mostrar uso de memória; escurecer, desfocar e trocar o papel de parede; editor de controles de toque; forçar fechar o jogo; botão de log do jogo; baixar mods, shaders, modpacks e pacotes de recursos; isolamento de versão; importar modpack.
Funções que AINDA NÃO existem: recomendação automática, benchmark, sincronização na nuvem, backup automático, previsão de crash, checagem automática de conflito de mods.
""".trimIndent()
    }

    /**
     * @param history conversa até agora, com a última mensagem sendo a pergunta do usuário
     * @return a resposta, ou null se não foi possível responder
     */
    suspend fun ask(
        apiKey: String,
        model: String,
        character: KzCharacter,
        history: List<KzChatMessage>,
        allowHandoff: Boolean = true,
        previousSpeaker: String? = null
    ): KzAiReply? = withContext(Dispatchers.IO) {
        lastError = null
        //sem chave no app: usa o Worker do Cloudflare, que tem a chave guardada no servidor
        val viaWorker = apiKey.isBlank() && WORKER_URL.isNotBlank()
        try {
            val contents = JSONArray()
            var started = false
            for (m in history.filter { !it.note }.takeLast(12)) {
                if (!started && m.fromAssistant) continue
                started = true
                contents.put(
                    JSONObject()
                        .put("role", if (m.fromAssistant) "model" else "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", m.text)))
                )
            }
            if (contents.length() == 0) return@withContext null

            val system = systemPrompt(character, allowHandoff, previousSpeaker)
            val body = JSONObject()
                .put("contents", contents)
                .put("generationConfig", JSONObject().put("maxOutputTokens", 400).put("temperature", 0.6))
            if (viaWorker) body.put("model", model) //o Worker lê o modelo e tira este campo antes de enviar ao Gemini

            //o Gemini aceita instrução de sistema separada; para o Gemma o texto vai junto da primeira mensagem
            if (model.startsWith("gemini")) {
                body.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            } else {
                val first = contents.getJSONObject(0).getJSONArray("parts").getJSONObject(0)
                first.put("text", system + "\n\nMensagem da pessoa:\n" + first.getString("text"))
            }

            val conn = (URL(if (viaWorker) WORKER_URL else endpoint(model)).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (!viaWorker) setRequestProperty("x-goog-api-key", apiKey)
            }
            try {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) {
                    lastError = "HTTP ${conn.responseCode}"
                    return@withContext null
                }
                val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val text = JSONObject(raw).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                    .getString("text").trim()
                val tag = handoffTag.find(text)
                val rest = if (tag != null) text.substring(tag.range.last + 1).trim() else text
                if (rest.isEmpty()) return@withContext null
                val target = tag?.groupValues?.get(1)
                val valid = allowHandoff && target != null && target != character.id && KzCharacters.any { it.id == target }
                KzAiReply(rest, if (valid) target else null)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            lastError = e.javaClass.simpleName
            null
        }
    }
}
