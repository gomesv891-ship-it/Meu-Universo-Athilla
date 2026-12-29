package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

data class NotificationScheduleStatus(
    val scheduledCount: Int = 0,
    val permissionGranted: Boolean = true,
    val notificationsEnabledInSystem: Boolean = true,
    val errorMessage: String? = null
)

data class SoundPreviewResult(
    val started: Boolean,
    val option: NotificationSoundOption,
    val isSilent: Boolean = false,
    val deviceVolumeZero: Boolean = false,
    val message: String
)

object AthillaNotificationManager {

    private const val TAG = "AthillaNotifications"
    // Revision suffix ensures devices upgrade past previously cached NotificationChannels
    private const val CHANNEL_REVISION = "r2"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_CATEGORY = "extra_category"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_IS_DAILY_MEDICATION = "extra_is_daily_medication"
    const val EXTRA_MED_HOUR = "extra_med_hour"
    const val EXTRA_MED_MINUTE = "extra_med_minute"

    private var previewPlayer: MediaPlayer? = null
    private var previewRingtone: Ringtone? = null
    private val testNotificationCounter = AtomicInteger(1)

    private val _playingSound = MutableStateFlow<NotificationSoundOption?>(null)
    val playingSound: StateFlow<NotificationSoundOption?> = _playingSound.asStateFlow()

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

    fun rawResIdFor(option: NotificationSoundOption): Int? = when (option) {
        NotificationSoundOption.SININHO -> R.raw.sound_sininho
        NotificationSoundOption.ESTRELINHA -> R.raw.sound_estrelinha
        NotificationSoundOption.CAIXINHA -> R.raw.sound_caixinha
        NotificationSoundOption.CLASSICO -> R.raw.sound_classico
        NotificationSoundOption.DEFAULT, NotificationSoundOption.SILENT -> null
    }

    fun soundUriFor(context: Context, option: NotificationSoundOption): Uri? {
        val rawId = rawResIdFor(option)
        if (rawId != null) {
            return Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/$rawId")
        }
        return when (option) {
            NotificationSoundOption.DEFAULT -> {
                runCatching {
                    RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
                }.getOrNull() ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
            NotificationSoundOption.SILENT -> null
            else -> null
        }
    }

    fun stopSoundPreview() {
        runCatching {
            previewPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        previewPlayer = null
        runCatching {
            previewRingtone?.stop()
        }
        previewRingtone = null
        _playingSound.value = null
    }

    fun previewSound(context: Context, option: NotificationSoundOption): SoundPreviewResult {
        val appContext = context.applicationContext
        val wasPlayingSame = _playingSound.value == option
        stopSoundPreview()

        if (wasPlayingSame) {
            return SoundPreviewResult(
                started = false,
                option = option,
                message = "Reprodução interrompida."
            )
        }

        if (option == NotificationSoundOption.SILENT) {
            return SoundPreviewResult(
                started = true,
                option = option,
                isSilent = true,
                message = "Sem som selecionado — os lembretes serão silenciosos."
            )
        }

        val audioManager = appContext.getSystemService(AudioManager::class.java)
        val mediaVolZero = audioManager != null &&
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0

        val rawId = rawResIdFor(option)
        val previewAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        // 1. Primary path: MediaPlayer via raw resource FD (for bundled chimes) or system URI (for DEFAULT)
        val playerResult = runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(previewAttrs)
                if (rawId != null) {
                    val afd = runCatching { appContext.resources.openRawResourceFd(rawId) }.getOrNull()
                    if (afd != null) {
                        try {
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        } finally {
                            afd.close()
                        }
                    } else {
                        val cacheFile = java.io.File(appContext.cacheDir, "athilla_preview_${option.id}.wav")
                        if (!cacheFile.exists() || cacheFile.length() == 0L) {
                            appContext.resources.openRawResource(rawId).use { input ->
                                cacheFile.outputStream().use { output -> input.copyTo(output) }
                            }
                        }
                        setDataSource(cacheFile.absolutePath)
                    }
                } else {
                    val uri = soundUriFor(appContext, option)
                        ?: error("Som padrão do aparelho indisponível.")
                    setDataSource(appContext, uri)
                }
                setVolume(1.0f, 1.0f)
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (previewPlayer === mp) {
                        previewPlayer = null
                        _playingSound.value = null
                    }
                }
                setOnErrorListener { mp, what, extra ->
                    Log.e(TAG, "Erro MediaPlayer (${option.id}): what=$what extra=$extra")
                    runCatching { mp.release() }
                    if (previewPlayer === mp) {
                        previewPlayer = null
                        _playingSound.value = null
                    }
                    true
                }
                prepare()
                start()
            }
            previewPlayer = player
            _playingSound.value = option
            true
        }

        if (playerResult.isSuccess) {
            val msg = if (mediaVolZero) {
                "Reproduzindo \"${option.label}\" (o volume de mídia do aparelho está zerado — aumente o volume para ouvir)."
            } else {
                "Reproduzindo: ${option.label}"
            }
            return SoundPreviewResult(
                started = true,
                option = option,
                deviceVolumeZero = mediaVolZero,
                message = msg
            )
        }

        // 2. Fallback for system DEFAULT ringtone via RingtoneManager (handles OEM content URI restrictions)
        if (option == NotificationSoundOption.DEFAULT) {
            val ringtoneOk = runCatching {
                val uri = soundUriFor(appContext, option)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val ringtone = RingtoneManager.getRingtone(appContext, uri)
                    ?: error("RingtoneManager retornou nulo.")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone.audioAttributes = previewAttrs
                }
                ringtone.play()
                previewRingtone = ringtone
                _playingSound.value = option
                true
            }.getOrDefault(false)

