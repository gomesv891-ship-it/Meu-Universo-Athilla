package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

enum class NotificationSoundOption(
    val id: String,
    val label: String,
    val subtitle: String
) {
    SININHO("sininho", "Sininho delicado", "Toque suave e cristalino"),
    ESTRELINHA("estrelinha", "Estrelinha", "Melodia cintilante de celesta"),
    CAIXINHA("caixinha", "Caixinha musical", "Notas doces de caixinha de música"),
    CLASSICO("classico", "Toque clássico", "Alerta limpo em dois tons"),
    DEFAULT("default", "Som padrão do aparelho", "Usa o toque do sistema"),
    SILENT("silent", "Sem som", "Notificação silenciosa");

    companion object {
        fun fromId(id: String?): NotificationSoundOption =
            entries.firstOrNull { it.id == id } ?: SININHO
    }
}

enum class NotificationCategory(
    val key: String,
    val title: String,
    val description: String
) {
    VACCINES("vacinas", "Vacinas", "Lembretes das próximas doses cadastradas"),
    AGENDA("agenda", "Agenda", "Consultas e compromissos marcados"),
    MEDICATIONS("medicamentos", "Medicamentos", "Horários cadastrados pelos responsáveis"),
    SPECIAL_DATES("datas_especiais", "Datas especiais", "Mesversários e datas do Meu Diário");

    companion object {
        fun fromKey(key: String?): NotificationCategory =
            entries.firstOrNull { it.key == key } ?: AGENDA
    }
}

data class BackupHistoryEntry(
    val timestampMillis: Long,
    val type: String, // "BACKUP" or "RESTORE"
    val fileName: String,
    val sizeBytes: Long,
    val encrypted: Boolean,
    val recordsCount: Int,
    val mediaCount: Int,
    val emailTarget: String = ""
)

data class AppSettings(
    // Notifications
    val notificationsEnabled: Boolean = true,
    val vaccinesEnabled: Boolean = true,
    val agendaEnabled: Boolean = true,
    val medicationsEnabled: Boolean = true,
    val specialDatesEnabled: Boolean = true,
    val leadTimeDays: Int = 1, // 0 = no dia, 1 = 1 dia antes, 2 = 2 dias antes, 7 = 7 dias antes
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val globalSound: NotificationSoundOption = NotificationSoundOption.SININHO,
    val vaccinesSound: NotificationSoundOption? = null, // null = segue o som global
    val agendaSound: NotificationSoundOption? = null,
    val medicationsSound: NotificationSoundOption? = null,
    val specialDatesSound: NotificationSoundOption? = null,
    val vibrationEnabled: Boolean = true,

    // Shopping / Restock reminders
    val restockRemindersEnabled: Boolean = true,
    val restockReminderHour: Int = 10,
    val restockReminderMinute: Int = 0,

    // Privacy & Security
    val appLockEnabled: Boolean = false,
    val useBiometric: Boolean = true,
    val pinHash: String = "",

    // Appearance (preserving Athilla navy & gold visual identity)
    val showQuickRegisterOnStart: Boolean = true,
    val starrySparkleIntensity: Boolean = true,
    val compactCards: Boolean = false,

    // Backup & Restore metadata + caregiver email
    val backupEmail: String = "",
    val lastBackupMillis: Long = 0L,
    val lastBackupSizeBytes: Long = 0L,
    val lastBackupFileName: String = "",
    val lastRestoreMillis: Long = 0L,
    val backupHistory: List<BackupHistoryEntry> = emptyList()
) {
    fun soundFor(category: NotificationCategory): NotificationSoundOption {
        val override = when (category) {
            NotificationCategory.VACCINES -> vaccinesSound
            NotificationCategory.AGENDA -> agendaSound
            NotificationCategory.MEDICATIONS -> medicationsSound
            NotificationCategory.SPECIAL_DATES -> specialDatesSound
        }
        return override ?: globalSound
    }

    fun isCategoryEnabled(category: NotificationCategory): Boolean {
        if (!notificationsEnabled) return false
        return when (category) {
            NotificationCategory.VACCINES -> vaccinesEnabled
            NotificationCategory.AGENDA -> agendaEnabled
            NotificationCategory.MEDICATIONS -> medicationsEnabled
            NotificationCategory.SPECIAL_DATES -> specialDatesEnabled
        }
    }

    val hasPinConfigured: Boolean
        get() = pinHash.isNotBlank()

    fun formattedReminderTime(): String =
        "%02d:%02d".format(reminderHour.coerceIn(0, 23), reminderMinute.coerceIn(0, 59))
}

