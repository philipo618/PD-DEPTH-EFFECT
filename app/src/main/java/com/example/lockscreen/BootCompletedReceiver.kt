package com.example.lockscreen

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.PDDepthApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Restarts [LockScreenService] after device reboot strictly when the user has
 * enabled PD Depth Effect in Lock Screen Activation settings.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != QUICKBOOT_ACTION) return

        val app = context.applicationContext as? PDDepthApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cfg = app.container.preferencesRepository.configFlow.first()
                if (cfg.lockScreenEnabled) {
                    LockScreenService.start(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val QUICKBOOT_ACTION = "android.intent.action.QUICKBOOT_POWERON"
    }
}
