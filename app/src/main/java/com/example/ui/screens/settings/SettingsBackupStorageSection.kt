package com.example.ui.screens.settings

import android.Manifest
import android.os.Build
import android.util.Patterns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.AppSettings
import com.example.data.local.BackupHistoryEntry
import com.example.notifications.AthillaNotificationManager
import com.example.ui.components.AthillaPearlCard
import com.example.ui.theme.CardDividerBlue
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.CardTopIce
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftDangerContainer
import com.example.ui.theme.SoftSuccess
import com.example.ui.theme.SoftSuccessContainer
import com.example.ui.theme.SoftWarning
import com.example.ui.theme.SoftWarningContainer
import com.example.ui.viewmodel.BackupOperationState
import com.example.util.DateUtils
import com.example.util.GeneratedBackupResult
import com.example.util.LocalBackupManager
import com.example.util.LocalMediaItem
import com.example.util.StorageReport
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsBackupStorageSection(
    settings: AppSettings,
    storageReport: StorageReport,
    backupState: BackupOperationState,
    onRefreshStorage: () -> Unit,
    onDeleteMediaFile: (File) -> Unit,
    onSaveBackupEmail: (String) -> Unit,
    onGenerateCompleteBackup: (password: String?) -> Unit,
    onSaveGeneratedBackupToUri: (File, android.net.Uri) -> Unit,
    onInspectBackupForRestore: (android.net.Uri) -> Unit,
    onConfirmRestoreBackup: (android.net.Uri, password: String?) -> Unit,
    onClearBackupState: () -> Unit,
    onRefreshNotifications: () -> Unit
) {
    val context = LocalContext.current
    var emailInput by remember(settings.backupEmail) { mutableStateOf(settings.backupEmail) }
    var emailFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var showMediaManager by remember { mutableStateOf(false) }
    var showGenerateDialog by remember { mutableStateOf(false) }
    var pendingSaveBackup by remember { mutableStateOf<GeneratedBackupResult?>(null) }
    var restorePassword by remember { mutableStateOf("") }
    var shareInfoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        onRefreshStorage()
    }

    val notificationPermissionAfterRestore = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        onRefreshNotifications()
    }

    // Automatically request notification permission on a newly restored phone (Android 13+)
    LaunchedEffect(backupState) {
        if (backupState is BackupOperationState.Success && backupState.restoredFromBackup) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !AthillaNotificationManager.hasRuntimePermission(context)
            ) {
                notificationPermissionAfterRestore.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val saveLocalBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        val backup = pendingSaveBackup
        if (uri != null && backup != null) {
            onSaveGeneratedBackupToUri(backup.file, uri)
        }
        pendingSaveBackup = null
    }

    val openRestoreZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            restorePassword = ""
            onInspectBackupForRestore(uri)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Local Storage Overview Card
        AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = NightRoyal)
                    Text(
                        text = "Armazenamento local do aparelho",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkNavyDark
                    )
                }

                Text(
                    text = "Todos os registros, fotos e vídeos ficam salvos de forma privada diretamente neste celular, sem depender de nuvem ou internet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavyMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StorageMetricTile(
                        label = "Espaço ocupado",
                        value = LocalBackupManager.formatByteSize(storageReport.usedBytes),
                        modifier = Modifier.weight(1f)
                    )
                    StorageMetricTile(
                        label = "Fotos / Vídeos",
                        value = "${storageReport.photoCount} / ${storageReport.videoCount}",
                        modifier = Modifier.weight(1f)
                    )
                    StorageMetricTile(
                        label = "Livre no celular",
                        value = LocalBackupManager.formatByteSize(storageReport.availableDeviceBytes),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (storageReport.totalDeviceBytes > 0L) {
                    val usedDeviceRatio = ((storageReport.totalDeviceBytes - storageReport.availableDeviceBytes).toFloat() /
                        storageReport.totalDeviceBytes.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { usedDeviceRatio },
                        color = NightRoyal,
                        trackColor = CardDividerBlue.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                OutlinedButton(
                    onClick = {
                        onRefreshStorage()
                        showMediaManager = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("manage_local_media_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Gerenciar fotos e vídeos locais (${storageReport.mediaFiles.size})")
                }
            }
        }

        // 2. Important Uninstall / Device Loss Warning Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SoftWarningContainer,
            border = BorderStroke(1.dp, GoldRich.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = SoftWarning)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Proteja suas memórias com backup local",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkNavyDark
                    )
                    Text(
                        text = "Como os dados ficam salvos apenas no dispositivo, desinstalar o aplicativo ou perder o celular apagará os registros caso você não tenha um backup salvo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyDark.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // 3. Caregiver Email Registration Card
        AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, tint = NightRoyal)
                    Text(
                        text = "E-mail da responsável para backup",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkNavyDark
                    )
                }
                Text(
                    text = "Cadastre seu e-mail para preencher automaticamente o destino ao enviar o backup completo entre celulares.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavyMuted
                )

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = {
                        emailInput = it
                        emailFeedback = null
                    },
                    label = { Text("E-mail da responsável") },
                    placeholder = { Text("exemplo@email.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backup_email_input")
                )

                emailFeedback?.let { (ok, msg) ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (ok) SoftSuccess else SoftDanger
                    )
                }

                Button(
                    onClick = {
                        val trimmed = emailInput.trim()
                        if (trimmed.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
                            emailFeedback = false to "Informe um endereço de e-mail válido."
                        } else {
                            onSaveBackupEmail(trimmed)
                            emailFeedback = true to if (trimmed.isBlank()) {
                                "E-mail removido."
                            } else {
                                "E-mail salvo com sucesso: $trimmed"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_backup_email_button")
                ) {
                    Text("Salvar e-mail", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 4. Generate Complete Backup & Restore Between Phones Card
        AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, tint = NightRoyal)
                    Text(
                        text = "Backup e restauração entre celulares",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkNavyDark
                    )
                }

                Text(
                    text = "Empacota em um único arquivo ZIP comprimido e verificado por SHA-256 todos os dados do bebê, fotos, vídeos, Meu Diário, capas mensais, Linha do Tempo, Rotina, Crescimento, Saúde, Vacinas, Agenda, Poupança e Configurações.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavyMuted
                )

                Button(
                    onClick = { showGenerateDialog = true },
                    enabled = backupState !is BackupOperationState.Busy,
                    colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("generate_complete_backup_button")
                ) {
                    Icon(Icons.Rounded.Archive, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("GERAR BACKUP COMPLETO", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        openRestoreZipLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                    },
                    enabled = backupState !is BackupOperationState.Busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("restore_backup_button")
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("RESTAURAR BACKUP", fontWeight = FontWeight.Bold)
                }

                // Active operation status banner
                when (backupState) {
                    is BackupOperationState.Busy -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardTopIce)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = NightRoyal)
                            Text(backupState.message, style = MaterialTheme.typography.bodySmall, color = InkNavyDark)
                        }
                    }

                    is BackupOperationState.GeneratedReady -> {
                        GeneratedBackupReadyPanel(
                            backup = backupState.backup,
                            registeredEmail = settings.backupEmail,
                            onSendByEmail = {
                                val intent = LocalBackupManager.buildEmailBackupIntent(
                                    context = context,
                                    backup = backupState.backup,
                                    recipientEmail = settings.backupEmail
                                )
                                runCatching { context.startActivity(intent) }
                                    .onSuccess {
                                        shareInfoMessage = "Escolha seu aplicativo de e-mail e confirme o envio do backup."
                                    }
                                    .onFailure {
                                        shareInfoMessage = "Nenhum aplicativo de e-mail encontrado. Salve no aparelho ou compartilhe por outro meio."
                                    }
                            },
                            onSaveLocally = {
                                pendingSaveBackup = backupState.backup
                                saveLocalBackupLauncher.launch(backupState.backup.fileName)
                            },
                            onShareOther = {
                                val intent = LocalBackupManager.buildOtherShareIntent(
                                    context = context,
                                    backup = backupState.backup
                                )
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }

                    is BackupOperationState.Success -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftSuccessContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SoftSuccess)
                                Text(
                                    text = backupState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = SoftSuccess,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    is BackupOperationState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftDangerContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = backupState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftDanger,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    else -> Unit
                }

                if (!shareInfoMessage.isNullOrBlank()) {
                    Text(
                        text = shareInfoMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = NightRoyal
                    )
                }
            }
        }

        // 5. Backup & Restore History Card
        AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = NightRoyal)
                    Text(
                        text = "Histórico de backups",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkNavyDark
                    )
                }

                HistorySummaryRow(
                    label = "Último backup",
                    value = if (settings.lastBackupMillis > 0L) formatDateTime(settings.lastBackupMillis) else "Ainda não realizado"
                )
                HistorySummaryRow(
                    label = "Tamanho do último arquivo",
                    value = if (settings.lastBackupSizeBytes > 0L) LocalBackupManager.formatByteSize(settings.lastBackupSizeBytes) else "—"
                )
                HistorySummaryRow(
                    label = "E-mail cadastrado",
                    value = settings.backupEmail.ifBlank { "Não cadastrado" }
                )
                HistorySummaryRow(
                    label = "Última restauração",
                    value = if (settings.lastRestoreMillis > 0L) formatDateTime(settings.lastRestoreMillis) else "Nenhuma restauração ainda"
                )

                if (settings.backupHistory.isNotEmpty()) {
                    HorizontalDivider(
                        color = CardDividerBlue.copy(alpha = 0.45f),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    settings.backupHistory.take(8).forEach { entry ->
                        BackupHistoryRow(entry)
                    }
                }
            }
        }
    }

    // Dialog: Generate Backup (with optional AES-256 password encryption)
    if (showGenerateDialog) {
        GenerateBackupOptionsDialog(
            onDismiss = { showGenerateDialog = false },
            onConfirmGenerate = { password ->
                showGenerateDialog = false
                shareInfoMessage = null
                onGenerateCompleteBackup(password)
            }
        )
    }

    // Dialog: Explicit Confirmation Before Restoring & Overwriting Local Data
    if (backupState is BackupOperationState.ConfirmRestore) {
        val preview = backupState.preview
        AlertDialog(
            onDismissRequest = onClearBackupState,
            containerColor = CardMidPearl,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Confirmar restauração de backup",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkNavyDark
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftSuccessContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SoftSuccess, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Integridade do arquivo validada (SHA-256).",
                                style = MaterialTheme.typography.labelMedium,
                                color = SoftSuccess
                            )
                        }
                    }

                    Text(
                        text = "Bebê: ${preview.babyName}\n" +
                            "Data do backup: ${if (preview.createdAtMillis > 0L) formatDateTime(preview.createdAtMillis) else "—"}\n" +
                            "Lembranças no Diário: ${preview.diaryCount} (Capas: ${preview.monthCoverCount}, Álbuns: ${preview.albumCount})\n" +
                            "Rotina: ${preview.routineCount} • Crescimento: ${preview.growthCount} • Saúde: ${preview.healthCount}\n" +
                            "Vacinas: ${preview.vaccineCount} • Agenda: ${preview.agendaCount} • Poupança: ${preview.savingsCount}\n" +
                            "Fotos e vídeos incluídos: ${preview.mediaFileCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyDark
                    )

                    if (preview.encrypted) {
                        OutlinedTextField(
                            value = restorePassword,
                            onValueChange = { restorePassword = it },
                            label = { Text("Senha do backup criptografado") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("restore_backup_password_input")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftWarningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Atenção: restaurar este backup substituirá os dados e mídias atuais deste celular. Depois da restauração, seus lembretes locais serão recriados automaticamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkNavyDark,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirmRestoreBackup(
                            backupState.uri,
                            restorePassword.takeIf { preview.encrypted }
                        )
                    },
                    enabled = !preview.encrypted || restorePassword.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                ) {
                    Text("Substituir e restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = onClearBackupState) { Text("Cancelar") }
            }
        )
    }

    // Dialog: Manage Local Photos & Videos
    if (showMediaManager) {
        LocalMediaManagerDialog(
            items = storageReport.mediaFiles,
            onDelete = onDeleteMediaFile,
            onDismiss = { showMediaManager = false }
        )
    }
}

