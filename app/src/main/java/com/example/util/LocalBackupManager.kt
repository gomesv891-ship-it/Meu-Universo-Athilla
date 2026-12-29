package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.StatFs
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.example.data.local.AgendaEventEntity
import com.example.data.local.AppSettingsStore
import com.example.data.local.AthillaDatabase
import com.example.data.local.BabyProfileEntity
import com.example.data.local.BackupHistoryEntry
import com.example.data.local.DiaryAlbumEntity
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.DiaryMonthCoverEntity
import com.example.data.local.GrowthRecordEntity
import com.example.data.local.HealthRecordEntity
import com.example.data.local.HomeInventoryEntity
import com.example.data.local.MedicationReminderEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.PurchaseHistoryEntity
import com.example.data.local.RoutineRecordEntity
import com.example.data.local.SavingsTransactionEntity
import com.example.data.local.ShoppingItemEntity
import com.example.data.local.VaccineEntity
import com.example.data.local.defaultBirthDateMillis
import com.example.notifications.AthillaNotificationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class LocalMediaItem(
    val file: File,
    val uriString: String,
    val isVideo: Boolean,
    val sizeBytes: Long,
    val lastModifiedMillis: Long
)

data class StorageReport(
    val usedBytes: Long = 0L,
    val mediaBytes: Long = 0L,
    val databaseBytes: Long = 0L,
    val photoCount: Int = 0,
    val videoCount: Int = 0,
    val availableDeviceBytes: Long = 0L,
    val totalDeviceBytes: Long = 0L,
    val mediaFiles: List<LocalMediaItem> = emptyList()
)

data class BackupPreview(
    val createdAtMillis: Long,
    val babyName: String,
    val diaryCount: Int,
    val albumCount: Int = 0,
    val monthCoverCount: Int = 0,
    val routineCount: Int,
    val growthCount: Int,
    val healthCount: Int,
    val milestoneCount: Int,
    val agendaCount: Int,
    val vaccineCount: Int,
    val savingsCount: Int,
    val medicationReminderCount: Int,
    val shoppingCount: Int = 0,
    val mediaFileCount: Int,
    val encrypted: Boolean = false,
    val integrityVerified: Boolean = true,
    val fileSizeBytes: Long = 0L
) {
    val totalRecordsCount: Int
        get() = diaryCount + albumCount + monthCoverCount + routineCount + growthCount +
            healthCount + milestoneCount + agendaCount + vaccineCount + savingsCount +
            medicationReminderCount + shoppingCount
}

data class GeneratedBackupResult(
    val file: File,
    val fileName: String,
    val sizeBytes: Long,
    val exceedsEmailAttachmentLimit: Boolean,
    val encrypted: Boolean,
    val preview: BackupPreview
)

object LocalBackupManager {

    private const val MANIFEST_JSON_NAME = "manifest.json"
    private const val BACKUP_JSON_NAME = "athilla_backup.json"
    private const val BACKUP_ENC_NAME = "athilla_backup.enc"
    private const val MEDIA_DIR_NAME = "diary_media"
    private const val BACKUPS_DIR_NAME = "backups"
    private const val MEDIA_ZIP_PREFIX = "media/"
    private const val BACKUP_SCHEMA_VERSION = 2

    // Typical email provider attachment cap is 20–25 MB; warn above 20 MB
    const val EMAIL_ATTACHMENT_LIMIT_BYTES: Long = 20L * 1024L * 1024L

    private const val PBKDF2_ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val GCM_IV_LENGTH = 12
    private const val GCM_TAG_BITS = 128

    private val videoExtensions = setOf("mp4", "mkv", "mov", "webm", "3gp", "avi")

    private fun mediaDir(context: Context): File =
        File(context.filesDir, MEDIA_DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun backupsDir(context: Context): File =
        File(context.filesDir, BACKUPS_DIR_NAME).apply { if (!exists()) mkdirs() }

    suspend fun inspectStorage(context: Context): StorageReport = withContext(Dispatchers.IO) {
        val dir = mediaDir(context)
        val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }
            ?: emptyList()

        val mediaItems = files.map { file ->
            val ext = file.extension.lowercase()
            val isVideo = ext in videoExtensions || file.name.startsWith("vid_") || file.name.startsWith("cam_vid_")
            LocalMediaItem(
                file = file,
                uriString = Uri.fromFile(file).toString(),
                isVideo = isVideo,
                sizeBytes = file.length(),
                lastModifiedMillis = file.lastModified()
            )
        }

        val mediaBytes = mediaItems.sumOf { it.sizeBytes }
        val dbBase = context.getDatabasePath("athilla_universe.db")
        val dbBytes = listOf(
            dbBase,
            File(dbBase.path + "-wal"),
            File(dbBase.path + "-shm")
        ).filter { it.exists() }.sumOf { it.length() }

        val statFs = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val availableBytes = statFs?.availableBytes ?: 0L
        val totalBytes = statFs?.totalBytes ?: 0L

        StorageReport(
            usedBytes = mediaBytes + dbBytes,
            mediaBytes = mediaBytes,
            databaseBytes = dbBytes,
            photoCount = mediaItems.count { !it.isVideo },
            videoCount = mediaItems.count { it.isVideo },
            availableDeviceBytes = availableBytes,
            totalDeviceBytes = totalBytes,
            mediaFiles = mediaItems
        )
    }

    suspend fun deleteLocalMediaFile(context: Context, file: File): Boolean = withContext(Dispatchers.IO) {
        val dirCanonical = mediaDir(context).canonicalPath
        val targetCanonical = runCatching { file.canonicalPath }.getOrNull() ?: return@withContext false
        if (!targetCanonical.startsWith(dirCanonical + File.separator)) return@withContext false
        file.delete()
    }

