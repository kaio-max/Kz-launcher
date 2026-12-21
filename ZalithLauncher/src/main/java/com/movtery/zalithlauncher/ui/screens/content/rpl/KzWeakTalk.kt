package com.movtery.zalithlauncher.ui.screens.content.rpl

import kotlin.random.Random

/**
 * Conversa simples da mesa do Kz Rest: frases prontas que trocam de nome e assunto.
 * Não usa internet, não usa chave e não gasta cota. É "IA fraca" de propósito.
 */
object KzWeakTalk {
    private val openers = listOf(
        "Gente, que dia pesado.",
        "Alguém mais tá exausto?",
        "Juro que o trabalho hoje não acaba mais.",
        "Bora fazer uma pausa, vai.",
        "Tô cansado demais pra pensar direito.",
        "Chefe mandou mais uma tarefa de última hora.",
        "Quem aguenta esse ritmo todo?",
        "Ainda bem que essa mesa existe pra descansar."
    )

    private val replies = listOf(
        "Verdade, {me}, a coisa tá difícil.",
        "Concordo com você, {other}.",
        "Calma, {other}, respira um pouco.",
        "Pelo menos hoje não é segunda.",
        "Depois a gente conta mais disso.",
        "Eu também tô no limite.",
        "Bora tomar um café e voltar.",
        "Haha, {other}, você sempre fala isso."
    )

    /** Uma fala para [speaker]. [step] 0 = abertura; depois, respostas. */
    fun line(speaker: String, others: List<String>, step: Int): String {
        val pool = if (step % 4 == 0) openers else replies
        val other = others.randomOrNull() ?: "pessoal"
        return pool.random()
            .replace("{me}", speaker)
            .replace("{other}", other)
            .take(160)
    }
}