@Composable
private fun GeneratedBackupReadyPanel(
    backup: GeneratedBackupResult,
    registeredEmail: String,
    onSendByEmail: () -> Unit,
    onSaveLocally: () -> Unit,
    onShareOther: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CardTopIce,
        border = BorderStroke(1.2.dp, GoldBright),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = SoftSuccess)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Backup completo pronto!",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = InkNavyDark
                    )
                    Text(
                        text = "${backup.fileName} • ${LocalBackupManager.formatByteSize(backup.sizeBytes)} • ${backup.preview.mediaFileCount} mídias" +
                            if (backup.encrypted) " • Criptografado" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyMuted
                    )
                }
            }

            if (backup.exceedsEmailAttachmentLimit) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftWarningContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Este arquivo ultrapassa o limite comum de anexos de e-mail (20 MB). Recomendamos salvar no aparelho ou compartilhar por outro meio local (ex: transferência direta ou cabo).",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyDark,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Button(
                onClick = onSendByEmail,
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("send_backup_email_button")
            ) {
                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (registeredEmail.isNotBlank()) "Enviar por e-mail ($registeredEmail)" else "Enviar por e-mail",
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSaveLocally,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_backup_local_button")
                ) {
                    Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salvar local")
                }
                OutlinedButton(
                    onClick = onShareOther,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("share_backup_other_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Outro meio")
                }
            }
        }
    }
}

