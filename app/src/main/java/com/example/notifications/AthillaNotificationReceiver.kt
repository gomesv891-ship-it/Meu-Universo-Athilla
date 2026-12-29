package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppSettingsStore
import com.example.data.local.NotificationCategory

class AthillaNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val settingsStore = AppSettingsStore(context)
        val settings = settingsStore.current()
        if (!settings.notificationsEnabled) return

        val category = NotificationCategory.fromKey(
            intent.getStringExtra(AthillaNotificationManager.EXTRA_CATEGORY)
        )
        if (!settings.isCategoryEnabled(category)) return

        val title = intent.getStringExtra(AthillaNotificationManager.EXTRA_TITLE)
            ?: "Athilla • Meu pequeno universo"
        val body = intent.getStringExtra(AthillaNotificationManager.EXTRA_BODY)
            ?: "Você tem um lembrete importante do Athilla."
        val notificationId = intent.getIntExtra(
            AthillaNotificationManager.EXTRA_NOTIFICATION_ID,
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        )

        AthillaNotificationManager.postNotificationNow(
            context = context,
            category = category,
            title = title,
            body = body,
            notificationId = notificationId,
            settings = settings
        )

        val isDailyMed = intent.getBooleanExtra(
            AthillaNotificationManager.EXTRA_IS_DAILY_MEDICATION,
            false
        )
        if (isDailyMed) {
            val hour = intent.getIntExtra(AthillaNotificationManager.EXTRA_MED_HOUR, 8)
            val minute = intent.getIntExtra(AthillaNotificationManager.EXTRA_MED_MINUTE, 0)
            AthillaNotificationManager.scheduleNextDailyMedicationOccurrence(
                context = context,
                requestCode = notificationId,
                title = title,
                body = body,
                hour = hour,
                minute = minute
            )
        }
    }
}
