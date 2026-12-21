package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.app.ActivityManager
import android.content.Context
import java.io.File

/**
 * Leitura real do aparelho (memória, núcleos, frequência máxima e memória reservada para o jogo).
 * Só lê; não altera nada no sistema. Campos que o Android não libera ficam como null.
 */
object KzHardware {
    private const val MB = 1024L * 1024L

    data class Snapshot(
        val ramTotalMb: Long,
        val ramAvailMb: Long,
        val cores: Int,
        val maxFreqMhz: Long?,
        val heapMaxMb: Long,
        val thermal: KzThermal.Reading
    )

    /** Regras simples sobre as leituras. Não são um teste de FPS. */
    enum class Advice { LOW_TOTAL_RAM, LOW_AVAILABLE_RAM, LOW_HEAP, HOT, ALL_GOOD }

    fun read(context: Context): Snapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)

        val cores = Runtime.getRuntime().availableProcessors()
        val freqs = (0 until cores).mapNotNull { i ->
            File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
                .takeIf { it.canRead() }
                ?.readText()?.trim()?.toLongOrNull()
        }
        val maxFreq = freqs.maxOrNull()?.let { it / 1000 }

        return Snapshot(
            ramTotalMb = mi.totalMem / MB,
            ramAvailMb = mi.availMem / MB,
            cores = cores,
            maxFreqMhz = maxFreq,
            heapMaxMb = Runtime.getRuntime().maxMemory() / MB,
            thermal = KzThermal.read(context)
        )
    }

    fun advice(s: Snapshot): List<Advice> {
        val list = mutableListOf<Advice>()
        if (s.ramTotalMb in 1 until 6144) list += Advice.LOW_TOTAL_RAM
        if (s.ramAvailMb in 1 until 1024) list += Advice.LOW_AVAILABLE_RAM
        if (s.heapMaxMb in 1 until 2048) list += Advice.LOW_HEAP
        if (s.thermal.rest) list += Advice.HOT
        if (list.isEmpty()) list += Advice.ALL_GOOD
        return list
    }
}
