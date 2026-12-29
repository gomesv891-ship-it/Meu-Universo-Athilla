package com.example.data.repository

import com.example.data.local.AgendaEventEntity
import com.example.data.local.AthillaDatabase
import com.example.data.local.BabyProfileEntity
import com.example.data.local.DiaryAlbumEntity
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.DiaryMonthCoverEntity
import com.example.data.local.GrowthRecordEntity
import com.example.data.local.HealthRecordEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.RoutineRecordEntity
import com.example.data.local.SavingsTransactionEntity
import com.example.data.local.VaccineEntity
import com.example.data.local.defaultBirthDateMillis
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

class AthillaRepository(val db: AthillaDatabase) {

    val babyProfile: Flow<BabyProfileEntity> =
        db.babyProfileDao().observeProfile().map { it ?: BabyProfileEntity() }

    val routineRecords: Flow<List<RoutineRecordEntity>> = db.routineDao().observeAll()
    val diaryEntries: Flow<List<DiaryEntryEntity>> = db.diaryDao().observeAll()
    val diaryAlbums: Flow<List<DiaryAlbumEntity>> = db.diaryAlbumDao().observeAll()
    val diaryMonthCovers: Flow<List<DiaryMonthCoverEntity>> = db.diaryMonthCoverDao().observeAll()
    val growthRecords: Flow<List<GrowthRecordEntity>> = db.growthDao().observeAll()
    val healthRecords: Flow<List<HealthRecordEntity>> = db.healthDao().observeAll()
    val milestones: Flow<List<MilestoneEntity>> = db.milestoneDao().observeAll()
    val agendaEvents: Flow<List<AgendaEventEntity>> = db.agendaDao().observeAll()
    val vaccines: Flow<List<VaccineEntity>> = db.vaccineDao().observeAll()
    val savingsTransactions: Flow<List<SavingsTransactionEntity>> = db.savingsDao().observeAll()
    val medicationReminders: Flow<List<com.example.data.local.MedicationReminderEntity>> =
        db.medicationReminderDao().observeAll()

    suspend fun ensureDefaultsInitialized() {
        val profile = db.babyProfileDao().getProfileOnce()
        val birthMillis = profile?.birthDateMillis ?: defaultBirthDateMillis()
        if (profile == null) {
            db.babyProfileDao().upsertProfile(BabyProfileEntity(birthDateMillis = birthMillis))
        }
        if (db.vaccineDao().count() == 0) {
            db.vaccineDao().insertAll(buildStandardPniSchedule(birthMillis))
        }
    }

    suspend fun saveProfile(profile: BabyProfileEntity) = db.babyProfileDao().upsertProfile(profile)

    suspend fun saveRoutine(record: RoutineRecordEntity) = db.routineDao().upsert(record)
    suspend fun deleteRoutine(record: RoutineRecordEntity) = db.routineDao().delete(record)

    suspend fun saveDiary(entry: DiaryEntryEntity): Long = db.diaryDao().upsert(entry)
    suspend fun deleteDiary(entry: DiaryEntryEntity) = db.diaryDao().delete(entry)
    suspend fun deleteDiariesByIds(ids: List<Long>) = db.diaryDao().deleteByIds(ids)

    suspend fun saveDiaryAlbum(album: DiaryAlbumEntity): Long = db.diaryAlbumDao().upsert(album)
    suspend fun deleteDiaryAlbum(album: DiaryAlbumEntity) = db.diaryAlbumDao().delete(album)

    suspend fun saveDiaryMonthCover(cover: DiaryMonthCoverEntity) = db.diaryMonthCoverDao().upsert(cover)
    suspend fun deleteDiaryMonthCover(cover: DiaryMonthCoverEntity) = db.diaryMonthCoverDao().delete(cover)

    suspend fun saveGrowth(record: GrowthRecordEntity) = db.growthDao().upsert(record)
    suspend fun deleteGrowth(record: GrowthRecordEntity) = db.growthDao().delete(record)

    suspend fun saveHealth(record: HealthRecordEntity) = db.healthDao().upsert(record)
    suspend fun deleteHealth(record: HealthRecordEntity) = db.healthDao().delete(record)

