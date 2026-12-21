package com.movtery.zalithlauncher.ui.screens.content.rpl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.game.version.installed.VersionsManager

/** KZ Graphics Engine, etapa 1: relatório de compatibilidade só de leitura. */
@Composable
fun KzGraphicsEngineScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val versions by VersionsManager.versions.collectAsState()
    val current by VersionsManager.currentVersion.collectAsState()
    var selectedName by remember { mutableStateOf<String?>(null) }
    val selected: Version? = versions.firstOrNull { it.getVersionName() == selectedName }
        ?: current
        ?: versions.firstOrNull()

    val report = remember(selected?.getVersionName()) { selected?.let { KzGraphicsCompat.check(context, it) } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(stringResource(R.string.rpl_gfx_title), fontWeight = FontWeight.Bold, fontSize = 22.sp)
        }
        item {
            Text(stringResource(R.string.rpl_gfx_note), fontSize = 13.sp, color = Color.Gray)
        }
        item { ThermalCard() }
        if (versions.isEmpty()) {
            item { Text(stringResource(R.string.rpl_gfx_none)) }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(versions, key = { it.getVersionName() }) { v ->
                        FilterChip(
                            selected = v == selected,
                            onClick = { selectedName = v.getVersionName() },
                            label = { Text(v.getVersionName()) }
                        )
                    }
                }
            }
        }
        report?.let { r ->
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.rpl_gfx_overall), fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(statusRes(r.overall)),
                        color = statusColor(r.overall),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            items(r.checks) { c ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(c.label), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(statusRes(c.status)), color = statusColor(c.status))
                    }
                    Text(c.detail, fontSize = 13.sp, color = Color.Gray)
                }
            }
        }
    }
}

private fun statusRes(s: KzCompat): Int = when (s) {
    KzCompat.COMPATIBLE -> R.string.rpl_gfx_st_ok
    KzCompat.PARTIAL -> R.string.rpl_gfx_st_partial
    KzCompat.INCOMPATIBLE -> R.string.rpl_gfx_st_no
    KzCompat.NOT_TESTED -> R.string.rpl_gfx_st_nt
}

private fun statusColor(s: KzCompat): Color = when (s) {
    KzCompat.COMPATIBLE -> Color(0xFF3BD67A)
    KzCompat.PARTIAL -> Color(0xFFFFB347)
    KzCompat.INCOMPATIBLE -> Color(0xFFFF4D6A)
    KzCompat.NOT_TESTED -> Color(0xFF9AA0A6)
}

@Composable
private fun ThermalCard() {
    val context = LocalContext.current
    val reading = remember { KzThermal.read(context) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(stringResource(R.string.rpl_therm_title), fontWeight = FontWeight.SemiBold)
        Text(reading.battery, fontSize = 13.sp, color = Color.Gray)
        Text(reading.status, fontSize = 13.sp, color = Color.Gray)
        if (reading.rest) {
            Text(stringResource(R.string.rpl_therm_rest), fontSize = 13.sp, color = Color(0xFFFFB347))
        }
    }
}