    /**
     * Generates a complete, compressed, SHA-256 integrity-verified (and optionally AES-256-GCM
     * password-encrypted) ZIP archive in private app storage ready to send via email or export.
     */
    suspend fun generateCompleteBackupFile(
        context: Context,
        db: AthillaDatabase,
        settingsStore: AppSettingsStore,
        password: String? = null
    ): Result<GeneratedBackupResult> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date(now))
            val fileName = "athilla_backup_$stamp.zip"
            val outDir = backupsDir(context)
            // Keep only the most recent 3 cached backup zips inside internal storage to save space
            outDir.listFiles()
                ?.filter { it.isFile && it.extension.equals("zip", ignoreCase = true) }
                ?.sortedByDescending { it.lastModified() }
                ?.drop(2)
                ?.forEach { it.delete() }

            val outFile = File(outDir, fileName)
            val preview = FileOutputStream(outFile).use { fos ->
                writeBackupArchiveToStream(
                    context = context,
                    db = db,
                    settingsStore = settingsStore,
                    password = password?.takeIf { it.isNotBlank() },
                    outputStream = fos,
                    createdAtMillis = now
                )
            }
            val sizeBytes = outFile.length()
            val finalPreview = preview.copy(fileSizeBytes = sizeBytes)
            val emailTarget = settingsStore.current().backupEmail

            settingsStore.appendBackupHistory(
                BackupHistoryEntry(
                    timestampMillis = now,
                    type = "BACKUP",
                    fileName = fileName,
                    sizeBytes = sizeBytes,
                    encrypted = finalPreview.encrypted,
                    recordsCount = finalPreview.totalRecordsCount,
                    mediaCount = finalPreview.mediaFileCount,
                    emailTarget = emailTarget
                )
            )

            GeneratedBackupResult(
                file = outFile,
                fileName = fileName,
                sizeBytes = sizeBytes,
                exceedsEmailAttachmentLimit = sizeBytes > EMAIL_ATTACHMENT_LIMIT_BYTES,
                encrypted = finalPreview.encrypted,
                preview = finalPreview
            )
        }
    }

    suspend fun copyBackupFileToUri(
        context: Context,
        sourceFile: File,
        targetUri: Uri
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(targetUri)
                ?: error("Não foi possível gravar o backup no local escolhido.")
            out.use { os ->
                FileInputStream(sourceFile).use { fis ->
                    fis.copyTo(os, bufferSize = 32 * 1024)
                }
            }
            sourceFile.length()
        }
    }

    suspend fun exportBackupZip(
        context: Context,
        db: AthillaDatabase,
        settingsStore: AppSettingsStore,
        targetUri: Uri,
        password: String? = null
    ): Result<BackupPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val generated = generateCompleteBackupFile(context, db, settingsStore, password).getOrThrow()
            copyBackupFileToUri(context, generated.file, targetUri).getOrThrow()
            generated.preview
        }
    }

    fun getShareUriForBackup(context: Context, backupFile: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            backupFile
        )
    }

    /**
     * Builds an Android share intent targeted at email clients with recipient, exact required subject
     * "BACKUP COMPLETO — ATHILLA", descriptive body, and the FileProvider ZIP attachment.
     */
    fun buildEmailBackupIntent(
        context: Context,
        backup: GeneratedBackupResult,
        recipientEmail: String
    ): Intent {
        val uri = getShareUriForBackup(context, backup.file)
        val dateText = DateUtils.formatDayMonthYear(backup.preview.createdAtMillis)
        val encText = if (backup.encrypted) "Protegido com senha (AES-256)" else "Sem senha"
        val body = buildString {
            appendLine("Backup completo do aplicativo Athilla — Meu Pequeno Universo.")
            appendLine()
            appendLine("• Data: $dateText")
            appendLine("• Tamanho do arquivo: ${formatByteSize(backup.sizeBytes)}")
            appendLine("• Registros salvos: ${backup.preview.totalRecordsCount}")
            appendLine("• Fotos e vídeos incluídos: ${backup.preview.mediaFileCount}")
            appendLine("• Proteção: $encText")
            appendLine()
            appendLine("Para restaurar em outro celular, baixe o arquivo ZIP anexo e abra: Perfil → Configurações → Backup e restauração → Restaurar backup.")
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            if (recipientEmail.isNotBlank()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(recipientEmail.trim()))
            }
            putExtra(Intent.EXTRA_SUBJECT, "BACKUP COMPLETO — ATHILLA")
            putExtra(Intent.EXTRA_TEXT, body)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Enviar backup completo por e-mail")
    }

    fun buildOtherShareIntent(
        context: Context,
        backup: GeneratedBackupResult
    ): Intent {
        val uri = getShareUriForBackup(context, backup.file)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_SUBJECT, "BACKUP COMPLETO — ATHILLA")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Compartilhar backup do Athilla")
    }

    private suspend fun writeBackupArchiveToStream(
        context: Context,
        db: AthillaDatabase,
        settingsStore: AppSettingsStore,
        password: String?,
        outputStream: java.io.OutputStream,
        createdAtMillis: Long
    ): BackupPreview {
        val dir = mediaDir(context)
        val referencedFiles = linkedMapOf<String, File>()

        fun encodeMediaUri(uriStr: String?): String? {
            if (uriStr.isNullOrBlank()) return null
            val parsed = Uri.parse(uriStr)
            if (parsed.scheme == "file") {
                val file = File(parsed.path ?: "")
                if (file.exists() && file.isFile) {
                    referencedFiles[file.name] = file
                    return "$MEDIA_ZIP_PREFIX${file.name}"
                }
            }
            return uriStr
        }

        fun encodeExtraUris(encoded: String): String {
            return DiaryMediaStore.parseExtraUris(encoded)
                .mapNotNull { encodeMediaUri(it) }
                .joinToString("|")
        }

        // Capture every single file in diary_media so no local photo/video is left behind
        dir.listFiles()?.filter { it.isFile }?.sortedBy { it.name }?.forEach { file ->
            referencedFiles[file.name] = file
        }

        val profile = db.babyProfileDao().getProfileOnce() ?: BabyProfileEntity()
        val routines = db.routineDao().getAllOnce()
        val diaries = db.diaryDao().getAllOnce()
        val albums = db.diaryAlbumDao().getAllOnce()
        val monthCovers = db.diaryMonthCoverDao().getAllOnce()
        val growth = db.growthDao().getAllOnce()
        val health = db.healthDao().getAllOnce()
        val milestones = db.milestoneDao().getAllOnce()
        val agenda = db.agendaDao().getAllOnce()
        val vaccines = db.vaccineDao().getAllOnce()
        val savings = db.savingsDao().getAllOnce()
        val medReminders = db.medicationReminderDao().getAllOnce()
        val shoppingItems = db.shoppingItemDao().getAllOnce()
        val homeInventory = db.homeInventoryDao().getAllOnce()
        val purchaseHistory = db.purchaseHistoryDao().getAllOnce()

        val rootJson = JSONObject().apply {
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("appName", "Athilla - Meu Pequeno Universo")
            put("createdAtMillis", createdAtMillis)
            put("settings", settingsStore.toJson())

            put("babyProfile", JSONObject().apply {
                put("id", profile.id)
                put("name", profile.name)
                put("subtitle", profile.subtitle)
                put("birthDateMillis", profile.birthDateMillis)
                put("photoUri", encodeMediaUri(profile.photoUri) ?: JSONObject.NULL)
                put("bloodType", profile.bloodType)
                put("pediatricianName", profile.pediatricianName)
                put("pediatricianPhone", profile.pediatricianPhone)
                put("savingsGoalCents", profile.savingsGoalCents)
                put("notificationsEnabled", profile.notificationsEnabled)
                put("caregiverName", profile.caregiverName)
                put("caregiverRelation", profile.caregiverRelation)
                put("caregiverPhone", profile.caregiverPhone)
                put("caregiverEmail", profile.caregiverEmail)
            })

            put("routineRecords", JSONArray().apply {
                routines.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("type", r.type)
                        put("timestampMillis", r.timestampMillis)
                        put("durationMinutes", r.durationMinutes)
                        put("volumeMl", r.volumeMl)
                        put("subtype", r.subtype)
                        put("notes", r.notes)
                        put("mealCategory", r.mealCategory)
                        put("foodName", r.foodName)
                        put("quantity", r.quantity)
                        put("quantityUnit", r.quantityUnit)
                        put("breastfeedingMode", r.breastfeedingMode)
                        put("offeredVolumeMl", r.offeredVolumeMl)
                        put("reactions", r.reactions)
                    })
                }
            })

            put("diaryEntries", JSONArray().apply {
                diaries.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("title", d.title)
                        put("content", d.content)
                        put("dateMillis", d.dateMillis)
                        put("mood", d.mood)
                        put("photoUri", encodeMediaUri(d.photoUri) ?: JSONObject.NULL)
                        put("category", d.category)
                        put("albumId", d.albumId ?: JSONObject.NULL)
                        put("videoUri", encodeMediaUri(d.videoUri) ?: JSONObject.NULL)
                        put("extraPhotoUris", encodeExtraUris(d.extraPhotoUris))
                        put("isFavorite", d.isFavorite)
                        put("createdAtMillis", d.createdAtMillis)
                    })
                }
            })

            put("diaryAlbums", JSONArray().apply {
                albums.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("name", a.name)
                        put("coverPhotoUri", encodeMediaUri(a.coverPhotoUri) ?: JSONObject.NULL)
                        put("createdAtMillis", a.createdAtMillis)
                    })
                }
            })

            put("diaryMonthCovers", JSONArray().apply {
                monthCovers.forEach { c ->
                    put(JSONObject().apply {
                        put("monthKey", c.monthKey)
                        put("title", c.title)
                        put("dateMillis", c.dateMillis)
                        put("description", c.description)
                        put("mainPhotoUri", encodeMediaUri(c.mainPhotoUri) ?: JSONObject.NULL)
                        put("extraPhotoUris", encodeExtraUris(c.extraPhotoUris))
                    })
                }
            })

            put("growthRecords", JSONArray().apply {
                growth.forEach { g ->
                    put(JSONObject().apply {
                        put("id", g.id)
                        put("dateMillis", g.dateMillis)
                        put("weightKg", g.weightKg)
                        put("heightCm", g.heightCm)
                        put("headCircumferenceCm", g.headCircumferenceCm)
                        put("notes", g.notes)
                    })
                }
            })

            put("healthRecords", JSONArray().apply {
                health.forEach { h ->
                    put(JSONObject().apply {
                        put("id", h.id)
                        put("category", h.category)
                        put("title", h.title)
                        put("details", h.details)
                        put("doctorOrDosage", h.doctorOrDosage)
                        put("dateMillis", h.dateMillis)
                        put("resolved", h.resolved)
                    })
                }
            })

            put("milestones", JSONArray().apply {
                milestones.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("title", m.title)
                        put("category", m.category)
                        put("description", m.description)
                        put("dateMillis", m.dateMillis)
                        put("photoUri", encodeMediaUri(m.photoUri) ?: JSONObject.NULL)
                    })
                }
            })

            put("agendaEvents", JSONArray().apply {
                agenda.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("title", e.title)
                        put("category", e.category)
                        put("dateTimeMillis", e.dateTimeMillis)
                        put("location", e.location)
                        put("notes", e.notes)
                        put("completed", e.completed)
                    })
                }
            })

            put("vaccines", JSONArray().apply {
                vaccines.forEach { v ->
                    put(JSONObject().apply {
                        put("id", v.id)
                        put("name", v.name)
                        put("dose", v.dose)
                        put("recommendedAge", v.recommendedAge)
                        put("scheduledDateMillis", v.scheduledDateMillis)
                        put("appliedDateMillis", v.appliedDateMillis ?: JSONObject.NULL)
                        put("applied", v.applied)
                        put("lotNumber", v.lotNumber)
                        put("notes", v.notes)
                    })
                }
            })

            put("savingsTransactions", JSONArray().apply {
                savings.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("title", s.title)
                        put("amountCents", s.amountCents)
                        put("dateMillis", s.dateMillis)
                        put("contributor", s.contributor)
                        put("notes", s.notes)
                    })
                }
            })

            put("medicationReminders", JSONArray().apply {
                medReminders.forEach { mr ->
                    put(JSONObject().apply {
                        put("id", mr.id)
                        put("name", mr.name)
                        put("hour", mr.hour)
                        put("minute", mr.minute)
                        put("enabled", mr.enabled)
                        put("notes", mr.notes)
                    })
                }
            })

            put("shoppingItems", JSONArray().apply {
                shoppingItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("category", item.category)
                        put("quantity", item.quantity)
                        put("unit", item.unit)
                        put("estimatedPriceCents", item.estimatedPriceCents)
                        put("notes", item.notes)
                        put("photoUri", encodeMediaUri(item.photoUri) ?: JSONObject.NULL)
                        put("isPurchased", item.isPurchased)
                        put("createdAtMillis", item.createdAtMillis)
                    })
                }
            })

            put("homeInventoryItems", JSONArray().apply {
                homeInventory.forEach { inv ->
                    put(JSONObject().apply {
                        put("id", inv.id)
                        put("name", inv.name)
                        put("category", inv.category)
                        put("quantity", inv.quantity)
                        put("minQuantity", inv.minQuantity)
                        put("unit", inv.unit)
                        put("expirationDateMillis", inv.expirationDateMillis ?: JSONObject.NULL)
                        put("notes", inv.notes)
                        put("photoUri", encodeMediaUri(inv.photoUri) ?: JSONObject.NULL)
                        put("updatedAtMillis", inv.updatedAtMillis)
                    })
                }
            })

            put("purchaseHistory", JSONArray().apply {
                purchaseHistory.forEach { hist ->
                    put(JSONObject().apply {
                        put("id", hist.id)
                        put("productName", hist.productName)
                        put("category", hist.category)
                        put("quantity", hist.quantity)
                        put("unit", hist.unit)
                        put("amountPaidCents", hist.amountPaidCents)
                        put("purchaseDateMillis", hist.purchaseDateMillis)
                        put("notes", hist.notes)
                    })
                }
            })
        }

        val isEncrypted = !password.isNullOrBlank()
        val salt = if (isEncrypted) ByteArray(16).also { SecureRandom().nextBytes(it) } else null
        val secretKey = if (isEncrypted && salt != null) deriveAesKey(password!!, salt) else null

        val rawPayloadBytes = rootJson.toString(2).toByteArray(Charsets.UTF_8)
        val payloadBytesToWrite = if (secretKey != null) encryptBytes(rawPayloadBytes, secretKey) else rawPayloadBytes
        val payloadSha256 = sha256Hex(payloadBytesToWrite)

        val mediaHashes = JSONObject()

        ZipOutputStream(BufferedOutputStream(outputStream)).use { zos ->
            zos.setLevel(Deflater.BEST_COMPRESSION)

            // 1. Write database + settings payload (plain or encrypted)
            val payloadEntryName = if (isEncrypted) BACKUP_ENC_NAME else BACKUP_JSON_NAME
            zos.putNextEntry(ZipEntry(payloadEntryName))
            zos.write(payloadBytesToWrite)
            zos.closeEntry()

            // 2. Write every photo & video file (encrypted if password provided) and compute SHA-256
            referencedFiles.forEach { (safeName, file) ->
                if (file.exists() && file.isFile) {
                    val plainBytes = file.readBytes()
                    val finalBytes = if (secretKey != null) encryptBytes(plainBytes, secretKey) else plainBytes
                    val zipEntryName = if (isEncrypted) "$MEDIA_ZIP_PREFIX$safeName.enc" else "$MEDIA_ZIP_PREFIX$safeName"
                    mediaHashes.put(zipEntryName, sha256Hex(finalBytes))
                    zos.putNextEntry(ZipEntry(zipEntryName))
                    zos.write(finalBytes)
                    zos.closeEntry()
                }
            }

            // 3. Write manifest.json with counts, encryption metadata, and SHA-256 checksums
            val manifest = JSONObject().apply {
                put("schemaVersion", BACKUP_SCHEMA_VERSION)
                put("appName", "Athilla - Meu Pequeno Universo")
                put("createdAtMillis", createdAtMillis)
                put("babyName", profile.name)
                put("encrypted", isEncrypted)
                if (salt != null) {
                    put("encryptionSaltB64", Base64.encodeToString(salt, Base64.NO_WRAP))
                    put("kdfIterations", PBKDF2_ITERATIONS)
                }
                put("payloadEntry", payloadEntryName)
                put("payloadSha256", payloadSha256)
                put("mediaSha256", mediaHashes)
                put("counts", JSONObject().apply {
                    put("diary", diaries.size)
                    put("albums", albums.size)
                    put("monthCovers", monthCovers.size)
                    put("routine", routines.size)
                    put("growth", growth.size)
                    put("health", health.size)
                    put("milestones", milestones.size)
                    put("agenda", agenda.size)
                    put("vaccines", vaccines.size)
                    put("savings", savings.size)
                    put("medicationReminders", medReminders.size)
                    put("shopping", shoppingItems.size + homeInventory.size + purchaseHistory.size)
                    put("mediaFiles", referencedFiles.size)
                })
            }
            zos.putNextEntry(ZipEntry(MANIFEST_JSON_NAME))
            zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }

        return BackupPreview(
            createdAtMillis = createdAtMillis,
            babyName = profile.name,
            diaryCount = diaries.size,
            albumCount = albums.size,
            monthCoverCount = monthCovers.size,
            routineCount = routines.size,
            growthCount = growth.size,
            healthCount = health.size,
            milestoneCount = milestones.size,
            agendaCount = agenda.size,
            vaccineCount = vaccines.size,
            savingsCount = savings.size,
            medicationReminderCount = medReminders.size,
            shoppingCount = shoppingItems.size + homeInventory.size + purchaseHistory.size,
            mediaFileCount = referencedFiles.size,
            encrypted = isEncrypted,
            integrityVerified = true
        )
    }

    /**
     * Validates a backup ZIP without touching local data: verifies structure, checks SHA-256
     * integrity hashes when manifest.json is present, detects password encryption, and returns
     * a complete preview for confirmation.
     */
    suspend fun inspectBackupZip(
        context: Context,
        sourceUri: Uri
    ): Result<BackupPreview> = withContext(Dispatchers.IO) {
        runCatching {
            var manifestJson: JSONObject? = null
            var legacyBackupJson: JSONObject? = null
            val entryHashes = mutableMapOf<String, String>()
            var mediaCount = 0
            var totalBytesRead = 0L

            val rawIn = context.contentResolver.openInputStream(sourceUri)
                ?: error("Não foi possível abrir o arquivo selecionado.")

            ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    if (!entry.isDirectory) {
                        if (entry.name.contains("..")) {
                            error("Arquivo de backup inválido ou inseguro.")
                        }
                        val bytes = readEntryBytes(zis)
                        totalBytesRead += bytes.size
                        when {
                            entry.name == MANIFEST_JSON_NAME -> {
                                manifestJson = JSONObject(bytes.toString(Charsets.UTF_8))
                            }
                            entry.name == BACKUP_JSON_NAME -> {
                                entryHashes[entry.name] = sha256Hex(bytes)
                                legacyBackupJson = JSONObject(bytes.toString(Charsets.UTF_8))
                            }
                            entry.name == BACKUP_ENC_NAME -> {
                                entryHashes[entry.name] = sha256Hex(bytes)
                            }
                            entry.name.startsWith(MEDIA_ZIP_PREFIX) -> {
                                entryHashes[entry.name] = sha256Hex(bytes)
                                mediaCount++
                            }
                        }
                    }
                    zis.closeEntry()
                }
            }

            val manifest = manifestJson
            if (manifest != null) {
                // Verify SHA-256 integrity of payload and every media file!
                val payloadEntry = manifest.optString("payloadEntry", BACKUP_JSON_NAME)
                val expectedPayloadHash = manifest.optString("payloadSha256", "")
                val actualPayloadHash = entryHashes[payloadEntry]
                    ?: error("Arquivo corrompido: dados principais ausentes no ZIP.")
                if (expectedPayloadHash.isNotBlank() && expectedPayloadHash != actualPayloadHash) {
                    error("Falha na verificação de integridade (SHA-256): o arquivo de backup está corrompido ou incompleto.")
                }

                val expectedMediaHashes = manifest.optJSONObject("mediaSha256")
                if (expectedMediaHashes != null) {
                    val keys = expectedMediaHashes.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val expectedHash = expectedMediaHashes.optString(key, "")
                        val actualHash = entryHashes[key]
                            ?: error("Falha de integridade: arquivo de mídia ausente ($key).")
                        if (expectedHash.isNotBlank() && expectedHash != actualHash) {
                            error("Falha de integridade: mídia corrompida ($key).")
                        }
                    }
                }

                val counts = manifest.optJSONObject("counts")
                return@runCatching BackupPreview(
                    createdAtMillis = manifest.optLong("createdAtMillis", 0L),
                    babyName = manifest.optString("babyName", "Athilla"),
                    diaryCount = counts?.optInt("diary", 0) ?: 0,
                    albumCount = counts?.optInt("albums", 0) ?: 0,
                    monthCoverCount = counts?.optInt("monthCovers", 0) ?: 0,
                    routineCount = counts?.optInt("routine", 0) ?: 0,
                    growthCount = counts?.optInt("growth", 0) ?: 0,
                    healthCount = counts?.optInt("health", 0) ?: 0,
                    milestoneCount = counts?.optInt("milestones", 0) ?: 0,
                    agendaCount = counts?.optInt("agenda", 0) ?: 0,
                    vaccineCount = counts?.optInt("vaccines", 0) ?: 0,
                    savingsCount = counts?.optInt("savings", 0) ?: 0,
                    medicationReminderCount = counts?.optInt("medicationReminders", 0) ?: 0,
                    shoppingCount = counts?.optInt("shopping", 0) ?: 0,
                    mediaFileCount = counts?.optInt("mediaFiles", mediaCount) ?: mediaCount,
                    encrypted = manifest.optBoolean("encrypted", false),
                    integrityVerified = true,
                    fileSizeBytes = totalBytesRead
                )
            }

            // Backward compatibility with schema v1 backups without manifest.json
            val json = legacyBackupJson
                ?: error("Arquivo inválido: não é um backup do aplicativo Athilla.")
            val profileObj = json.optJSONObject("babyProfile")
            BackupPreview(
                createdAtMillis = json.optLong("createdAtMillis", 0L),
                babyName = profileObj?.optString("name", "Athilla") ?: "Athilla",
                diaryCount = json.optJSONArray("diaryEntries")?.length() ?: 0,
                albumCount = json.optJSONArray("diaryAlbums")?.length() ?: 0,
                monthCoverCount = json.optJSONArray("diaryMonthCovers")?.length() ?: 0,
                routineCount = json.optJSONArray("routineRecords")?.length() ?: 0,
                growthCount = json.optJSONArray("growthRecords")?.length() ?: 0,
                healthCount = json.optJSONArray("healthRecords")?.length() ?: 0,
                milestoneCount = json.optJSONArray("milestones")?.length() ?: 0,
                agendaCount = json.optJSONArray("agendaEvents")?.length() ?: 0,
                vaccineCount = json.optJSONArray("vaccines")?.length() ?: 0,
                savingsCount = json.optJSONArray("savingsTransactions")?.length() ?: 0,
                medicationReminderCount = json.optJSONArray("medicationReminders")?.length() ?: 0,
                mediaFileCount = mediaCount,
                encrypted = false,
                integrityVerified = true,
                fileSizeBytes = totalBytesRead
            )
        }
    }

    /**
     * Restores all Room tables, private photos/videos, relationships, and settings from a backup ZIP.
     * Validates integrity and decrypts with password (when encrypted) BEFORE modifying existing data!
     */
    suspend fun restoreBackupZip(
        context: Context,
        db: AthillaDatabase,
        settingsStore: AppSettingsStore,
        sourceUri: Uri,
        password: String? = null
    ): Result<BackupPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val stagingDir = File(context.cacheDir, "athilla_restore_${System.currentTimeMillis()}").apply {
                mkdirs()
            }
            var manifestJson: JSONObject? = null
            var payloadRawBytes: ByteArray? = null
            var payloadEntryFound = ""
            val rawMediaEntries = linkedMapOf<String, ByteArray>()
            val entryHashes = mutableMapOf<String, String>()
            var totalBytes = 0L

            try {
                val rawIn = context.contentResolver.openInputStream(sourceUri)
                    ?: error("Não foi possível abrir o arquivo de backup.")

                ZipInputStream(BufferedInputStream(rawIn)).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (!entry.isDirectory) {
                            if (entry.name.contains("..")) {
                                error("Arquivo de backup inválido ou inseguro.")
                            }
                            val bytes = readEntryBytes(zis)
                            totalBytes += bytes.size
                            when {
                                entry.name == MANIFEST_JSON_NAME -> {
                                    manifestJson = JSONObject(bytes.toString(Charsets.UTF_8))
                                }
                                entry.name == BACKUP_JSON_NAME || entry.name == BACKUP_ENC_NAME -> {
                                    payloadRawBytes = bytes
                                    payloadEntryFound = entry.name
                                    entryHashes[entry.name] = sha256Hex(bytes)
                                }
                                entry.name.startsWith(MEDIA_ZIP_PREFIX) -> {
                                    rawMediaEntries[entry.name] = bytes
                                    entryHashes[entry.name] = sha256Hex(bytes)
                                }
                            }
                        }
                        zis.closeEntry()
                    }
                }

                // 1. Validate SHA-256 integrity if manifest exists
                val manifest = manifestJson
                val isEncrypted = manifest?.optBoolean("encrypted", false) == true ||
                    payloadEntryFound == BACKUP_ENC_NAME

                if (manifest != null) {
                    val expectedPayloadHash = manifest.optString("payloadSha256", "")
                    val actualPayloadHash = entryHashes[payloadEntryFound]
                    if (expectedPayloadHash.isNotBlank() && expectedPayloadHash != actualPayloadHash) {
                        error("Falha na verificação de integridade: o arquivo de backup está corrompido.")
                    }
                    val expectedMediaHashes = manifest.optJSONObject("mediaSha256")
                    if (expectedMediaHashes != null) {
                        val keys = expectedMediaHashes.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val expectedHash = expectedMediaHashes.optString(key, "")
                            val actualHash = entryHashes[key]
                            if (expectedHash.isNotBlank() && expectedHash != actualHash) {
                                error("Falha de integridade na mídia do backup ($key).")
                            }
                        }
                    }
                }

                // 2. Decrypt payload & media in staging before touching ANY live data
                val secretKey = if (isEncrypted) {
                    val pwd = password?.takeIf { it.isNotBlank() }
                        ?: error("Este backup é protegido por senha. Digite a senha para restaurar.")
                    val saltB64 = manifest?.optString("encryptionSaltB64", "")
                        ?.takeIf { it.isNotBlank() }
                        ?: error("Metadados de criptografia ausentes no backup.")
                    val iterations = manifest.optInt("kdfIterations", PBKDF2_ITERATIONS)
                    deriveAesKey(pwd, Base64.decode(saltB64, Base64.NO_WRAP), iterations)
                } else {
                    null
                }

                val payloadBytes = payloadRawBytes
                    ?: error("Backup inválido ou corrompido: dados principais ausentes.")

                val jsonString = if (secretKey != null) {
                    try {
                        decryptBytes(payloadBytes, secretKey).toString(Charsets.UTF_8)
                    } catch (_: AEADBadTagException) {
                        error("Senha incorreta para este backup. Nenhum dado foi alterado.")
                    } catch (_: Exception) {
                        error("Não foi possível descriptografar o backup. Verifique a senha.")
                    }
                } else {
                    payloadBytes.toString(Charsets.UTF_8)
                }

                val rootJson = JSONObject(jsonString)

                var extractedMediaCount = 0
                rawMediaEntries.forEach { (entryName, rawBytes) ->
                    val stripped = entryName.removePrefix(MEDIA_ZIP_PREFIX)
                    val targetName = if (isEncrypted && stripped.endsWith(".enc")) {
                        File(stripped.removeSuffix(".enc")).name
                    } else {
                        File(stripped).name
                    }
                    if (targetName.isNotBlank() && !targetName.contains("..")) {
                        val plainMedia = if (secretKey != null) {
                            try {
                                decryptBytes(rawBytes, secretKey)
                            } catch (_: Exception) {
                                error("Falha ao descriptografar mídia ($targetName). Verifique a senha.")
                            }
                        } else {
                            rawBytes
                        }
                        File(stagingDir, targetName).writeBytes(plainMedia)
                        extractedMediaCount++
                    }
                }

                // 3. Swap staged media files into permanent filesDir/diary_media
                val targetMediaDir = mediaDir(context)
                targetMediaDir.listFiles()?.forEach { it.delete() }
                stagingDir.listFiles()?.forEach { staged ->
                    val dest = File(targetMediaDir, staged.name)
                    staged.copyTo(dest, overwrite = true)
                }

                fun decodeMediaUri(raw: String?): String? {
                    if (raw.isNullOrBlank()) return null
                    if (raw.startsWith(MEDIA_ZIP_PREFIX)) {
                        val fileName = File(raw.removePrefix(MEDIA_ZIP_PREFIX)).name
                        val restoredFile = File(targetMediaDir, fileName)
                        return if (restoredFile.exists()) Uri.fromFile(restoredFile).toString() else null
                    }
                    return raw
                }

                fun decodeExtraUris(encoded: String): String {
                    return DiaryMediaStore.parseExtraUris(encoded)
                        .mapNotNull { decodeMediaUri(it) }
                        .joinToString("|")
                }

                fun JSONObject.optNullableString(key: String): String? {
                    if (!has(key) || isNull(key)) return null
                    return optString(key, "").takeIf { it.isNotBlank() }
                }

                fun JSONObject.optNullableLong(key: String): Long? {
                    if (!has(key) || isNull(key)) return null
                    return optLong(key)
                }

                val profileObj = rootJson.optJSONObject("babyProfile")
                val restoredProfile = if (profileObj != null) {
                    BabyProfileEntity(
                        id = 1,
                        name = profileObj.optString("name", "Athilla"),
                        subtitle = profileObj.optString("subtitle", "Meu pequeno universo ♡"),
                        birthDateMillis = profileObj.optLong("birthDateMillis", defaultBirthDateMillis()),
                        photoUri = decodeMediaUri(profileObj.optNullableString("photoUri")),
                        bloodType = profileObj.optString("bloodType", ""),
                        pediatricianName = profileObj.optString("pediatricianName", ""),
                        pediatricianPhone = profileObj.optString("pediatricianPhone", ""),
                        savingsGoalCents = profileObj.optLong("savingsGoalCents", 1_000_000L),
                        notificationsEnabled = profileObj.optBoolean("notificationsEnabled", true),
                        caregiverName = profileObj.optString("caregiverName", ""),
                        caregiverRelation = profileObj.optString("caregiverRelation", "Mamãe / Papai"),
                        caregiverPhone = profileObj.optString("caregiverPhone", ""),
                        caregiverEmail = profileObj.optString("caregiverEmail", "")
                    )
                } else {
                    BabyProfileEntity()
                }

                val routines = parseArray(rootJson, "routineRecords") { o ->
                    val subtype = o.optString("subtype", "")
                    val vol = o.optInt("volumeMl", 0)
                    val type = o.optString("type", "FEEDING")
                    val rawCat = o.optString("mealCategory", "")
                    RoutineRecordEntity(
                        id = o.optLong("id", 0L),
                        type = type,
                        timestampMillis = o.optLong("timestampMillis", 0L),
                        durationMinutes = o.optInt("durationMinutes", 0),
                        volumeMl = vol,
                        subtype = subtype,
                        notes = o.optString("notes", ""),
                        mealCategory = if (type == com.example.data.local.RoutineType.FEEDING) {
                            com.example.data.local.MealCategory.resolveFromLegacy(rawCat, subtype)
                        } else {
                            rawCat
                        },
                        foodName = o.optString("foodName", ""),
                        quantity = o.optDouble("quantity", if (vol > 0) vol.toDouble() else 0.0),
                        quantityUnit = o.optString("quantityUnit", com.example.data.local.MealUnit.ML),
                        breastfeedingMode = o.optString("breastfeedingMode", ""),
                        offeredVolumeMl = o.optInt("offeredVolumeMl", 0),
                        reactions = o.optString("reactions", "")
                    )
                }

                val diaries = parseArray(rootJson, "diaryEntries") { o ->
                    DiaryEntryEntity(
                        id = o.optLong("id", 0L),
                        title = o.optString("title", ""),
                        content = o.optString("content", ""),
                        dateMillis = o.optLong("dateMillis", 0L),
                        mood = o.optString("mood", "Feliz"),
                        photoUri = decodeMediaUri(o.optNullableString("photoUri")),
                        category = o.optString("category", "MOMENTOS"),
                        albumId = o.optNullableLong("albumId"),
                        videoUri = decodeMediaUri(o.optNullableString("videoUri")),
                        extraPhotoUris = decodeExtraUris(o.optString("extraPhotoUris", "")),
                        isFavorite = o.optBoolean("isFavorite", false),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                }

                val albums = parseArray(rootJson, "diaryAlbums") { o ->
                    DiaryAlbumEntity(
                        id = o.optLong("id", 0L),
                        name = o.optString("name", ""),
                        coverPhotoUri = decodeMediaUri(o.optNullableString("coverPhotoUri")),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                }

                val monthCovers = parseArray(rootJson, "diaryMonthCovers") { o ->
                    DiaryMonthCoverEntity(
                        monthKey = o.optString("monthKey", ""),
                        title = o.optString("title", ""),
                        dateMillis = o.optLong("dateMillis", 0L),
                        description = o.optString("description", ""),
                        mainPhotoUri = decodeMediaUri(o.optNullableString("mainPhotoUri")),
                        extraPhotoUris = decodeExtraUris(o.optString("extraPhotoUris", ""))
                    )
                }.filter { it.monthKey.isNotBlank() }

                val growth = parseArray(rootJson, "growthRecords") { o ->
                    GrowthRecordEntity(
                        id = o.optLong("id", 0L),
                        dateMillis = o.optLong("dateMillis", 0L),
                        weightKg = o.optDouble("weightKg", 0.0),
                        heightCm = o.optDouble("heightCm", 0.0),
                        headCircumferenceCm = o.optDouble("headCircumferenceCm", 0.0),
                        notes = o.optString("notes", "")
                    )
                }

                val health = parseArray(rootJson, "healthRecords") { o ->
                    HealthRecordEntity(
                        id = o.optLong("id", 0L),
                        category = o.optString("category", "CONSULTA"),
                        title = o.optString("title", ""),
                        details = o.optString("details", ""),
                        doctorOrDosage = o.optString("doctorOrDosage", ""),
                        dateMillis = o.optLong("dateMillis", 0L),
                        resolved = o.optBoolean("resolved", false)
                    )
                }

                val milestones = parseArray(rootJson, "milestones") { o ->
                    MilestoneEntity(
                        id = o.optLong("id", 0L),
                        title = o.optString("title", ""),
                        category = o.optString("category", "PRIMEIRA_VEZ"),
                        description = o.optString("description", ""),
                        dateMillis = o.optLong("dateMillis", 0L),
                        photoUri = decodeMediaUri(o.optNullableString("photoUri"))
                    )
                }

                val agenda = parseArray(rootJson, "agendaEvents") { o ->
                    AgendaEventEntity(
                        id = o.optLong("id", 0L),
                        title = o.optString("title", ""),
                        category = o.optString("category", "COMPROMISSO"),
                        dateTimeMillis = o.optLong("dateTimeMillis", 0L),
                        location = o.optString("location", ""),
                        notes = o.optString("notes", ""),
                        completed = o.optBoolean("completed", false)
                    )
                }

                val vaccines = parseArray(rootJson, "vaccines") { o ->
                    VaccineEntity(
                        id = o.optLong("id", 0L),
                        name = o.optString("name", ""),
                        dose = o.optString("dose", ""),
                        recommendedAge = o.optString("recommendedAge", ""),
                        scheduledDateMillis = o.optLong("scheduledDateMillis", 0L),
                        appliedDateMillis = o.optNullableLong("appliedDateMillis"),
                        applied = o.optBoolean("applied", false),
                        lotNumber = o.optString("lotNumber", ""),
                        notes = o.optString("notes", "")
                    )
                }

                val savings = parseArray(rootJson, "savingsTransactions") { o ->
                    SavingsTransactionEntity(
                        id = o.optLong("id", 0L),
                        title = o.optString("title", ""),
                        amountCents = o.optLong("amountCents", 0L),
                        dateMillis = o.optLong("dateMillis", 0L),
                        contributor = o.optString("contributor", ""),
                        notes = o.optString("notes", "")
                    )
                }

                val medReminders = parseArray(rootJson, "medicationReminders") { o ->
                    MedicationReminderEntity(
                        id = o.optLong("id", 0L),
                        name = o.optString("name", ""),
                        hour = o.optInt("hour", 8),
                        minute = o.optInt("minute", 0),
                        enabled = o.optBoolean("enabled", true),
                        notes = o.optString("notes", "")
                    )
                }

                val shoppingItems = parseArray(rootJson, "shoppingItems") { o ->
                    ShoppingItemEntity(
                        id = o.optLong("id", 0L),
                        name = o.optString("name", ""),
                        category = o.optString("category", "OUTROS"),
                        quantity = o.optDouble("quantity", 1.0),
                        unit = o.optString("unit", "unidade"),
                        estimatedPriceCents = o.optLong("estimatedPriceCents", 0L),
                        notes = o.optString("notes", ""),
                        photoUri = decodeMediaUri(o.optNullableString("photoUri")),
                        isPurchased = o.optBoolean("isPurchased", false),
                        createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                }

                val homeInventory = parseArray(rootJson, "homeInventoryItems") { o ->
                    HomeInventoryEntity(
                        id = o.optLong("id", 0L),
                        name = o.optString("name", ""),
                        category = o.optString("category", "OUTROS"),
                        quantity = o.optDouble("quantity", 1.0),
                        minQuantity = o.optDouble("minQuantity", 1.0),
                        unit = o.optString("unit", "unidade"),
                        expirationDateMillis = o.optNullableLong("expirationDateMillis"),
                        notes = o.optString("notes", ""),
                        photoUri = decodeMediaUri(o.optNullableString("photoUri")),
                        updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                    )
                }

                val purchaseHistory = parseArray(rootJson, "purchaseHistory") { o ->
                    PurchaseHistoryEntity(
                        id = o.optLong("id", 0L),
                        productName = o.optString("productName", ""),
                        category = o.optString("category", "OUTROS"),
                        quantity = o.optDouble("quantity", 1.0),
                        unit = o.optString("unit", "unidade"),
                        amountPaidCents = o.optLong("amountPaidCents", 0L),
                        purchaseDateMillis = o.optLong("purchaseDateMillis", System.currentTimeMillis()),
                        notes = o.optString("notes", "")
                    )
                }

                // 4. Atomic database replacement
                db.withTransaction {
                    db.babyProfileDao().clearAll()
                    db.routineDao().clearAll()
                    db.diaryDao().clearAll()
                    db.diaryAlbumDao().clearAll()
                    db.diaryMonthCoverDao().clearAll()
                    db.growthDao().clearAll()
                    db.healthDao().clearAll()
                    db.milestoneDao().clearAll()
                    db.agendaDao().clearAll()
                    db.vaccineDao().clearAll()
                    db.savingsDao().clearAll()
                    db.medicationReminderDao().clearAll()
                    db.shoppingItemDao().clearAll()
                    db.homeInventoryDao().clearAll()
                    db.purchaseHistoryDao().clearAll()

                    db.babyProfileDao().upsertProfile(restoredProfile)
                    if (routines.isNotEmpty()) db.routineDao().insertAll(routines)
                    if (albums.isNotEmpty()) db.diaryAlbumDao().insertAll(albums)
                    if (diaries.isNotEmpty()) db.diaryDao().insertAll(diaries)
                    if (monthCovers.isNotEmpty()) db.diaryMonthCoverDao().insertAll(monthCovers)
                    if (growth.isNotEmpty()) db.growthDao().insertAll(growth)
                    if (health.isNotEmpty()) db.healthDao().insertAll(health)
                    if (milestones.isNotEmpty()) db.milestoneDao().insertAll(milestones)
                    if (agenda.isNotEmpty()) db.agendaDao().insertAll(agenda)
                    if (vaccines.isNotEmpty()) db.vaccineDao().insertAll(vaccines)
                    if (savings.isNotEmpty()) db.savingsDao().insertAll(savings)
                    if (medReminders.isNotEmpty()) db.medicationReminderDao().insertAll(medReminders)
                    if (shoppingItems.isNotEmpty()) db.shoppingItemDao().insertAll(shoppingItems)
                    if (homeInventory.isNotEmpty()) db.homeInventoryDao().insertAll(homeInventory)
                    if (purchaseHistory.isNotEmpty()) db.purchaseHistoryDao().insertAll(purchaseHistory)
                }

                rootJson.optJSONObject("settings")?.let { settingsJson ->
                    settingsStore.replace(settingsStore.fromJsonPreservingLock(settingsJson))
                }

                val restoredPreview = BackupPreview(
                    createdAtMillis = rootJson.optLong("createdAtMillis", System.currentTimeMillis()),
                    babyName = restoredProfile.name,
                    diaryCount = diaries.size,
                    albumCount = albums.size,
                    monthCoverCount = monthCovers.size,
                    routineCount = routines.size,
                    growthCount = growth.size,
                    healthCount = health.size,
                    milestoneCount = milestones.size,
                    agendaCount = agenda.size,
                    vaccineCount = vaccines.size,
                    savingsCount = savings.size,
                    medicationReminderCount = medReminders.size,
                    shoppingCount = shoppingItems.size + homeInventory.size + purchaseHistory.size,
                    mediaFileCount = extractedMediaCount,
                    encrypted = isEncrypted,
                    integrityVerified = true,
                    fileSizeBytes = totalBytes
                )

                settingsStore.appendBackupHistory(
                    BackupHistoryEntry(
                        timestampMillis = System.currentTimeMillis(),
                        type = "RESTORE",
                        fileName = sourceUri.lastPathSegment?.substringAfterLast('/') ?: "backup_importado.zip",
                        sizeBytes = totalBytes,
                        encrypted = isEncrypted,
                        recordsCount = restoredPreview.totalRecordsCount,
                        mediaCount = extractedMediaCount,
                        emailTarget = settingsStore.current().backupEmail
                    )
                )

                // 5. Recreate all local notifications on the restored device
                AthillaNotificationManager.rescheduleAll(context, db, settingsStore)

                restoredPreview
            } finally {
                stagingDir.deleteRecursively()
            }
        }
    }

    private fun deriveAesKey(
        password: String,
        salt: ByteArray,
        iterations: Int = PBKDF2_ITERATIONS
    ): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, "AES")
    }

    private fun encryptBytes(plain: ByteArray, key: SecretKeySpec): ByteArray {
        val iv = ByteArray(GCM_IV_LENGTH).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherText = cipher.doFinal(plain)
        return ByteArray(iv.size + cipherText.size).apply {
            System.arraycopy(iv, 0, this, 0, iv.size)
            System.arraycopy(cipherText, 0, this, iv.size, cipherText.size)
        }
    }

    private fun decryptBytes(blob: ByteArray, key: SecretKeySpec): ByteArray {
        if (blob.size <= GCM_IV_LENGTH) error("Bloco criptografado inválido.")
        val iv = blob.copyOfRange(0, GCM_IV_LENGTH)
        val cipherText = blob.copyOfRange(GCM_IV_LENGTH, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(cipherText)
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun <T> parseArray(root: JSONObject, key: String, mapper: (JSONObject) -> T): List<T> {
        val arr = root.optJSONArray(key) ?: return emptyList()
        val result = ArrayList<T>(arr.length())
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { result.add(mapper(it)) }
        }
        return result
    }

    private fun readEntryBytes(zis: ZipInputStream): ByteArray {
        val baos = ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val read = zis.read(buf)
            if (read <= 0) break
            baos.write(buf, 0, read)
        }
        return baos.toByteArray()
    }

    fun formatByteSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "%.1f KB".format(kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return "%.2f MB".format(mb)
        val gb = mb / 1024.0
        return "%.2f GB".format(gb)
    }
}