            if (ringtoneOk) {
                val msg = if (mediaVolZero) {
                    "Reproduzindo som padrão (aumente o volume do aparelho para ouvir)."
                } else {
                    "Reproduzindo: ${option.label}"
                }
                return SoundPreviewResult(
                    started = true,
                    option = option,
                    deviceVolumeZero = mediaVolZero,
                    message = msg
                )
            }
        }

        val err = playerResult.exceptionOrNull()
        Log.e(TAG, "Falha ao reproduzir som ${option.id}: ${err?.message}", err)
        return SoundPreviewResult(
            started = false,
            option = option,
            message = "Não foi possível reproduzir \"${option.label}\": ${err?.message ?: "verifique o áudio do aparelho."}"
        )
    }

    fun channelIdFor(
        category: NotificationCategory,
        sound: NotificationSoundOption,
        vibrationEnabled: Boolean
    ): String {
        val vibFlag = if (vibrationEnabled) "1" else "0"
        return "athilla_${category.key}_${sound.id}_v${vibFlag}_$CHANNEL_REVISION"
    }

    /**
     * Ensures a NotificationChannel exists with the exact chosen sound and vibration.
     * Because Android locks a channel's sound/vibration once created, we encode
     * (category, sound, vibration, revision) in the channel ID and migrate user-configured
     * visibility/badge/lights/DND preferences from the previous channel before pruning stale IDs.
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
                val existingCategoryChannels = nm.notificationChannels.filter { it.id.startsWith(prefix) }
                val previousChannel = existingCategoryChannels.firstOrNull { it.id != channelId }

                if (nm.getNotificationChannel(channelId) == null) {
                    val targetImportance = if (sound == NotificationSoundOption.SILENT && !vib) {
                        NotificationManager.IMPORTANCE_LOW
                    } else {
                        NotificationManager.IMPORTANCE_HIGH
                    }
                    val channel = NotificationChannel(
                        channelId,
                        "Athilla • ${category.title}",
                        targetImportance
                    ).apply {
                        description = category.description
                        enableVibration(vib)
                        if (vib) {
                            vibrationPattern = longArrayOf(0L, 180L, 120L, 180L)
                        }
                        // Preserve user's non-audio channel preferences if previously customized
                        if (previousChannel != null) {
                            enableLights(previousChannel.shouldShowLights())
                            lightColor = previousChannel.lightColor
                            setShowBadge(previousChannel.canShowBadge())
                            lockscreenVisibility = previousChannel.lockscreenVisibility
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

                // Prune stale channels for the same category so Settings shows a single clean channel
                existingCategoryChannels
                    .filter { it.id != channelId }
                    .forEach { oldChannel ->
                        runCatching { nm.deleteNotificationChannel(oldChannel.id) }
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
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setOnlyAlertOnce(false)
                .setContentIntent(contentPendingIntent)
                .setPriority(
                    if (sound == NotificationSoundOption.SILENT && !settings.vibrationEnabled) {
                        NotificationCompat.PRIORITY_LOW
                    } else {
                        NotificationCompat.PRIORITY_HIGH
                    }
                )

            if (sound == NotificationSoundOption.SILENT && !settings.vibrationEnabled) {
                builder.setSilent(true)
            }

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

            val nmCompat = NotificationManagerCompat.from(context)
            nmCompat.cancel(notificationId)
            nmCompat.notify(notificationId, builder.build())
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
        val testId = 90_000 + category.ordinal * 100 + (testNotificationCounter.getAndIncrement() % 90)
        return postNotificationNow(context, category, title, body, testId, settings)
    }

    fun sendRestockTestNotification(
        context: Context,
        settings: AppSettings,
        babyName: String,
        lowStockNames: List<String>
    ): Result<Unit> {
        val safeName = babyName.ifBlank { "Athilla" }
        val body = if (lowStockNames.isNotEmpty()) {
            val preview = lowStockNames.take(3).joinToString(", ")
            val extra = if (lowStockNames.size > 3) " e mais ${lowStockNames.size - 3}" else ""
            "Estoque baixo para $safeName: $preview$extra. Confira a lista de reposição!"
        } else {
            "Lembrete de reposição ativo: você será avisada sempre que um produto do $safeName estiver acabando."
        }
        val testId = 95_000 + (testNotificationCounter.getAndIncrement() % 90)
        return postNotificationNow(
            context = context,
            category = NotificationCategory.AGENDA,
            title = "Reposição • $safeName",
            body = body,
            notificationId = testId,
            settings = settings
        )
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

        // 6. Reposição de Compras (itens do Estoque em Casa abaixo ou igual à quantidade mínima)
        if (settings.restockRemindersEnabled) {
            val lowStockItems = db.homeInventoryDao().getAllOnce().filter { it.isLowStock }
            if (lowStockItems.isNotEmpty()) {
                val preview = lowStockItems.take(3).joinToString(", ") { it.name }
                val extra = if (lowStockItems.size > 3) " e mais ${lowStockItems.size - 3}" else ""
                val trigger = nextOccurrenceOfTime(
                    settings.restockReminderHour,
                    settings.restockReminderMinute,
                    now
                )
                scheduleItem(
                    requestCode = 50_001,
                    triggerAtMillis = trigger,
                    category = NotificationCategory.AGENDA,
                    title = "Reposição • $babyName",
                    body = "Produtos acabando no estoque: $preview$extra."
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
