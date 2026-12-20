package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.app.ActivityManager
import android.content.Context
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.addons.modloader.ModLoader
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionFolders
import org.json.JSONObject
import java.util.Locale
import java.util.zip.ZipFile

/** Resultado de uma verificação. NOT_TESTED = não há evidência ainda; nunca vira COMPATIBLE sozinho. */
enum class KzCompat { COMPATIBLE, PARTIAL, INCOMPATIBLE, NOT_TESTED }

data class KzCheck(val label: Int, val status: KzCompat, val detail: String)

data class KzCompatReport(val checks: List<KzCheck>, val overall: KzCompat)

/**
 * KZ Graphics Engine, etapa 1: leitura da instalação, sem alterar nenhum arquivo do jogo.
 * COMPATIBLE aqui quer dizer "bate com a faixa documentada na página oficial do GGTU",
 * não "testado no aparelho".
 */
object KzGraphicsCompat {
    /** Faixa de versões do Minecraft da página oficial do GGTU (Modrinth): "1.21–1.21.1". */
    private val GGTU_GAME_VERSIONS = setOf("1.21", "1.21.1")

    /** Lê o fabric.mod.json de cada jar da pasta de mods: id -> versão. Jar com erro é ignorado. */
    fun readMods(version: Version): Map<String, String> {
        val dir = VersionFolders.MOD.getDir(version.getGameDir())
        val jars = dir.listFiles { f -> f.isFile && f.name.endsWith(".jar", ignoreCase = true) } ?: return emptyMap()
        val out = HashMap<String, String>()
        for (jar in jars) {
            try {
                ZipFile(jar).use { zip ->
                    val entry = zip.getEntry("fabric.mod.json") ?: return@use
                    val text = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                    val json = JSONObject(text)
                    val id = json.optString("id")
                    if (id.isNotEmpty()) out[id] = json.optString("version")
                }
            } catch (_: Exception) {
                // jar corrompido ou sem metadados Fabric: ignora
            }
        }
        return out
    }

    fun check(context: Context, version: Version): KzCompatReport {
        val info = version.getVersionInfo()
        val mods = readMods(version)
        val checks = mutableListOf<KzCheck>()

        val loader: ModLoader? = info?.primaryLoader?.loader
        checks += when (loader) {
            null -> KzCheck(R.string.rpl_gfx_check_loader, KzCompat.NOT_TESTED, context.getString(R.string.rpl_gfx_d_loader_unknown))
            ModLoader.FABRIC -> KzCheck(R.string.rpl_gfx_check_loader, KzCompat.COMPATIBLE, context.getString(R.string.rpl_gfx_d_loader_ok))
            else -> KzCheck(R.string.rpl_gfx_check_loader, KzCompat.INCOMPATIBLE, context.getString(R.string.rpl_gfx_d_loader_no, loader.displayName))
        }

        val mc = info?.minecraftVersion
        checks += when {
            mc == null -> KzCheck(R.string.rpl_gfx_check_mc, KzCompat.NOT_TESTED, context.getString(R.string.rpl_gfx_d_missing))
            mc in GGTU_GAME_VERSIONS -> KzCheck(R.string.rpl_gfx_check_mc, KzCompat.COMPATIBLE, context.getString(R.string.rpl_gfx_d_mc_ok, mc))
            else -> KzCheck(R.string.rpl_gfx_check_mc, KzCompat.INCOMPATIBLE, context.getString(R.string.rpl_gfx_d_mc_no, mc))
        }

        checks += requirement(context, R.string.rpl_gfx_check_fabric_api, mods, "fabric-api")
        checks += requirement(context, R.string.rpl_gfx_check_sodium, mods, "sodium")
        checks += requirement(context, R.string.rpl_gfx_check_iris, mods, "iris")

        val ggtu = mods["ggtu"]
        checks += KzCheck(
            R.string.rpl_gfx_check_ggtu,
            KzCompat.NOT_TESTED,
            if (ggtu != null) context.getString(R.string.rpl_gfx_d_ggtu_yes, ggtu) else context.getString(R.string.rpl_gfx_d_ggtu_no)
        )
        checks += KzCheck(R.string.rpl_gfx_check_gpu, KzCompat.NOT_TESTED, context.getString(R.string.rpl_gfx_d_gpu))
        checks += KzCheck(R.string.rpl_gfx_check_ram, KzCompat.NOT_TESTED, context.getString(R.string.rpl_gfx_d_ram, totalRamGb(context)))
        checks += KzCheck(R.string.rpl_gfx_check_java, KzCompat.NOT_TESTED, context.getString(R.string.rpl_gfx_d_java))
        checks += KzCheck(R.string.rpl_gfx_check_android, KzCompat.NOT_TESTED, context.getString(R.string.rpl_gfx_d_android))

        val overall = when {
            checks.any { it.status == KzCompat.INCOMPATIBLE } -> KzCompat.INCOMPATIBLE
            checks.any { it.status == KzCompat.PARTIAL || it.status == KzCompat.NOT_TESTED } -> KzCompat.PARTIAL
            else -> KzCompat.COMPATIBLE
        }
        return KzCompatReport(checks, overall)
    }

    /** Requisito de mod: ausente é PARTIAL; presente ainda é NOT_TESTED (presença não prova compatibilidade). */
    private fun requirement(context: Context, label: Int, mods: Map<String, String>, id: String): KzCheck {
        val found = mods[id]
        return if (found != null) {
            KzCheck(label, KzCompat.NOT_TESTED, context.getString(R.string.rpl_gfx_d_found, found))
        } else {
            KzCheck(label, KzCompat.PARTIAL, context.getString(R.string.rpl_gfx_d_missing))
        }
    }

    private fun totalRamGb(context: Context): String {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return String.format(Locale.US, "%.1f", mi.totalMem / 1_073_741_824.0)
    }
}
