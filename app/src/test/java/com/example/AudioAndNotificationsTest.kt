package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioManager
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AgendaCategory
import com.example.data.local.AgendaEventEntity
import com.example.data.local.AppSettings
import com.example.data.local.AppSettingsStore
import com.example.data.local.AthillaDatabase
import com.example.data.local.BabyProfileEntity
import com.example.data.local.DiaryCategory
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.MedicationReminderEntity
import com.example.data.local.NotificationCategory
import com.example.data.local.NotificationSoundOption
import com.example.data.local.VaccineEntity
import com.example.notifications.AthillaNotificationManager
import com.example.notifications.AthillaNotificationReceiver
import com.example.notifications.BootRescheduleReceiver
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaPlayer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * Comprehensive verification of Athilla's audio assets, Play preview lifecycle,
 * Android NotificationChannel sound binding & migration, and app-closed/reboot delivery.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioAndNotificationsTest {

    private lateinit var app: Application
    private lateinit var context: Context
    private lateinit var db: AthillaDatabase
    private lateinit var settingsStore: AppSettingsStore

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        db = Room.inMemoryDatabaseBuilder(context, AthillaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        settingsStore = AppSettingsStore(context)
        AthillaNotificationManager.stopSoundPreview()

        // Ensure runtime notification permission & media volume for tests
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val audioManager = context.getSystemService(AudioManager::class.java)
        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, 10, 0)

        // Allow ShadowMediaPlayer to prepare/play any real file or resource URI in JVM test
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(1200, 10) }
    }

    @After
    fun tearDown() {
        AthillaNotificationManager.stopSoundPreview()
        db.close()
    }

    @Test
    fun allFourCustomWavResourcesExistAreValid44kHzPcmAndGenuinelyAudible() {
        val customOptions = listOf(
            NotificationSoundOption.SININHO,
            NotificationSoundOption.ESTRELINHA,
            NotificationSoundOption.CAIXINHA,
            NotificationSoundOption.CLASSICO
        )

        customOptions.forEach { option ->
            val rawId = AthillaNotificationManager.rawResIdFor(option)
            assertNotNull("rawResId missing for ${option.id}", rawId)

            val bytes = context.resources.openRawResource(rawId!!).use { it.readBytes() }
            assertTrue("WAV too small for ${option.id}: ${bytes.size}", bytes.size > 44_000)

            // Validate RIFF/WAVE header
            val riff = String(bytes, 0, 4, Charsets.US_ASCII)
            val wave = String(bytes, 8, 4, Charsets.US_ASCII)
            assertEquals("RIFF header mismatch for ${option.id}", "RIFF", riff)
            assertEquals("WAVE header mismatch for ${option.id}", "WAVE", wave)

            val header = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
            val audioFormat = header.getShort(20).toInt()
            val numChannels = header.getShort(22).toInt()
            val sampleRate = header.getInt(24)
            val bitsPerSample = header.getShort(34).toInt()

            assertEquals("Must be PCM (format=1) for ${option.id}", 1, audioFormat)
            assertEquals("Must be mono for ${option.id}", 1, numChannels)
            assertEquals("Must be 44100 Hz for ${option.id}", 44100, sampleRate)
            assertEquals("Must be 16-bit for ${option.id}", 16, bitsPerSample)

            // Verify actual non-zero audible PCM waveform (prevents regression to silent WAVs)
            val pcm = ByteBuffer.wrap(bytes, 44, bytes.size - 44).order(ByteOrder.LITTLE_ENDIAN)
            var peak = 0
            while (pcm.remaining() >= 2) {
                val sample = abs(pcm.short.toInt())
                if (sample > peak) peak = sample
            }
            assertTrue(
                "WAV ${option.id} must be genuinely audible (peak=$peak, expected >= 20000)",
                peak >= 20_000
            )
        }
    }

    @Test
    fun soundUrisAndPreviewPlaybackLifecycleWorkForAllSixOptions() {
        // Check URIs for all 6 options
        listOf(
            NotificationSoundOption.SININHO,
            NotificationSoundOption.ESTRELINHA,
            NotificationSoundOption.CAIXINHA,
            NotificationSoundOption.CLASSICO
        ).forEach { opt ->
            val uri = AthillaNotificationManager.soundUriFor(context, opt)
            assertNotNull("Custom sound URI must not be null for ${opt.id}", uri)
            assertTrue(
                "Expected android.resource URI for ${opt.id}, got $uri",
                uri.toString().startsWith("android.resource://${context.packageName}/")
            )
        }
        assertNotNull(
            "Default sound URI should resolve",
            AthillaNotificationManager.soundUriFor(context, NotificationSoundOption.DEFAULT)
        )
        assertNull(
            "Silent sound must return null URI",
            AthillaNotificationManager.soundUriFor(context, NotificationSoundOption.SILENT)
        )

        // Play & toggle each audible option
        listOf(
            NotificationSoundOption.SININHO,
            NotificationSoundOption.ESTRELINHA,
            NotificationSoundOption.CAIXINHA,
            NotificationSoundOption.CLASSICO,
            NotificationSoundOption.DEFAULT
        ).forEach { opt ->
            val res = AthillaNotificationManager.previewSound(context, opt)
            assertTrue("Expected playback to start for ${opt.id}: ${res.message}", res.started)
            assertEquals(opt, AthillaNotificationManager.playingSound.value)
            assertFalse(res.deviceVolumeZero)

            // Tapping same option again stops playback cleanly
            val stopRes = AthillaNotificationManager.previewSound(context, opt)
            assertFalse("Second tap should stop playback for ${opt.id}", stopRes.started)
            assertNull(AthillaNotificationManager.playingSound.value)
        }

        // Silent option reports clearly without starting MediaPlayer
        val silentRes = AthillaNotificationManager.previewSound(context, NotificationSoundOption.SILENT)
        assertTrue(silentRes.started)
        assertTrue(silentRes.isSilent)
        assertNull(AthillaNotificationManager.playingSound.value)
    }

    @Test
    fun notificationChannelsBindSelectedSoundMigrateSafelyAndPreserveUserPreferences() {
        val nm = context.getSystemService(NotificationManager::class.java)!!

        // 1. Configure distinct sounds across categories
        val initialSettings = AppSettings(
            notificationsEnabled = true,
            globalSound = NotificationSoundOption.SININHO,
            vaccinesSound = NotificationSoundOption.CAIXINHA,
            agendaSound = NotificationSoundOption.CLASSICO,
            medicationsSound = NotificationSoundOption.ESTRELINHA,
            specialDatesSound = NotificationSoundOption.DEFAULT,
            vibrationEnabled = true
        )

        val vacChannelId = AthillaNotificationManager.ensureChannel(context, NotificationCategory.VACCINES, initialSettings)
        val agChannelId = AthillaNotificationManager.ensureChannel(context, NotificationCategory.AGENDA, initialSettings)
        val medChannelId = AthillaNotificationManager.ensureChannel(context, NotificationCategory.MEDICATIONS, initialSettings)
        val datChannelId = AthillaNotificationManager.ensureChannel(context, NotificationCategory.SPECIAL_DATES, initialSettings)

        assertTrue("Channel ID must include r2 revision", vacChannelId.endsWith("_r2"))
        assertEquals(
            AthillaNotificationManager.soundUriFor(context, NotificationSoundOption.CAIXINHA),
            nm.getNotificationChannel(vacChannelId)?.sound
        )
        assertEquals(
            AthillaNotificationManager.soundUriFor(context, NotificationSoundOption.CLASSICO),
            nm.getNotificationChannel(agChannelId)?.sound
        )
        assertEquals(
            AthillaNotificationManager.soundUriFor(context, NotificationSoundOption.ESTRELINHA),
            nm.getNotificationChannel(medChannelId)?.sound
        )
        assertEquals(
            AthillaNotificationManager.soundUriFor(context, NotificationSoundOption.DEFAULT),
            nm.getNotificationChannel(datChannelId)?.sound
        )

        // Simulate user customizing channel non-audio preferences on Vaccines channel
        val existingVacChannel = nm.getNotificationChannel(vacChannelId)!!
        existingVacChannel.enableLights(true)
        existingVacChannel.lightColor = Color.YELLOW
        existingVacChannel.setShowBadge(false)
        existingVacChannel.lockscreenVisibility = Notification.VISIBILITY_PRIVATE

        // 2. Switch Vaccines sound to SININHO -> must create fresh channel, preserve prefs, delete old channel
        val updatedSettings = initialSettings.copy(vaccinesSound = NotificationSoundOption.SININHO)
        val newVacChannelId = AthillaNotificationManager.ensureChannel(context, NotificationCategory.VACCINES, updatedSettings)

        assertNotEquals(vacChannelId, newVacChannelId)
        assertNull("Old channel should be pruned", nm.getNotificationChannel(vacChannelId))
        val migrated = nm.getNotificationChannel(newVacChannelId)
        assertNotNull("New channel must exist", migrated)
        assertEquals(
            AthillaNotificationManager.soundUriFor(context, NotificationSoundOption.SININHO),
            migrated!!.sound
        )
        assertTrue("Lights pref must be preserved", migrated.shouldShowLights())
        assertEquals("Light color must be preserved", Color.YELLOW, migrated.lightColor)
        assertFalse("Badge pref must be preserved", migrated.canShowBadge())
        assertEquals("Lockscreen visibility must be preserved", Notification.VISIBILITY_PRIVATE, migrated.lockscreenVisibility)

        // 3. Switch Vaccines to SILENT without vibration -> channel must have null sound & IMPORTANCE_LOW
        val silentSettings = updatedSettings.copy(
            vaccinesSound = NotificationSoundOption.SILENT,
            vibrationEnabled = false
        )
        val silentChannelId = AthillaNotificationManager.ensureChannel(context, NotificationCategory.VACCINES, silentSettings)
        val silentChannel = nm.getNotificationChannel(silentChannelId)
        assertNotNull(silentChannel)
        assertNull("Silent channel must have null sound", silentChannel!!.sound)
        assertEquals(NotificationManager.IMPORTANCE_LOW, silentChannel.importance)
    }

    @Test
    fun testNotificationAndAppClosedReceiverAndRebootRescheduleWorkEndToEnd(): Unit = runBlocking {
        val nm = context.getSystemService(NotificationManager::class.java)!!
        val shadowNm = shadowOf(nm)

        val settings = AppSettings(
            notificationsEnabled = true,
            vaccinesEnabled = true,
            agendaEnabled = true,
            medicationsEnabled = true,
            specialDatesEnabled = true,
            globalSound = NotificationSoundOption.CAIXINHA,
            vibrationEnabled = true
        )
        settingsStore.update { settings }

        // 1. Test notification button (app open)
        val testRes = AthillaNotificationManager.sendTestNotification(
            context = context,
            settings = settings,
            category = NotificationCategory.VACCINES,
            babyName = "Athilla"
        )
        assertTrue("Test notification must succeed", testRes.isSuccess)
        assertEquals(1, shadowNm.allNotifications.size)
        val expectedChannelId = AthillaNotificationManager.channelIdFor(
            NotificationCategory.VACCINES,
            NotificationSoundOption.CAIXINHA,
            true
        )
        assertEquals(expectedChannelId, shadowNm.allNotifications.first().channelId)

        // 2. Simulate notification broadcast delivered while app is closed (AthillaNotificationReceiver)
        val broadcastIntent = Intent(context, AthillaNotificationReceiver::class.java).apply {
            putExtra(AthillaNotificationManager.EXTRA_CATEGORY, NotificationCategory.MEDICATIONS.key)
            putExtra(AthillaNotificationManager.EXTRA_TITLE, "Medicamento • Athilla")
            putExtra(AthillaNotificationManager.EXTRA_BODY, "Horário de medicamento cadastrado: Vitamina D.")
            putExtra(AthillaNotificationManager.EXTRA_NOTIFICATION_ID, 30_123)
            putExtra(AthillaNotificationManager.EXTRA_IS_DAILY_MEDICATION, true)
            putExtra(AthillaNotificationManager.EXTRA_MED_HOUR, 9)
            putExtra(AthillaNotificationManager.EXTRA_MED_MINUTE, 0)
        }
        AthillaNotificationReceiver().onReceive(context, broadcastIntent)
        val medNotif = shadowNm.getNotification(30_123)
        assertNotNull("Receiver must post notification even when app is closed", medNotif)
        assertEquals(
            AthillaNotificationManager.channelIdFor(
                NotificationCategory.MEDICATIONS,
                NotificationSoundOption.CAIXINHA,
                true
            ),
            medNotif.channelId
        )

        // 3. Populate Room with future reminders & verify rescheduleAll + BootRescheduleReceiver
        val now = System.currentTimeMillis()
        val threeDaysLater = now + 3L * 24 * 60 * 60 * 1000L
        db.babyProfileDao().upsertProfile(
            BabyProfileEntity(id = 1, name = "Athilla", birthDateMillis = now - 10L * 24 * 60 * 60 * 1000L)
        )
        db.vaccineDao().upsert(
            VaccineEntity(
                name = "Pentavalente",
                dose = "1ª dose",
                recommendedAge = "2 meses",
                scheduledDateMillis = threeDaysLater,
                applied = false
            )
        )
        db.agendaDao().upsert(
            AgendaEventEntity(
                title = "Pediatra",
                category = AgendaCategory.CONSULTA,
                dateTimeMillis = threeDaysLater,
                completed = false
            )
        )
        db.medicationReminderDao().upsert(
            MedicationReminderEntity(name = "Vitamina D", hour = 9, minute = 0, enabled = true)
        )
        db.diaryDao().upsert(
            DiaryEntryEntity(
                title = "Batizado",
                content = "Dia muito especial do Athilla",
                category = DiaryCategory.DATAS_ESPECIAIS,
                dateMillis = threeDaysLater
            )
        )

        val status = AthillaNotificationManager.rescheduleAll(context, db, settingsStore)
        assertTrue("Expected scheduled alarms > 0, got ${status.scheduledCount}", status.scheduledCount >= 5)
        assertTrue(status.permissionGranted)
        assertNull(status.errorMessage)

        val alarmManager = context.getSystemService(AlarmManager::class.java)!!
        val scheduledAlarms = shadowOf(alarmManager).scheduledAlarms
        assertTrue("AlarmManager should hold scheduled alarms", scheduledAlarms.isNotEmpty())

        // Verify BootRescheduleReceiver accepts ACTION_BOOT_COMPLETED cleanly without throwing
        val bootIntent = Intent(Intent.ACTION_BOOT_COMPLETED)
        BootRescheduleReceiver().onReceive(context, bootIntent)
    }
}
