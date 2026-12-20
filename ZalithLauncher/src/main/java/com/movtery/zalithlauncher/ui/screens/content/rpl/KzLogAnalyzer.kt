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

    fun analyze(context: Context, file: File): String {
        if (!file.exists()) return context.getString(R.string.rpl_log_no_file)
        val found = LinkedHashMap<Int, MutableList<String>>()
        for (line in readTail(file)) {
            val lower = line.lowercase()
            for (rule in rules) {
                if (rule.markers.any { lower.contains(it) }) {
                    found.getOrPut(rule.answer) { mutableListOf() }.add(line.trim().take(160))
                }
            }
        }
        if (found.isEmpty()) return context.getString(R.string.rpl_log_none)
        val sb = StringBuilder(context.getString(R.string.rpl_log_intro))
        for ((answer, examples) in found) {
            sb.append("\n\n").append(context.getString(answer))
            examples.distinct().take(2).forEach { sb.append("\n").append(context.getString(R.string.rpl_log_line, it)) }
        }
        return sb.toString()
    }
}
