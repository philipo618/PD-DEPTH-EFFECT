package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

data class BatteryStatus(
    val percent: Int = -1,
    val isCharging: Boolean = false,
    val isFull: Boolean = false,
    val chargeSourceLabel: String = "",
) {
    val isValid: Boolean get() = percent in 0..100
}

/**
 * Reads genuine Android battery percentage and charging status from ACTION_BATTERY_CHANGED.
 * Requires zero permissions.
 */
object BatteryStatusMonitor {

    fun parseIntent(intent: Intent?): BatteryStatus {
        if (intent == null) return BatteryStatus()
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else -1
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || isFull
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val source = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> ""
        }
        return BatteryStatus(
            percent = percent,
            isCharging = isCharging,
            isFull = isFull,
            chargeSourceLabel = source,
        )
    }

    fun readCurrent(context: Context): BatteryStatus {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        return parseIntent(intent)
    }
}

@Composable
fun rememberBatteryStatus(): BatteryStatus {
    val context = LocalContext.current
    var status by remember { mutableStateOf(BatteryStatusMonitor.readCurrent(context)) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                status = BatteryStatusMonitor.parseIntent(intent)
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initial = runCatching { context.registerReceiver(receiver, filter) }.getOrNull()
        if (initial != null) {
            status = BatteryStatusMonitor.parseIntent(initial)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return status
}
