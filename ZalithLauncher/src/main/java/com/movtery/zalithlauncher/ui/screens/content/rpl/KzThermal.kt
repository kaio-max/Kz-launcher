package com.movtery.zalithlauncher.ui.screens.content.rpl

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import com.movtery.zalithlauncher.R
import java.util.Locale

/** Leitura real do aparelho: temperatura da bateria e estado térmico que o próprio Android informa. Não muda nada. */
object KzThermal {
    data class Reading(val battery: String, val status: String, val rest: Boolean)

    fun read(context: Context): Reading {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val battery = if (tenths == Int.MIN_VALUE) {
            context.getString(R.string.rpl_therm_unknown)
        } else {
            context.getString(R.string.rpl_therm_batt, String.format(Locale.US, "%.1f", tenths / 10.0))
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            val label = context.getString(R.string.rpl_therm_s_unknown)
            return Reading(battery, context.getString(R.string.rpl_therm_status, label), false)
        }

        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val level = pm.currentThermalStatus
        val labelRes = when (level) {
            PowerManager.THERMAL_STATUS_NONE -> R.string.rpl_therm_s_none
            PowerManager.THERMAL_STATUS_LIGHT -> R.string.rpl_therm_s_light
            PowerManager.THERMAL_STATUS_MODERATE -> R.string.rpl_therm_s_moderate
            PowerManager.THERMAL_STATUS_SEVERE -> R.string.rpl_therm_s_severe
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> R.string.rpl_therm_s_critical
            else -> R.string.rpl_therm_s_unknown
        }
        val status = context.getString(R.string.rpl_therm_status, context.getString(labelRes))
        return Reading(battery, status, level >= PowerManager.THERMAL_STATUS_SEVERE)
    }
}
