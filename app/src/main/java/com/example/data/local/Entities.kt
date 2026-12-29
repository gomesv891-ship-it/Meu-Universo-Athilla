package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "baby_profile")
data class BabyProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "Athilla",
    val subtitle: String = "Meu pequeno universo ♡",
    val birthDateMillis: Long = defaultBirthDateMillis(),
    val photoUri: String? = null,
    val bloodType: String = "",
    val pediatricianName: String = "",
    val pediatricianPhone: String = "",
    val savingsGoalCents: Long = 1_000_000L, // R$ 10.000,00
    val notificationsEnabled: Boolean = true,
    val caregiverName: String = "",
    val caregiverRelation: String = "Mamãe / Papai",
    val caregiverPhone: String = "",
    val caregiverEmail: String = ""
)

@Entity(tableName = "routine_records")
data class RoutineRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String, // FEEDING, SLEEP, DIAPER, BATH, MEDICATION
    val timestampMillis: Long,
    val durationMinutes: Int = 0,
    val volumeMl: Int = 0,
    val subtype: String = "",
    val notes: String = ""
)

@Entity(tableName = "diary_entries")
data class DiaryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val dateMillis: Long,
    val mood: String = "Feliz",
    val photoUri: String? = null,
    val category: String = DiaryCategory.MOMENTOS,
    val albumId: Long? = null,
    val videoUri: String? = null,
    val extraPhotoUris: String = "",
    val isFavorite: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "diary_albums")
data class DiaryAlbumEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val coverPhotoUri: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "diary_month_covers")
data class DiaryMonthCoverEntity(
    @PrimaryKey val monthKey: String, // e.g. "2026-10", "2026-11", "2026-12"
    val title: String,
    val dateMillis: Long,
    val description: String = "",
    val mainPhotoUri: String? = null,
    val extraPhotoUris: String = ""
)

object DiaryCategory {
    const val FOTOS = "FOTOS"
    const val MOMENTOS = "MOMENTOS"
    const val PRIMEIRAS_VEZES = "PRIMEIRAS_VEZES"
    const val DATAS_ESPECIAIS = "DATAS_ESPECIAIS"
    const val VIDEOS = "VIDEOS"
    const val ANOTACOES = "ANOTACOES"

    val all = listOf(FOTOS, MOMENTOS, PRIMEIRAS_VEZES, DATAS_ESPECIAIS, VIDEOS, ANOTACOES)

    fun label(category: String): String = when (category) {
        FOTOS -> "Fotos"
        MOMENTOS -> "Momentos"
        PRIMEIRAS_VEZES -> "Primeiras vezes"
        DATAS_ESPECIAIS -> "Datas especiais"
        VIDEOS -> "Vídeos"
        ANOTACOES -> "Anotações"
        else -> "Momentos"
    }
}

@Entity(tableName = "growth_records")
data class GrowthRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateMillis: Long,
    val weightKg: Double,
    val heightCm: Double,
    val headCircumferenceCm: Double,
    val notes: String = ""
)

@Entity(tableName = "health_records")
data class HealthRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String, // CONSULTA, MEDICAMENTO, SINTOMA
    val title: String,
    val details: String,
    val doctorOrDosage: String = "",
    val dateMillis: Long,
    val resolved: Boolean = false
)

@Entity(tableName = "milestones")
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String, // MOTOR, COGNITIVO, SOCIAL, PRIMEIRA_VEZ
    val description: String,
    val dateMillis: Long,
    val photoUri: String? = null
)

@Entity(tableName = "agenda_events")
data class AgendaEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val category: String, // CONSULTA, VACINA, COMPROMISSO, LEMBRETE
    val dateTimeMillis: Long,
    val location: String = "",
    val notes: String = "",
    val completed: Boolean = false
)

@Entity(tableName = "vaccines")
data class VaccineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val dose: String,
    val recommendedAge: String,
    val scheduledDateMillis: Long,
    val appliedDateMillis: Long? = null,
    val applied: Boolean = false,
    val lotNumber: String = "",
    val notes: String = ""
)

@Entity(tableName = "savings_transactions")
data class SavingsTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amountCents: Long,
    val dateMillis: Long,
    val contributor: String = "Papai e Mamãe",
    val notes: String = ""
)

@Entity(tableName = "medication_reminders")
data class MedicationReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val hour: Int = 8,
    val minute: Int = 0,
    val enabled: Boolean = true,
    val notes: String = ""
)

object RoutineType {
    const val FEEDING = "FEEDING"
    const val SLEEP = "SLEEP"
    const val DIAPER = "DIAPER"
    const val BATH = "BATH"
    const val MEDICATION = "MEDICATION"
}

object HealthCategory {
    const val CONSULTA = "CONSULTA"
    const val MEDICAMENTO = "MEDICAMENTO"
    const val SINTOMA = "SINTOMA"
}

object MilestoneCategory {
    const val MOTOR = "MOTOR"
    const val COGNITIVO = "COGNITIVO"
    const val SOCIAL = "SOCIAL"
    const val PRIMEIRA_VEZ = "PRIMEIRA_VEZ"
}

object AgendaCategory {
    const val CONSULTA = "CONSULTA"
    const val VACINA = "VACINA"
    const val COMPROMISSO = "COMPROMISSO"
    const val LEMBRETE = "LEMBRETE"
}

fun defaultBirthDateMillis(): Long {
    val cal = java.util.Calendar.getInstance()
    cal.set(2026, java.util.Calendar.OCTOBER, 15, 0, 0, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}
