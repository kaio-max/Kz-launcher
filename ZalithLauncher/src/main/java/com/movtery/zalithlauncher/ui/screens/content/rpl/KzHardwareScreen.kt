package com.movtery.zalithlauncher.ui.screens.content.rpl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R

/** Monitor do aparelho + recomendações por regras simples + avisos. Tudo lido do próprio aparelho. */
@Composable
fun KzHardwareScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val snapshot = remember(refresh) { KzHardware.read(context) }
    val advice = remember(snapshot) { KzHardware.advice(snapshot) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.rpl_hw_section_hw), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    Text(stringResource(R.string.rpl_hw_ram, snapshot.ramAvailMb, snapshot.ramTotalMb), fontSize = 14.sp)
                    Text(stringResource(R.string.rpl_hw_cores, snapshot.cores), fontSize = 14.sp)
                    val freq = snapshot.maxFreqMhz?.toString() ?: stringResource(R.string.rpl_hw_unknown)
                    Text(stringResource(R.string.rpl_hw_freq, freq), fontSize = 14.sp)
                    Text(stringResource(R.string.rpl_hw_heap, snapshot.heapMaxMb), fontSize = 14.sp)
                    Text(snapshot.thermal.battery, fontSize = 14.sp)
                    Text(snapshot.thermal.status, fontSize = 14.sp)
                    Button(onClick = { refresh++ }) { Text(stringResource(R.string.rpl_hw_refresh)) }
                }
            }
        }
        item {
            Text(stringResource(R.string.rpl_hw_section_advice), fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        }
        items(advice) { a ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(adviceRes(a)),
                    modifier = Modifier.padding(16.dp),
                    fontSize = 14.sp
                )
            }
        }
        item {
            Text(stringResource(R.string.rpl_hw_note), fontSize = 12.sp)
        }
    }
}

private fun adviceRes(a: KzHardware.Advice): Int = when (a) {
    KzHardware.Advice.LOW_TOTAL_RAM -> R.string.rpl_hw_adv_ram_total
    KzHardware.Advice.LOW_AVAILABLE_RAM -> R.string.rpl_hw_adv_ram_free
    KzHardware.Advice.LOW_HEAP -> R.string.rpl_hw_adv_heap
    KzHardware.Advice.HOT -> R.string.rpl_hw_adv_hot
    KzHardware.Advice.ALL_GOOD -> R.string.rpl_hw_adv_ok
}
