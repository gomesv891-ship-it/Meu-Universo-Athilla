package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AgendaCategory
import com.example.data.local.AgendaEventEntity
import com.example.data.local.AppSettingsStore
import com.example.data.local.AthillaDatabase
import com.example.data.local.BabyProfileEntity
import com.example.data.local.DiaryAlbumEntity
import com.example.data.local.DiaryCategory
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.DiaryMonthCoverEntity
import com.example.data.local.GrowthRecordEntity
import com.example.data.local.HealthCategory
import com.example.data.local.HealthRecordEntity
import com.example.data.local.MedicationReminderEntity
import com.example.data.local.MilestoneCategory
import com.example.data.local.MilestoneEntity
import com.example.data.local.NotificationSoundOption
import com.example.data.local.RoutineRecordEntity
import com.example.data.local.RoutineType
import com.example.data.local.SavingsTransactionEntity
import com.example.data.local.VaccineEntity
import com.example.util.DiaryMediaStore
import com.example.util.LocalBackupManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * End-to-end verification of the complete Athilla backup & cross-device restore pipeline:
 * 1. Populates all 12 Room tables + private photos & videos + settings + email.
 * 2. Generates compressed, SHA-256 integrity-verified ZIP backups (both plain and AES-256 encrypted).
 * 3. Exports the archive externally.
 * 4. Wipes the entire database and private media directory to simulate a clean install on a new phone.
 * 5. Validates integrity, rejects wrong passwords without altering data, and restores completely.
 * 6. Verifies every record, photo, video, byte payload, and record-to-media URI relationship.
 */
@RunWith(RobolectricTestRunner::class)
class BackupAndRestoreEndToEndTest {

