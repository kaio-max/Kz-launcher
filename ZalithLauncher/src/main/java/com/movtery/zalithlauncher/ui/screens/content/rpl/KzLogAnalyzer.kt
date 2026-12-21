package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.content.Context
import com.movtery.zalithlauncher.R
import java.io.File

/** Offline check of a game log against known conflict messages. It changes nothing in the game or the files. */
object KzLogAnalyzer {
    private class Rule(val markers: List<String>, val answer: Int)

    private val rules = listOf(
        Rule(listOf("incompatible mod"), R.string.rpl_log_incompatible),
        Rule(listOf("duplicate mod", "duplicatemodsfound", "found duplicate"), R.string.rpl_log_duplicate),
        Rule(listOf("which is missing"), R.string.rpl_log_missing),
        Rule(listOf("mixin apply failed", "mixinapplyerror"), R.string.rpl_log_mixin),
        Rule(listOf("nosuchmethoderror", "noclassdeffounderror", "classnotfoundexception"), R.string.rpl_log_version),
        Rule(listOf("outofmemoryerror"), R.string.rpl_log_memory),
        Rule(listOf("unsupportedclassversionerror"), R.string.rpl_log_java)
    )

    /** Keeps only the last lines, so a very big log doesn't fill the memory. */
    private fun readTail(file: File, maxLines: Int = 4000): List<String> {
        val tail = ArrayDeque<String>()
        file.bufferedReader().useLines { lines ->
            lines.forEach { line ->
                tail.addLast(line)
                if (tail.size > maxLines) tail.removeFirst()
            }
        }
        return tail.toList()
    }

    /** Linhas que o próprio Fabric escreve com os mods envolvidos (começam com "- "). */
    private val fabricLine = Regex("""^\s*-\s+(.*)$""")

    /** Lista os mods do conflito e diz o que fazer: instalar dependência, ou tirar um dos mods que brigam. */
    private fun modDetail(context: Context, lines: List<String>): String? {
        val hits = lines.mapNotNull { line ->
            val m = fabricLine.find(line) ?: return@mapNotNull null
            val text = m.groupValues[1].trim()
            val lower = text.lowercase()
            val relevant = lower.contains("requires") || lower.contains("conflict") ||
                lower.contains("incompatible") || lower.contains("which is missing")
            if (relevant) text.take(200) else null
        }.distinct().take(6)
        if (hits.isEmpty()) return null

        val missing = hits.any { val l = it.lowercase(); l.contains("requires") || l.contains("which is missing") }
        val conflict = hits.any { val l = it.lowercase(); l.contains("conflict") || l.contains("incompatible") }
        val sb = StringBuilder(context.getString(R.string.rpl_log_mods_intro))
        hits.forEach { sb.append("\n• ").append(it) }
        val fix = when {
            missing -> R.string.rpl_log_fix_missing
            conflict -> R.string.rpl_log_fix_conflict
            else -> R.string.rpl_log_fix_generic
        }
        sb.append("\n\n").append(context.getString(fix))
        return sb.toString()
    }

    fun analyze(context: Context, file: File): String {
        if (!file.exists()) return context.getString(R.string.rpl_log_no_file)
        val tail = readTail(file)
        val found = LinkedHashMap<Int, MutableList<String>>()
        for (line in tail) {
            val lower = line.lowercase()
            for (rule in rules) {
                if (rule.markers.any { lower.contains(it) }) {
                    found.getOrPut(rule.answer) { mutableListOf() }.add(line.trim().take(160))
                }
            }
        }
        val detail = modDetail(context, tail)
        if (found.isEmpty() && detail == null) return context.getString(R.string.rpl_log_none)
        val sb = StringBuilder(context.getString(R.string.rpl_log_intro))
        detail?.let { sb.append("\n\n").append(it) }
        for ((answer, examples) in found) {
            sb.append("\n\n").append(context.getString(answer))
            examples.distinct().take(2).forEach { sb.append("\n").append(context.getString(R.string.rpl_log_line, it)) }
        }
        return sb.toString()
    }
}