@Composable
private fun GenerateBackupOptionsDialog(
    onDismiss: () -> Unit,
    onConfirmGenerate: (password: String?) -> Unit
) {
    var encryptWithPassword by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Gerar backup completo", color = InkNavyDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "O backup incluirá todos os dados locais, fotos, vídeos e configurações com compressão e verificação de integridade SHA-256.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavyMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = NightRoyal, modifier = Modifier.size(18.dp))
                        Text("Proteger com senha (AES-256)", style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                    }
                    Switch(
                        checked = encryptWithPassword,
                        onCheckedChange = {
                            encryptWithPassword = it
                            errorText = null
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = NightRoyal)
                    )
                }

                if (encryptWithPassword) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorText = null
                        },
                        label = { Text("Senha do backup (mín. 4 caracteres)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorText = null
                        },
                        label = { Text("Confirmar senha") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!errorText.isNullOrBlank()) {
                    Text(errorText!!, style = MaterialTheme.typography.bodySmall, color = SoftDanger)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (encryptWithPassword) {
                        when {
                            password.length < 4 -> errorText = "Use uma senha com pelo menos 4 caracteres."
                            password != confirmPassword -> errorText = "As senhas não coincidem."
                            else -> onConfirmGenerate(password)
                        }
                    } else {
                        onConfirmGenerate(null)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier.testTag("confirm_generate_backup_button")
            ) {
                Text("Gerar ZIP")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun LocalMediaManagerDialog(
    items: List<LocalMediaItem>,
    onDelete: (File) -> Unit,
    onDismiss: () -> Unit
) {
    var pendingDelete by remember { mutableStateOf<LocalMediaItem?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Mídias salvas localmente (${items.size})", color = InkNavyDark) },
        text = {
            if (items.isEmpty()) {
                Text(
                    text = "Nenhuma foto ou vídeo armazenado no diretório privado do aplicativo ainda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavyMuted
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.file.absolutePath }) { item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CardTopIce,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (item.isVideo) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(NightRoyal),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Videocam, contentDescription = null, tint = GoldBright)
                                    }
                                } else {
                                    AsyncImage(
                                        model = item.uriString,
                                        contentDescription = item.file.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (item.isVideo) "Vídeo privado" else "Foto privada",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkNavyDark
                                    )
                                    Text(
                                        text = "${LocalBackupManager.formatByteSize(item.sizeBytes)} • ${DateUtils.formatDayMonthYear(item.lastModifiedMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkNavyMuted
                                    )
                                }
                                IconButton(onClick = { pendingDelete = item }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remover mídia local",
                                        tint = SoftDanger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )

    pendingDelete?.let { media ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = CardMidPearl,
            shape = RoundedCornerShape(22.dp),
            title = { Text("Excluir arquivo local?", color = InkNavyDark) },
            text = {
                Text(
                    "Esta ação apagará permanentemente este arquivo (${LocalBackupManager.formatByteSize(media.sizeBytes)}) do armazenamento privado do aplicativo.",
                    color = InkNavyMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(media.file)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SoftDanger)
                ) { Text("Excluir") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun StorageMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardTopIce,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = InkNavyDark,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkNavyMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HistorySummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkNavyMuted)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = InkNavyDark)
    }
}

@Composable
private fun BackupHistoryRow(entry: BackupHistoryEntry) {
    val isBackup = entry.type == "BACKUP"
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardTopIce,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isBackup) NightRoyal.copy(alpha = 0.12f) else SoftSuccessContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBackup) Icons.Rounded.FolderOpen else Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = if (isBackup) NightRoyal else SoftSuccess,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = (if (isBackup) "Backup gerado" else "Backup restaurado") +
                        if (entry.encrypted) " • Com senha" else "",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkNavyDark
                )
                Text(
                    text = "${formatDateTime(entry.timestampMillis)} • ${LocalBackupManager.formatByteSize(entry.sizeBytes)} • ${entry.mediaCount} mídias",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavyMuted
                )
            }
        }
    }
}

private fun formatDateTime(millis: Long): String {
    return SimpleDateFormat("dd/MM/yyyy 'às' HH:mm", Locale("pt", "BR")).format(Date(millis))
}
