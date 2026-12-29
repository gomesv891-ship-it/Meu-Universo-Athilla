package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.AppSettingsStore
import com.example.data.local.AthillaDatabase
import com.example.data.local.DiaryCategory
import com.example.data.local.NotificationCategory
import com.example.data.local.NotificationSoundOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.abs

data class NotificationScheduleStatus(
    val scheduledCount: Int = 0,
    val permissionGranted: Boolean = true,
    val notificationsEnabledInSystem: Boolean = true,
    val errorMessage: String? = null
)

object AthillaNotificationManager {

    private const val TAG = "AthillaNotifications"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CATEGORY = "extra_category"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_IS_DAILY_MEDICATION = "extra_is_daily_medication"
    const val EXTRA_MED_HOUR = "extra_med_hour"
    const val EXTRA_MED_MINUTE = "extra_med_minute"

    private var previewPlayer: MediaPlayer? = null

    fun hasRuntimePermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun areSystemNotificationsEnabled(context: Context): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun canPostNotifications(context: Context): Boolean {
        return hasRuntimePermission(context) && areSystemNotificationsEnabled(context)
    }

    fun soundUriFor(context: Context, option: NotificationSoundOption): Uri? {
        val pkg = context.packageName
        return when (option) {
            NotificationSoundOption.SININHO -> Uri.parse("android.resource://$pkg/${R.raw.sound_sininho}")
            NotificationSoundOption.ESTRELINHA -> Uri.parse("android.resource://$pkg/${R.raw.sound_estrelinha}")
            NotificationSoundOption.CAIXINHA -> Uri.parse("android.resource://$pkg/${R.raw.sound_caixinha}")
            NotificationSoundOption.CLASSICO -> Uri.parse("android.resource://$pkg/${R.raw.sound_classico}")
            NotificationSoundOption.DEFAULT -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            NotificationSoundOption.SILENT -> null
        }
    }

    fun stopSoundPreview() {
        runCatching {
            previewPlayer?.stop()
            previewPlayer?.release()
        }
        previewPlayer = null
    }