    suspend fun saveMilestone(milestone: MilestoneEntity) = db.milestoneDao().upsert(milestone)
    suspend fun deleteMilestone(milestone: MilestoneEntity) = db.milestoneDao().delete(milestone)

    suspend fun saveAgendaEvent(event: AgendaEventEntity) = db.agendaDao().upsert(event)
    suspend fun deleteAgendaEvent(event: AgendaEventEntity) = db.agendaDao().delete(event)

    suspend fun saveVaccine(vaccine: VaccineEntity) = db.vaccineDao().upsert(vaccine)
    suspend fun deleteVaccine(vaccine: VaccineEntity) = db.vaccineDao().delete(vaccine)

    suspend fun saveSavingsTransaction(tx: SavingsTransactionEntity) = db.savingsDao().upsert(tx)
    suspend fun deleteSavingsTransaction(tx: SavingsTransactionEntity) = db.savingsDao().delete(tx)

    suspend fun saveMedicationReminder(reminder: com.example.data.local.MedicationReminderEntity): Long =
        db.medicationReminderDao().upsert(reminder)

    suspend fun deleteMedicationReminder(reminder: com.example.data.local.MedicationReminderEntity) =
        db.medicationReminderDao().delete(reminder)

    private fun buildStandardPniSchedule(birthMillis: Long): List<VaccineEntity> {
        fun plusMonths(months: Int): Long {
            val cal = Calendar.getInstance()
            cal.timeInMillis = birthMillis
            cal.add(Calendar.MONTH, months)
            return cal.timeInMillis
        }

        return listOf(
            VaccineEntity(
                name = "BCG",
                dose = "Dose única",
                recommendedAge = "Ao nascer",
                scheduledDateMillis = plusMonths(0)
            ),
            VaccineEntity(
                name = "Hepatite B",
                dose = "Dose ao nascer",
                recommendedAge = "Ao nascer",
                scheduledDateMillis = plusMonths(0)
            ),
            VaccineEntity(
                name = "Pentavalente (DTP + Hib + HB)",
                dose = "1ª dose",
                recommendedAge = "2 meses",
                scheduledDateMillis = plusMonths(2)
            ),
            VaccineEntity(
                name = "VIP (Poliomielite)",
                dose = "1ª dose",
                recommendedAge = "2 meses",
                scheduledDateMillis = plusMonths(2)
            ),
            VaccineEntity(
                name = "Pneumocócica 10V",
                dose = "1ª dose",
                recommendedAge = "2 meses",
                scheduledDateMillis = plusMonths(2)
            ),
            VaccineEntity(
                name = "Rotavírus Humano",
                dose = "1ª dose",
                recommendedAge = "2 meses",
                scheduledDateMillis = plusMonths(2)
            ),
            VaccineEntity(
                name = "Meningocócica C",
                dose = "1ª dose",
                recommendedAge = "3 meses",
                scheduledDateMillis = plusMonths(3)
            ),
            VaccineEntity(
                name = "Pentavalente (DTP + Hib + HB)",
                dose = "2ª dose",
                recommendedAge = "4 meses",
                scheduledDateMillis = plusMonths(4)
            ),
            VaccineEntity(
                name = "VIP (Poliomielite)",
                dose = "2ª dose",
                recommendedAge = "4 meses",
                scheduledDateMillis = plusMonths(4)
            ),
            VaccineEntity(
                name = "Meningocócica C",
                dose = "2ª dose",
                recommendedAge = "5 meses",
                scheduledDateMillis = plusMonths(5)
            ),
            VaccineEntity(
                name = "Pentavalente (DTP + Hib + HB)",
                dose = "3ª dose",
                recommendedAge = "6 meses",
                scheduledDateMillis = plusMonths(6)
            ),
            VaccineEntity(
                name = "Febre Amarela",
                dose = "1ª dose",
                recommendedAge = "9 meses",
                scheduledDateMillis = plusMonths(9)
            ),
            VaccineEntity(
                name = "Tríplice Viral (SCR)",
                dose = "1ª dose",
                recommendedAge = "12 meses",
                scheduledDateMillis = plusMonths(12)
            )
        )
    }
}