class AppSettingsStore(
    context: Context,
    preloadAsync: Boolean = false
) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    @Volatile
    private var hasMutatedInMemory = false

    @Volatile
    private var hydratedFromDisk = !preloadAsync

    private val _settings = MutableStateFlow(if (preloadAsync) AppSettings() else load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    /**
     * Loads persisted settings from SharedPreferences (safe to call from Dispatchers.IO).
     * Never overwrites settings if the user already mutated them in memory before hydration completed.
     */
    fun loadFromDisk(): AppSettings {
        if (hydratedFromDisk) return _settings.value
        val diskSettings = load()
        synchronized(this) {
            if (!hasMutatedInMemory && !hydratedFromDisk) {
                _settings.value = diskSettings
            }
            hydratedFromDisk = true
        }
        return _settings.value
    }

    fun current(): AppSettings = _settings.value

    fun update(transform: (AppSettings) -> AppSettings): AppSettings {
        return synchronized(this) {
            if (!hydratedFromDisk) {
                _settings.value = load()
                hydratedFromDisk = true
            }
            hasMutatedInMemory = true
            val updated = transform(_settings.value)
            save(updated)
            _settings.value = updated
            updated
        }
    }

    fun replace(newSettings: AppSettings) {
        synchronized(this) {
            hasMutatedInMemory = true
            hydratedFromDisk = true
            save(newSettings)
            _settings.value = newSettings
        }
    }

    fun appendBackupHistory(entry: BackupHistoryEntry) {
        update { cur ->
            val updatedList = (listOf(entry) + cur.backupHistory).take(25)
            if (entry.type == "BACKUP") {
                cur.copy(
                    lastBackupMillis = entry.timestampMillis,
                    lastBackupSizeBytes = entry.sizeBytes,
                    lastBackupFileName = entry.fileName,
                    backupHistory = updatedList
                )
            } else {
                cur.copy(
                    lastRestoreMillis = entry.timestampMillis,
                    backupHistory = updatedList
                )
            }
        }
    }

    fun setPin(pin: String) {
        val hash = hashPin(pin)
        update { it.copy(pinHash = hash) }
    }

    fun verifyPin(pin: String): Boolean {
        val stored = _settings.value.pinHash
        return stored.isNotBlank() && stored == hashPin(pin)
    }

    fun getScheduledRequestCodes(): Set<Int> {
        val raw = prefs.getStringSet(KEY_SCHEDULED_CODES, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun saveScheduledRequestCodes(codes: Set<Int>) {
        prefs.edit()
            .putStringSet(KEY_SCHEDULED_CODES, codes.map { it.toString() }.toSet())
            .apply()
    }

    private fun load(): AppSettings {
        return AppSettings(
            notificationsEnabled = prefs.getBoolean("notifications_enabled", true),
            vaccinesEnabled = prefs.getBoolean("vaccines_enabled", true),
            agendaEnabled = prefs.getBoolean("agenda_enabled", true),
            medicationsEnabled = prefs.getBoolean("medications_enabled", true),
            specialDatesEnabled = prefs.getBoolean("special_dates_enabled", true),
            leadTimeDays = prefs.getInt("lead_time_days", 1),
            reminderHour = prefs.getInt("reminder_hour", 9),
            reminderMinute = prefs.getInt("reminder_minute", 0),
            globalSound = NotificationSoundOption.fromId(
                prefs.getString("global_sound", NotificationSoundOption.SININHO.id)
            ),
            vaccinesSound = prefs.getString("vaccines_sound", null)?.let { NotificationSoundOption.fromId(it) },
            agendaSound = prefs.getString("agenda_sound", null)?.let { NotificationSoundOption.fromId(it) },
            medicationsSound = prefs.getString("medications_sound", null)?.let { NotificationSoundOption.fromId(it) },
            specialDatesSound = prefs.getString("special_dates_sound", null)?.let { NotificationSoundOption.fromId(it) },
            vibrationEnabled = prefs.getBoolean("vibration_enabled", true),
            restockRemindersEnabled = prefs.getBoolean("restock_reminders_enabled", true),
            restockReminderHour = prefs.getInt("restock_reminder_hour", 10),
            restockReminderMinute = prefs.getInt("restock_reminder_minute", 0),
            appLockEnabled = prefs.getBoolean("app_lock_enabled", false),
            useBiometric = prefs.getBoolean("use_biometric", true),
            pinHash = prefs.getString("pin_hash", "") ?: "",
            showQuickRegisterOnStart = prefs.getBoolean("show_quick_register_on_start", true),
            starrySparkleIntensity = prefs.getBoolean("starry_sparkle_intensity", true),
            compactCards = prefs.getBoolean("compact_cards", false),
            backupEmail = prefs.getString("backup_email", "") ?: "",
            lastBackupMillis = prefs.getLong("last_backup_millis", 0L),
            lastBackupSizeBytes = prefs.getLong("last_backup_size_bytes", 0L),
            lastBackupFileName = prefs.getString("last_backup_file_name", "") ?: "",
            lastRestoreMillis = prefs.getLong("last_restore_millis", 0L),
            backupHistory = decodeHistory(prefs.getString("backup_history_json", "") ?: "")
        )
    }

    private fun save(s: AppSettings) {
        prefs.edit().apply {
            putBoolean("notifications_enabled", s.notificationsEnabled)
            putBoolean("vaccines_enabled", s.vaccinesEnabled)
            putBoolean("agenda_enabled", s.agendaEnabled)
            putBoolean("medications_enabled", s.medicationsEnabled)
            putBoolean("special_dates_enabled", s.specialDatesEnabled)
            putInt("lead_time_days", s.leadTimeDays)
            putInt("reminder_hour", s.reminderHour)
            putInt("reminder_minute", s.reminderMinute)
            putString("global_sound", s.globalSound.id)
            putString("vaccines_sound", s.vaccinesSound?.id)
            putString("agenda_sound", s.agendaSound?.id)
            putString("medications_sound", s.medicationsSound?.id)
            putString("special_dates_sound", s.specialDatesSound?.id)
            putBoolean("vibration_enabled", s.vibrationEnabled)
            putBoolean("restock_reminders_enabled", s.restockRemindersEnabled)
            putInt("restock_reminder_hour", s.restockReminderHour)
            putInt("restock_reminder_minute", s.restockReminderMinute)
            putBoolean("app_lock_enabled", s.appLockEnabled)
            putBoolean("use_biometric", s.useBiometric)
            putString("pin_hash", s.pinHash)
            putBoolean("show_quick_register_on_start", s.showQuickRegisterOnStart)
            putBoolean("starry_sparkle_intensity", s.starrySparkleIntensity)
            putBoolean("compact_cards", s.compactCards)
            putString("backup_email", s.backupEmail)
            putLong("last_backup_millis", s.lastBackupMillis)
            putLong("last_backup_size_bytes", s.lastBackupSizeBytes)
            putString("last_backup_file_name", s.lastBackupFileName)
            putLong("last_restore_millis", s.lastRestoreMillis)
            putString("backup_history_json", encodeHistory(s.backupHistory))
        }.apply()
    }

    private fun encodeHistory(list: List<BackupHistoryEntry>): String {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("timestampMillis", e.timestampMillis)
                put("type", e.type)
                put("fileName", e.fileName)
                put("sizeBytes", e.sizeBytes)
                put("encrypted", e.encrypted)
                put("recordsCount", e.recordsCount)
                put("mediaCount", e.mediaCount)
                put("emailTarget", e.emailTarget)
            })
        }
        return arr.toString()
    }

    private fun decodeHistory(raw: String): List<BackupHistoryEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        BackupHistoryEntry(
                            timestampMillis = o.optLong("timestampMillis", 0L),
                            type = o.optString("type", "BACKUP"),
                            fileName = o.optString("fileName", ""),
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            encrypted = o.optBoolean("encrypted", false),
                            recordsCount = o.optInt("recordsCount", 0),
                            mediaCount = o.optInt("mediaCount", 0),
                            emailTarget = o.optString("emailTarget", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun toJson(s: AppSettings = current()): JSONObject = JSONObject().apply {
        put("notificationsEnabled", s.notificationsEnabled)
        put("vaccinesEnabled", s.vaccinesEnabled)
        put("agendaEnabled", s.agendaEnabled)
        put("medicationsEnabled", s.medicationsEnabled)
        put("specialDatesEnabled", s.specialDatesEnabled)
        put("leadTimeDays", s.leadTimeDays)
        put("reminderHour", s.reminderHour)
        put("reminderMinute", s.reminderMinute)
        put("globalSound", s.globalSound.id)
        put("vaccinesSound", s.vaccinesSound?.id ?: JSONObject.NULL)
        put("agendaSound", s.agendaSound?.id ?: JSONObject.NULL)
        put("medicationsSound", s.medicationsSound?.id ?: JSONObject.NULL)
        put("specialDatesSound", s.specialDatesSound?.id ?: JSONObject.NULL)
        put("vibrationEnabled", s.vibrationEnabled)
        put("restockRemindersEnabled", s.restockRemindersEnabled)
        put("restockReminderHour", s.restockReminderHour)
        put("restockReminderMinute", s.restockReminderMinute)
        put("showQuickRegisterOnStart", s.showQuickRegisterOnStart)
        put("starrySparkleIntensity", s.starrySparkleIntensity)
        put("compactCards", s.compactCards)
        put("backupEmail", s.backupEmail)
    }

    fun fromJsonPreservingLock(json: JSONObject): AppSettings {
        val current = current()
        fun optSound(key: String): NotificationSoundOption? {
            if (!json.has(key) || json.isNull(key)) return null
            val raw = json.optString(key, "")
            return if (raw.isBlank()) null else NotificationSoundOption.fromId(raw)
        }
        val restoredEmail = json.optString("backupEmail", "")
        return current.copy(
            notificationsEnabled = json.optBoolean("notificationsEnabled", current.notificationsEnabled),
            vaccinesEnabled = json.optBoolean("vaccinesEnabled", current.vaccinesEnabled),
            agendaEnabled = json.optBoolean("agendaEnabled", current.agendaEnabled),
            medicationsEnabled = json.optBoolean("medicationsEnabled", current.medicationsEnabled),
            specialDatesEnabled = json.optBoolean("specialDatesEnabled", current.specialDatesEnabled),
            leadTimeDays = json.optInt("leadTimeDays", current.leadTimeDays),
            reminderHour = json.optInt("reminderHour", current.reminderHour),
            reminderMinute = json.optInt("reminderMinute", current.reminderMinute),
            globalSound = NotificationSoundOption.fromId(json.optString("globalSound", current.globalSound.id)),
            vaccinesSound = optSound("vaccinesSound"),
            agendaSound = optSound("agendaSound"),
            medicationsSound = optSound("medicationsSound"),
            specialDatesSound = optSound("specialDatesSound"),
            vibrationEnabled = json.optBoolean("vibrationEnabled", current.vibrationEnabled),
            restockRemindersEnabled = json.optBoolean("restockRemindersEnabled", current.restockRemindersEnabled),
            restockReminderHour = json.optInt("restockReminderHour", current.restockReminderHour),
            restockReminderMinute = json.optInt("restockReminderMinute", current.restockReminderMinute),
            showQuickRegisterOnStart = json.optBoolean("showQuickRegisterOnStart", current.showQuickRegisterOnStart),
            starrySparkleIntensity = json.optBoolean("starrySparkleIntensity", current.starrySparkleIntensity),
            compactCards = json.optBoolean("compactCards", current.compactCards),
            backupEmail = restoredEmail.ifBlank { current.backupEmail }
        )
    }

    companion object {
        private const val PREFS_NAME = "athilla_local_settings"
        private const val KEY_SCHEDULED_CODES = "scheduled_alarm_codes"
        private const val PIN_SALT = "athilla_universe_pin_v1_"

        fun hashPin(pin: String): String {
            val bytes = MessageDigest.getInstance("SHA-256")
                .digest((PIN_SALT + pin).toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