    fun previewSound(context: Context, option: NotificationSoundOption): Boolean {
        stopSoundPreview()
        if (option == NotificationSoundOption.SILENT) return true
        val uri = soundUriFor(context, option) ?: return false
        return runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context.applicationContext, uri)
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (previewPlayer === mp) previewPlayer = null
                }
                setOnErrorListener { mp, _, _ ->
                    runCatching { mp.release() }
                    if (previewPlayer === mp) previewPlayer = null
                    true
                }
                prepare()
                start()
            }
            previewPlayer = player
            true
        }.onFailure {
            Log.w(TAG, "Falha ao pré-visualizar som ${option.id}: ${it.message}")
        }.getOrDefault(false)
    }

    fun channelIdFor(
        category: NotificationCategory,
        sound: NotificationSoundOption,
        vibrationEnabled: Boolean
    ): String {
        val vibFlag = if (vibrationEnabled) "1" else "0"
        return "athilla_${category.key}_${sound.id}_v$vibFlag"
    }

    /**
     * Ensures a NotificationChannel exists with the exact chosen sound and vibration.
     * Because Android locks channel sound/vibration after initial creation, we version channel IDs
     * per (category, sound, vibration) and prune outdated channels for the same category.
     */
    fun ensureChannel(
        context: Context,
        category: NotificationCategory,
        settings: AppSettings
    ): String {
        val sound = settings.soundFor(category)
        val vib = settings.vibrationEnabled
        val channelId = channelIdFor(category, sound, vib)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm != null) {
                val prefix = "athilla_${category.key}_"
                nm.notificationChannels
                    .filter { it.id.startsWith(prefix) && it.id != channelId }
                    .forEach { oldChannel ->
                        runCatching { nm.deleteNotificationChannel(oldChannel.id) }
                    }

                if (nm.getNotificationChannel(channelId) == null) {
                    val importance = if (sound == NotificationSoundOption.SILENT && !vib) {
                        NotificationManager.IMPORTANCE_LOW
                    } else {
                        NotificationManager.IMPORTANCE_HIGH
                    }
                    val channel = NotificationChannel(
                        channelId,
                        "Athilla • ${category.title}",
                        importance
                    ).apply {
                        description = category.description
                        enableVibration(vib)
                        if (vib) {
                            vibrationPattern = longArrayOf(0L, 180L, 120L, 180L)
                        }
                        val soundUri = soundUriFor(context, sound)
                        if (soundUri != null) {
                            val audioAttrs = AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                            setSound(soundUri, audioAttrs)
                        } else {
                            setSound(null, null)
                        }
                    }
                    nm.createNotificationChannel(channel)
                }
            }
        }
        return channelId
    }

    fun postNotificationNow(
        context: Context,
        category: NotificationCategory,
        title: String,
        body: String,
        notificationId: Int,
        settings: AppSettings
    ): Result<Unit> {
        if (!canPostNotifications(context)) {
            return Result.failure(
                IllegalStateException("Permissão de notificações não concedida no aparelho.")
            )
        }
        return runCatching {
            val channelId = ensureChannel(context, category, settings)
            val sound = settings.soundFor(category)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_CATEGORY, category.key)
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val builder = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .setPriority(
                    if (sound == NotificationSoundOption.SILENT && !settings.vibrationEnabled) {
                        NotificationCompat.PRIORITY_LOW
                    } else {
                        NotificationCompat.PRIORITY_HIGH
                    }
                )

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                val soundUri = soundUriFor(context, sound)
                if (soundUri != null) {
                    builder.setSound(soundUri)
                } else {
                    builder.setSilent(true)
                }
                if (settings.vibrationEnabled) {
                    builder.setVibrate(longArrayOf(0L, 180L, 120L, 180L))
                }
            }

            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    fun sendTestNotification(
        context: Context,
        settings: AppSettings,
        category: NotificationCategory,
        babyName: String
    ): Result<Unit> {
        val safeName = babyName.ifBlank { "Athilla" }
        val (title, body) = when (category) {
            NotificationCategory.VACCINES ->
                "Vacinas • $safeName" to "Está chegando a hora da próxima vacina do $safeName!"
            NotificationCategory.AGENDA ->
                "Agenda • $safeName" to "Você tem um compromisso com $safeName amanhã às 14h."
            NotificationCategory.MEDICATIONS ->
                "Medicamentos • $safeName" to "Horário de medicamento cadastrado para $safeName."
            NotificationCategory.SPECIAL_DATES ->
                "Datas especiais • $safeName" to "Amanhã é um dia especial: mais um mês de $safeName!"
        }
        val testId = 90_000 + category.ordinal
        return postNotificationNow(context, category, title, body, testId, settings)
    }

    /**
     * Reconciles all locally scheduled OS alarms against the current Room database and AppSettings.
     * Cancels stale alarms first so edits/deletions never leave orphan or duplicate notifications.
     */
    suspend fun rescheduleAll(
        context: Context,
        db: AthillaDatabase,
        settingsStore: AppSettingsStore
    ): NotificationScheduleStatus = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val settings = settingsStore.current()
        val alarmManager = appContext.getSystemService(AlarmManager::class.java)
            ?: return@withContext NotificationScheduleStatus(
                scheduledCount = 0,
                permissionGranted = hasRuntimePermission(appContext),
                notificationsEnabledInSystem = areSystemNotificationsEnabled(appContext),
                errorMessage = "Serviço de alarmes indisponível neste dispositivo."
            )

        // 1. Cancel all previously scheduled alarms cleanly
        val previousCodes = settingsStore.getScheduledRequestCodes()
        previousCodes.forEach { code ->
            cancelAlarmByCode(appContext, alarmManager, code)
        }

        val permGranted = hasRuntimePermission(appContext)
        val systemEnabled = areSystemNotificationsEnabled(appContext)

        if (!settings.notificationsEnabled) {
            settingsStore.saveScheduledRequestCodes(emptySet())
            return@withContext NotificationScheduleStatus(
                scheduledCount = 0,
                permissionGranted = permGranted,
                notificationsEnabledInSystem = systemEnabled
            )
        }

        // Pre-create channels for enabled categories
        NotificationCategory.entries.forEach { cat ->
            if (settings.isCategoryEnabled(cat)) {
                ensureChannel(appContext, cat, settings)
            }
        }

        val profile = db.babyProfileDao().getProfileOnce()
        val babyName = profile?.name?.ifBlank { "Athilla" } ?: "Athilla"
        val now = System.currentTimeMillis()
        val newCodes = mutableSetOf<Int>()
        var errorMsg: String? = null

        fun scheduleItem(
            requestCode: Int,
            triggerAtMillis: Long,
            category: NotificationCategory,
            title: String,
            body: String,
            isDailyMedication: Boolean = false,
            medHour: Int = 8,
            medMinute: Int = 0
        ) {
            if (triggerAtMillis <= now + 5_000L) return
            val intent = Intent(appContext, AthillaNotificationReceiver::class.java).apply {
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_BODY, body)
                putExtra(EXTRA_CATEGORY, category.key)
                putExtra(EXTRA_NOTIFICATION_ID, requestCode)
                putExtra(EXTRA_IS_DAILY_MEDICATION, isDailyMedication)
                putExtra(EXTRA_MED_HOUR, medHour)
                putExtra(EXTRA_MED_MINUTE, medMinute)
            }
            val pi = PendingIntent.getBroadcast(
                appContext,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            runCatching {
                scheduleWithPolicySafeAlarm(alarmManager, triggerAtMillis, pi)
                newCodes.add(requestCode)
            }.onFailure { err ->
                Log.w(TAG, "Falha ao agendar notificação $requestCode: ${err.message}")
                errorMsg = "Alguns lembretes não puderam ser agendados pelo sistema."
            }
        }

        // 2. Vacinas (próximas doses não aplicadas)
        if (settings.isCategoryEnabled(NotificationCategory.VACCINES)) {
            val vaccines = db.vaccineDao().getAllOnce().filter { !it.applied }
            vaccines.forEach { vaccine ->
                val onDayMillis = atPreferredTime(vaccine.scheduledDateMillis, settings.reminderHour, settings.reminderMinute)
                val baseCode = 10_000 + (abs(vaccine.id.toInt()) % 4_000) * 2
                val detail = if (vaccine.dose.isNotBlank()) "${vaccine.name} (${vaccine.dose})" else vaccine.name
                if (settings.leadTimeDays > 0) {
                    val leadMillis = subtractDays(onDayMillis, settings.leadTimeDays)
                    scheduleItem(
                        requestCode = baseCode,
                        triggerAtMillis = leadMillis,
                        category = NotificationCategory.VACCINES,
                        title = "Vacina do $babyName",
                        body = "Está chegando a hora da próxima vacina do $babyName! $detail."
                    )
                }
                scheduleItem(
                    requestCode = baseCode + 1,
                    triggerAtMillis = onDayMillis,
                    category = NotificationCategory.VACCINES,
                    title = "Dia de vacina • $babyName",
                    body = "Está chegando a hora da próxima vacina do $babyName! Hoje: $detail."
                )
            }
        }

        // 3. Agenda (consultas e compromissos não concluídos)
        if (settings.isCategoryEnabled(NotificationCategory.AGENDA)) {
            val events = db.agendaDao().getAllOnce().filter { !it.completed && it.dateTimeMillis > now }
            events.forEach { event ->
                val baseCode = 20_000 + (abs(event.id.toInt()) % 4_000) * 2
                val cal = Calendar.getInstance().apply { timeInMillis = event.dateTimeMillis }
                val hh = cal.get(Calendar.HOUR_OF_DAY)
                val mm = cal.get(Calendar.MINUTE)
                val timeLabel = if (mm == 0) "${hh}h" else "%dh%02d".format(hh, mm)

                if (settings.leadTimeDays > 0) {
                    val leadMillis = subtractDays(
                        atPreferredTime(event.dateTimeMillis, settings.reminderHour, settings.reminderMinute),
                        settings.leadTimeDays
                    )
                    val whenLabel = if (settings.leadTimeDays == 1) "amanhã" else "em ${settings.leadTimeDays} dias"
                    scheduleItem(
                        requestCode = baseCode,
                        triggerAtMillis = leadMillis,
                        category = NotificationCategory.AGENDA,
                        title = "Agenda • $babyName",
                        body = "Você tem um compromisso com $babyName $whenLabel às $timeLabel: ${event.title}."
                    )
                }

                // 1 hour prior on the day of the appointment
                val oneHourBefore = event.dateTimeMillis - 60 * 60 * 1000L
                val sameDayTrigger = if (oneHourBefore > now + 5_000L) oneHourBefore else event.dateTimeMillis
                scheduleItem(
                    requestCode = baseCode + 1,
                    triggerAtMillis = sameDayTrigger,
                    category = NotificationCategory.AGENDA,
                    title = "Compromisso hoje • $babyName",
                    body = "Você tem um compromisso com $babyName hoje às $timeLabel: ${event.title}."
                )
            }
        }

        // 4. Medicamentos (somente horários cadastrados pelos responsáveis — nunca sugere doses)
        if (settings.isCategoryEnabled(NotificationCategory.MEDICATIONS)) {
            val reminders = db.medicationReminderDao().getAllOnce().filter { it.enabled }
            reminders.forEach { med ->
                val nextTrigger = nextOccurrenceOfTime(med.hour, med.minute, now)
                val reqCode = 30_000 + (abs(med.id.toInt()) % 9_000)
                scheduleItem(
                    requestCode = reqCode,
                    triggerAtMillis = nextTrigger,
                    category = NotificationCategory.MEDICATIONS,
                    title = "Medicamento • $babyName",
                    body = "Horário de medicamento cadastrado para $babyName: ${med.name}.",
                    isDailyMedication = true,
                    medHour = med.hour,
                    medMinute = med.minute
                )
            }
        }

        // 5. Datas especiais (mesversários + entradas de Datas Especiais no Meu Diário)
        if (settings.isCategoryEnabled(NotificationCategory.SPECIAL_DATES)) {
            val birthMillis = profile?.birthDateMillis
            if (birthMillis != null) {
                for (monthNumber in 1..24) {
                    val annivCal = Calendar.getInstance().apply {
                        timeInMillis = birthMillis
                        add(Calendar.MONTH, monthNumber)
                        set(Calendar.HOUR_OF_DAY, settings.reminderHour)
                        set(Calendar.MINUTE, settings.reminderMinute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val annivMillis = annivCal.timeInMillis
                    if (annivMillis > now + 5_000L) {
                        val eveMillis = subtractDays(annivMillis, 1)
                        val baseCode = 40_000 + monthNumber * 2
                        scheduleItem(
                            requestCode = baseCode,
                            triggerAtMillis = eveMillis,
                            category = NotificationCategory.SPECIAL_DATES,
                            title = "Data especial • $babyName",
                            body = "Amanhã é um dia especial: mais um mês de $babyName!"
                        )
                        val monthText = if (monthNumber == 1) "1 mês" else "$monthNumber meses"
                        scheduleItem(
                            requestCode = baseCode + 1,
                            triggerAtMillis = annivMillis,
                            category = NotificationCategory.SPECIAL_DATES,
                            title = "Parabéns, $babyName! ♡",
                            body = "Hoje é um dia especial: $babyName completa $monthText!"
                        )
                    }
                }
            }

            val specialEntries = db.diaryDao().getAllOnce()
                .filter { it.category == DiaryCategory.DATAS_ESPECIAIS && it.dateMillis > now }
            specialEntries.forEach { entry ->
                val dayMillis = atPreferredTime(entry.dateMillis, settings.reminderHour, settings.reminderMinute)
                val baseCode = 45_000 + (abs(entry.id.toInt()) % 4_000) * 2
                if (settings.leadTimeDays > 0) {
                    scheduleItem(
                        requestCode = baseCode,
                        triggerAtMillis = subtractDays(dayMillis, settings.leadTimeDays),
                        category = NotificationCategory.SPECIAL_DATES,
                        title = "Data especial chegando • $babyName",
                        body = "Lembrete do Meu Diário: ${entry.title}."
                    )
                }
                scheduleItem(
                    requestCode = baseCode + 1,
                    triggerAtMillis = dayMillis,
                    category = NotificationCategory.SPECIAL_DATES,
                    title = "Dia especial • $babyName",
                    body = "Hoje é uma data especial cadastrada no Meu Diário: ${entry.title}."
                )
            }
        }

        settingsStore.saveScheduledRequestCodes(newCodes)

        NotificationScheduleStatus(
            scheduledCount = newCodes.size,
            permissionGranted = permGranted,
            notificationsEnabledInSystem = systemEnabled,
            errorMessage = errorMsg
        )
    }

    fun scheduleNextDailyMedicationOccurrence(
        context: Context,
        requestCode: Int,
        title: String,
        body: String,
        hour: Int,
        minute: Int
    ) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val nextTrigger = nextOccurrenceOfTime(hour, minute, System.currentTimeMillis() + 60_000L)
        val intent = Intent(appContext, AthillaNotificationReceiver::class.java).apply {
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_CATEGORY, NotificationCategory.MEDICATIONS.key)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_IS_DAILY_MEDICATION, true)
            putExtra(EXTRA_MED_HOUR, hour)
            putExtra(EXTRA_MED_MINUTE, minute)
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            scheduleWithPolicySafeAlarm(alarmManager, nextTrigger, pi)
        }
    }

    private fun scheduleWithPolicySafeAlarm(
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun cancelAlarmByCode(
        context: Context,
        alarmManager: AlarmManager,
        requestCode: Int
    ) {
        val intent = Intent(context, AthillaNotificationReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    private fun atPreferredTime(dateMillis: Long, hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun subtractDays(millis: Long, days: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            add(Calendar.DAY_OF_YEAR, -days)
        }
        return cal.timeInMillis
    }

    private fun nextOccurrenceOfTime(hour: Int, minute: Int, fromMillis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = fromMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= fromMillis + 5_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}
