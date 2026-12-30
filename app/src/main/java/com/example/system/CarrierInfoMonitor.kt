package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

data class CarrierSimInfo(
    val slotIndex: Int, // 0 = SIM 1, 1 = SIM 2
    val carrierName: String,
    val signalLevel: Int = 3, // 0..4 safe visual indicator
)

data class CarrierStatus(
    val sims: List<CarrierSimInfo> = emptyList(),
    val hasPhonePermission: Boolean = false,
) {
    val isEmpty: Boolean get() = sims.isEmpty()
    val isDualSim: Boolean get() = sims.size >= 2
    val displayText: String
        get() = sims.joinToString(" | ") { it.carrierName }
}

/**
 * Reads genuine mobile carrier names (never hardcoded, never reads phone numbers).
 *
 * - With optional READ_PHONE_STATE: reads single or dual SIM carrier names via [SubscriptionManager].
 * - Without READ_PHONE_STATE: gracefully falls back to [TelephonyManager.getNetworkOperatorName]
 *   which requires zero permissions on Android 10+.
 */
object CarrierInfoMonitor {

    fun hasReadPhoneStatePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun readCurrent(context: Context): CarrierStatus {
        val granted = hasReadPhoneStatePermission(context)
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

        if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            val sm = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
            val active = runCatching { sm?.activeSubscriptionInfoList }.getOrNull().orEmpty()
            val sims = active
                .sortedBy { it.simSlotIndex }
                .mapNotNull { info ->
                    val name = info.carrierName?.toString()?.trim()
                        ?.ifBlank { info.displayName?.toString()?.trim().orEmpty() }
                        .orEmpty()
                    if (name.isBlank() || name.equals("No service", ignoreCase = true)) {
                        null
                    } else {
                        CarrierSimInfo(
                            slotIndex = info.simSlotIndex.coerceIn(0, 1),
                            carrierName = cleanCarrierLabel(name),
                            signalLevel = readSignalLevel(tm),
                        )
                    }
                }
                .take(2)
            if (sims.isNotEmpty()) {
                return CarrierStatus(sims = sims, hasPhonePermission = true)
            }
        }

        // Permission-free fallback for single active network operator name
        val fallbackName = runCatching {
            tm?.networkOperatorName?.trim().orEmpty()
                .ifBlank { tm?.simOperatorName?.trim().orEmpty() }
        }.getOrDefault("")

        return if (fallbackName.isNotBlank()) {
            CarrierStatus(
                sims = listOf(
                    CarrierSimInfo(
                        slotIndex = 0,
                        carrierName = cleanCarrierLabel(fallbackName),
                        signalLevel = readSignalLevel(tm),
                    )
                ),
                hasPhonePermission = granted,
            )
        } else {
            CarrierStatus(sims = emptyList(), hasPhonePermission = granted)
        }
    }

    fun cleanCarrierLabel(raw: String): String {
        val trimmed = raw.trim().replace(Regex("\\s+"), " ")
        return if (trimmed.length > 18) trimmed.take(18).trim() else trimmed
    }

    private fun readSignalLevel(tm: TelephonyManager?): Int {
        if (tm == null) return 3
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { tm.signalStrength?.level ?: 3 }.getOrDefault(3).coerceIn(0, 4)
        } else {
            3
        }
    }
}

@Composable
fun rememberCarrierStatus(): CarrierStatus {
    val context = LocalContext.current
    var status by remember { mutableStateOf(CarrierInfoMonitor.readCurrent(context)) }

    DisposableEffect(context) {
        status = CarrierInfoMonitor.readCurrent(context)
        val sm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1 &&
            CarrierInfoMonitor.hasReadPhoneStatePermission(context)
        ) {
            context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
        } else {
            null
        }
        val listener = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1 && sm != null) {
            object : SubscriptionManager.OnSubscriptionsChangedListener() {
                override fun onSubscriptionsChanged() {
                    status = CarrierInfoMonitor.readCurrent(context)
                }
            }
        } else {
            null
        }
        if (listener != null && sm != null) {
            runCatching { sm.addOnSubscriptionsChangedListener(listener) }
        }
        onDispose {
            if (listener != null && sm != null) {
                runCatching { sm.removeOnSubscriptionsChangedListener(listener) }
            }
        }
    }
    return status
}
