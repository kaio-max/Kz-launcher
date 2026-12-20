package com.movtery.zalithlauncher.ui.screens.content.rpl

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Kz Launcher: conversa com a API do Gemini (plano gratuito).
 * Devolve null quando não consegue responder (sem chave, sem internet, limite atingido), e o chat usa as respostas offline.
 */
object KzAiClient {
    private const val MODEL = "gemini-2.5-flash-lite"
    private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent"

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

    private fun systemPrompt(c: KzCharacter): String = """
Você é ${c.name}, assistente do Kz Launcher (launcher de Minecraft Java para Android). Sua área: ${c.role}.
Sua personalidade: ${personality[c.id] ?: "prestativa"}. Fale com essa voz, sem repetir a mesma frase.
Regras:
- Responda só sobre o Kz Launcher e sobre jogar Minecraft com ele. Para outros assuntos, diga em uma frase que só ajuda com o launcher e indique o assistente certo da equipe.
- Fale só de funções listadas abaixo. Nunca invente menus, botões ou funções. Se não souber, diga que não sabe.
- Responda em português do Brasil, de forma curta: no máximo 6 frases, salvo quando o usuário pedir passo a passo.
- Equipe: Mayu (assuntos gerais), Raiko (desempenho), Mizuha (mods), Shiori (shaders), Senji (logs e conflitos), Hikari (controles de toque), Kiyoshi (versões).
Funções que existem: resolução do jogo; escolha de renderer (MobileGlues, Zink); perfis de Desempenho, Qualidade e Manual; instalar os mods do perfil (só Fabric 1.20.2 ou 1.21.1); quantidade de RAM; escolha do Java; contador de FPS; mostrar uso de memória; escurecer, desfocar e trocar o papel de parede; editor de controles de toque; forçar fechar o jogo; botão de log do jogo; baixar mods, shaders, modpacks e pacotes de recursos; isolamento de versão; importar modpack.
Funções que AINDA NÃO existem: recomendação automática, benchmark, sincronização na nuvem, backup automático, previsão de crash, checagem automática de conflito de mods.
""".trimIndent()

    /**
     * @param history conversa até agora, com a última mensagem sendo a pergunta do usuário
     * @return a resposta, ou null se não foi possível responder
     */
    suspend fun ask(apiKey: String, character: KzCharacter, history: List<KzChatMessage>): String? = withContext(Dispatchers.IO) {
        try {
            val contents = JSONArray()
            var started = false
            for (m in history.takeLast(12)) {
                if (!started && m.fromAssistant) continue
                started = true
                contents.put(
                    JSONObject()
                        .put("role", if (m.fromAssistant) "model" else "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", m.text)))
                )
            }
            if (contents.length() == 0) return@withContext null

            val body = JSONObject()
                .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt(character)))))
                .put("contents", contents)
                .put("generationConfig", JSONObject().put("maxOutputTokens", 400).put("temperature", 0.6))

            val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 30000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
            }
            try {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) return@withContext null
                val text = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                JSONObject(text).getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts").getJSONObject(0)
                    .getString("text").trim().ifEmpty { null }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            null
        }
    }
}