    private lateinit var context: Context
    private lateinit var db: AthillaDatabase
    private lateinit var settingsStore: AppSettingsStore

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AthillaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsStore = AppSettingsStore(context)
        File(context.filesDir, "diary_media").deleteRecursively()
        File(context.filesDir, "backups").deleteRecursively()
    }

    @After
    fun tearDown() {
        db.close()
        File(context.filesDir, "diary_media").deleteRecursively()
        File(context.filesDir, "backups").deleteRecursively()
    }

    @Test
    fun fullEncryptedBackupAndCleanInstallRestorePreservesAllRecordsMediaAndRelationships(): Unit = runBlocking {
        // --- 1. Create real local photos & videos in private diary_media storage ---
        val mediaDir = File(context.filesDir, "diary_media").apply { mkdirs() }
        val profilePhotoBytes = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
        val diaryMainPhotoBytes = "DIARY_MAIN_PHOTO_BYTES_ATHILLA".toByteArray()
        val diaryExtraPhotoBytes = "DIARY_EXTRA_PHOTO_BYTES_ATHILLA".toByteArray()
        val diaryVideoBytes = "MP4_VIDEO_PAYLOAD_FIRST_SMILE_ATHILLA".toByteArray()
        val monthCoverBytes = "MONTH_COVER_SECOND_MONTH_PHOTO".toByteArray()
        val milestonePhotoBytes = "MILESTONE_FIRST_ROLL_PHOTO".toByteArray()

        val profilePhotoFile = File(mediaDir, "img_profile.jpg").apply { writeBytes(profilePhotoBytes) }
        val diaryMainPhotoFile = File(mediaDir, "img_diary_main.jpg").apply { writeBytes(diaryMainPhotoBytes) }
        val diaryExtraPhotoFile = File(mediaDir, "img_diary_extra.jpg").apply { writeBytes(diaryExtraPhotoBytes) }
        val diaryVideoFile = File(mediaDir, "vid_first_smile.mp4").apply { writeBytes(diaryVideoBytes) }
        val monthCoverFile = File(mediaDir, "img_month_cover.jpg").apply { writeBytes(monthCoverBytes) }
        val milestonePhotoFile = File(mediaDir, "img_milestone.jpg").apply { writeBytes(milestonePhotoBytes) }

        val now = 1_798_000_000_000L

        // --- 2. Populate ALL 12 Room tables with interconnected records & media URIs ---
        db.babyProfileDao().upsertProfile(
            BabyProfileEntity(
                id = 1,
                name = "Athilla",
                subtitle = "Meu pequeno universo ♡",
                birthDateMillis = now - 60L * 86_400_000L,
                photoUri = Uri.fromFile(profilePhotoFile).toString(),
                bloodType = "O+",
                pediatricianName = "Dra. Helena",
                pediatricianPhone = "11999990000",
                savingsGoalCents = 1_500_000L,
                notificationsEnabled = true,
                caregiverName = "Mamãe Clara",
                caregiverRelation = "Mamãe",
                caregiverPhone = "11988887777",
                caregiverEmail = "mae.athilla@example.com"
            )
        )

        val albumId = db.diaryAlbumDao().upsert(
            DiaryAlbumEntity(
                name = "Primeiros Sorrisos",
                coverPhotoUri = Uri.fromFile(diaryMainPhotoFile).toString(),
                createdAtMillis = now
            )
        )

        db.diaryDao().upsert(
            DiaryEntryEntity(
                title = "Primeiro sorriso do Athilla",
                content = "Sorriu olhando para as estrelinhas do berço!",
                dateMillis = now,
                mood = "Radiante",
                photoUri = Uri.fromFile(diaryMainPhotoFile).toString(),
                category = DiaryCategory.PRIMEIRAS_VEZES,
                albumId = albumId,
                videoUri = Uri.fromFile(diaryVideoFile).toString(),
                extraPhotoUris = DiaryMediaStore.encodeExtraUris(listOf(Uri.fromFile(diaryExtraPhotoFile).toString())),
                isFavorite = true,
                createdAtMillis = now
            )
        )

        db.diaryMonthCoverDao().upsert(
            DiaryMonthCoverEntity(
                monthKey = "2026-12",
                title = "Meu segundo mês ♡",
                dateMillis = now,
                description = "Cada dia um presente especial.",
                mainPhotoUri = Uri.fromFile(monthCoverFile).toString(),
                extraPhotoUris = DiaryMediaStore.encodeExtraUris(listOf(Uri.fromFile(diaryExtraPhotoFile).toString()))
            )
        )

        db.routineDao().upsert(
            RoutineRecordEntity(type = RoutineType.FEEDING, timestampMillis = now, durationMinutes = 20, volumeMl = 120, notes = "Mamada tranquila")
        )
        db.growthDao().upsert(
            GrowthRecordEntity(dateMillis = now, weightKg = 5.8, heightCm = 59.5, headCircumferenceCm = 39.2, notes = "Crescendo super bem")
        )
        db.healthDao().upsert(
            HealthRecordEntity(category = HealthCategory.CONSULTA, title = "Consulta 2 meses", details = "Tudo ótimo", doctorOrDosage = "Dra. Helena", dateMillis = now)
        )
        db.milestoneDao().upsert(
            MilestoneEntity(
                title = "Sustentou a cabecinha",
                category = MilestoneCategory.MOTOR,
                description = "Ficou firme de bruços",
                dateMillis = now,
                photoUri = Uri.fromFile(milestonePhotoFile).toString()
            )
        )
        db.agendaDao().upsert(
            AgendaEventEntity(title = "Pediatra retorno", category = AgendaCategory.CONSULTA, dateTimeMillis = now + 86_400_000L, location = "Clínica Estrela")
        )
        db.vaccineDao().upsert(
            VaccineEntity(name = "Pentavalente", dose = "1ª dose", recommendedAge = "2 meses", scheduledDateMillis = now + 172_800_000L, applied = false)
        )
        db.savingsDao().upsert(
            SavingsTransactionEntity(title = "Depósito mensal", amountCents = 25_000L, dateMillis = now, contributor = "Papai e Mamãe")
        )
        db.medicationReminderDao().upsert(
            MedicationReminderEntity(name = "Vitamina D", hour = 9, minute = 30, enabled = true, notes = "Após o banho")
        )

        settingsStore.update {
            it.copy(
                backupEmail = "mae.athilla@example.com",
                globalSound = NotificationSoundOption.CAIXINHA,
                leadTimeDays = 2,
                reminderHour = 10,
                reminderMinute = 15
            )
        }

        // --- 3. Generate complete encrypted ZIP backup ---
        val secretPassword = "Athilla#2026"
        val generated = LocalBackupManager.generateCompleteBackupFile(
            context = context,
            db = db,
            settingsStore = settingsStore,
            password = secretPassword
        ).getOrThrow()

        assertTrue(generated.file.exists())
        assertTrue(generated.sizeBytes > 0L)
        assertTrue(generated.encrypted)
        assertEquals(6, generated.preview.mediaFileCount)

        // Export to an external file location (simulating email attachment download on another phone)
        val externalZip = File(context.cacheDir, "downloaded_from_email_backup.zip")
        val exportedBytes = LocalBackupManager.copyBackupFileToUri(
            context = context,
            sourceFile = generated.file,
            targetUri = Uri.fromFile(externalZip)
        ).getOrThrow()
        assertEquals(generated.sizeBytes, exportedBytes)
        assertTrue(externalZip.exists())

        // --- 4. Simulate clean install on a new phone (wipe DB, wipe media, reset settings) ---
        db.clearAllTables()
        mediaDir.deleteRecursively()
        assertFalse(mediaDir.exists())
        settingsStore.replace(com.example.data.local.AppSettings())

        assertEquals(0, db.diaryDao().getAllOnce().size)
        assertEquals(0, db.vaccineDao().getAllOnce().size)

        // --- 5. Inspect backup integrity & verify wrong password is safely rejected ---
        val inspected = LocalBackupManager.inspectBackupZip(
            context = context,
            sourceUri = Uri.fromFile(externalZip)
        ).getOrThrow()
        assertTrue(inspected.integrityVerified)
        assertTrue(inspected.encrypted)
        assertEquals("Athilla", inspected.babyName)
        assertEquals(1, inspected.diaryCount)
        assertEquals(6, inspected.mediaFileCount)

        val wrongPwdAttempt = LocalBackupManager.restoreBackupZip(
            context = context,
            db = db,
            settingsStore = settingsStore,
            sourceUri = Uri.fromFile(externalZip),
            password = "wrong-password"
        )
        assertTrue("Wrong password must fail decryption", wrongPwdAttempt.isFailure)
        assertEquals("Failed decrypt must not corrupt DB", 0, db.diaryDao().getAllOnce().size)

        // --- 6. Restore with the valid password on the clean phone ---
        val restored = LocalBackupManager.restoreBackupZip(
            context = context,
            db = db,
            settingsStore = settingsStore,
            sourceUri = Uri.fromFile(externalZip),
            password = secretPassword
        ).getOrThrow()
        assertEquals(6, restored.mediaFileCount)

        // Verify ALL 12 tables recovered intact
        val restoredProfile = db.babyProfileDao().getProfileOnce()
        assertNotNull(restoredProfile)
        assertEquals("Athilla", restoredProfile!!.name)
        assertEquals("Mamãe Clara", restoredProfile.caregiverName)
        assertEquals("mae.athilla@example.com", restoredProfile.caregiverEmail)

        val restoredAlbums = db.diaryAlbumDao().getAllOnce()
        assertEquals(1, restoredAlbums.size)
        assertEquals("Primeiros Sorrisos", restoredAlbums.first().name)

        val restoredDiaries = db.diaryDao().getAllOnce()
        assertEquals(1, restoredDiaries.size)
        val restoredDiary = restoredDiaries.first()
        assertEquals("Primeiro sorriso do Athilla", restoredDiary.title)
        assertEquals(restoredAlbums.first().id, restoredDiary.albumId)

        val restoredCovers = db.diaryMonthCoverDao().getAllOnce()
        assertEquals(1, restoredCovers.size)
        assertEquals("2026-12", restoredCovers.first().monthKey)

        assertEquals(1, db.routineDao().getAllOnce().size)
        assertEquals(1, db.growthDao().getAllOnce().size)
        assertEquals(1, db.healthDao().getAllOnce().size)
        assertEquals(1, db.milestoneDao().getAllOnce().size)
        assertEquals(1, db.agendaDao().getAllOnce().size)
        assertEquals(1, db.vaccineDao().getAllOnce().size)
        assertEquals(1, db.savingsDao().getAllOnce().size)
        assertEquals(1, db.medicationReminderDao().getAllOnce().size)

        // Verify ALL settings & history restored
        val restoredSettings = settingsStore.current()
        assertEquals("mae.athilla@example.com", restoredSettings.backupEmail)
        assertEquals(NotificationSoundOption.CAIXINHA, restoredSettings.globalSound)
        assertEquals(2, restoredSettings.leadTimeDays)
        assertEquals(10, restoredSettings.reminderHour)
        assertTrue(restoredSettings.lastRestoreMillis > 0L)

        // Verify EVERY record-to-photo/video URI relationship points to an existing file with identical bytes!
        fun assertUriBytesMatch(uriStr: String?, expected: ByteArray) {
            assertNotNull("Expected non-null restored URI", uriStr)
            val file = File(Uri.parse(uriStr).path!!)
            assertTrue("Restored media file must exist: ${file.absolutePath}", file.exists())
            assertArrayEquals("Restored media bytes must match byte-for-byte", expected, file.readBytes())
        }

        assertUriBytesMatch(restoredProfile.photoUri, profilePhotoBytes)
        assertUriBytesMatch(restoredDiary.photoUri, diaryMainPhotoBytes)
        assertUriBytesMatch(restoredDiary.videoUri, diaryVideoBytes)
        val restoredExtras = DiaryMediaStore.parseExtraUris(restoredDiary.extraPhotoUris)
        assertEquals(1, restoredExtras.size)
        assertUriBytesMatch(restoredExtras.first(), diaryExtraPhotoBytes)
        assertUriBytesMatch(restoredCovers.first().mainPhotoUri, monthCoverBytes)
        assertUriBytesMatch(db.milestoneDao().getAllOnce().first().photoUri, milestonePhotoBytes)

        externalZip.delete()
        Unit
    }

    @Test
    fun unencryptedBackupRoundTripAndSha256IntegrityCheck(): Unit = runBlocking {
        val mediaDir = File(context.filesDir, "diary_media").apply { mkdirs() }
        val photoBytes = "ATHILLA_UNENCRYPTED_PHOTO_TEST".toByteArray()
        val photoFile = File(mediaDir, "img_plain.jpg").apply { writeBytes(photoBytes) }

        db.babyProfileDao().upsertProfile(
            BabyProfileEntity(name = "Athilla", photoUri = Uri.fromFile(photoFile).toString())
        )
        db.diaryDao().upsert(
            DiaryEntryEntity(
                title = "Banho quentinho",
                content = "Adorou a água morna!",
                dateMillis = 1_798_000_000_000L,
                photoUri = Uri.fromFile(photoFile).toString()
            )
        )

        val generated = LocalBackupManager.generateCompleteBackupFile(
            context = context,
            db = db,
            settingsStore = settingsStore,
            password = null
        ).getOrThrow()

        assertFalse(generated.encrypted)
        assertTrue(generated.preview.integrityVerified)

        val externalZip = File(context.cacheDir, "plain_backup.zip")
        LocalBackupManager.copyBackupFileToUri(context, generated.file, Uri.fromFile(externalZip)).getOrThrow()

        // Wipe clean and restore
        db.clearAllTables()
        mediaDir.deleteRecursively()

        val restored = LocalBackupManager.restoreBackupZip(
            context = context,
            db = db,
            settingsStore = settingsStore,
            sourceUri = Uri.fromFile(externalZip),
            password = null
        ).getOrThrow()

        assertEquals(1, restored.diaryCount)
        assertEquals(1, restored.mediaFileCount)
        val diary = db.diaryDao().getAllOnce().first()
        val restoredFile = File(Uri.parse(diary.photoUri!!).path!!)
        assertTrue(restoredFile.exists())
        assertArrayEquals(photoBytes, restoredFile.readBytes())

        externalZip.delete()
        Unit
    }
}
