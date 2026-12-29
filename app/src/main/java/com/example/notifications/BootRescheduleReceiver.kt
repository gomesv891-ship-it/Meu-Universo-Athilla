package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppSettingsStore
import com.example.data.local.AthillaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootRescheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AthillaDatabase.getInstance(context.applicationContext)
                val settingsStore = AppSettingsStore(context.applicationContext)
                AthillaNotificationManager.rescheduleAll(
                    context = context.applicationContext,
                    db = db,
                    settingsStore = settingsStore
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
