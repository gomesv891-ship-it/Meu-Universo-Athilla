package com.example.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.BabyProfileEntity
import com.example.data.local.MedicationReminderEntity
import com.example.data.local.NotificationCategory
import com.example.data.local.NotificationSoundOption
import com.example.notifications.NotificationScheduleStatus
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.CardTopIce
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightMedium
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftSuccess
import com.example.ui.theme.SoftSuccessContainer
import com.example.ui.viewmodel.BackupOperationState
import com.example.util.DateUtils
import com.example.util.DiaryMediaStore
import com.example.util.LocalBackupManager
import com.example.util.StorageReport
import com.example.util.rememberCurrentLocalDateMillis
import kotlinx.coroutines.launch
import java.io.File

private enum class SettingsSection(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tag: String
) {
    NOTIFICATIONS(
        title = "Notificações",
        subtitle = "Vacinas, agenda, medicamentos, datas especiais e sons",
        icon = Icons.Rounded.NotificationsActive,
        tag = "settings_section_notifications"
    ),
    STORAGE_BACKUP(
        title = "Backup e restauração",
        subtitle = "Armazenamento local, e-mail, ZIP criptografado e histórico",
        icon = Icons.Rounded.Storage,
        tag = "settings_section_storage"
    ),
    PRIVACY_SECURITY(
        title = "Privacidade e segurança",
        subtitle = "Bloqueio por biometria ou PIN e permissões do aparelho",
        icon = Icons.Rounded.Security,
        tag = "settings_section_privacy"
    ),
    APPEARANCE(
        title = "Aparência",
        subtitle = "Preferências visuais mantendo a identidade do Athilla",
        icon = Icons.Rounded.Palette,
        tag = "settings_section_appearance"
    ),
    BABY_DATA(
        title = "Dados do bebê",
        subtitle = "Nome, nascimento, foto permanente, tipo sanguíneo e pediatra",
        icon = Icons.Rounded.ChildCare,
        tag = "settings_section_baby"
    ),
    CAREGIVERS(
        title = "Responsáveis",
        subtitle = "Nome, parentesco, contatos e acesso local",
        icon = Icons.Rounded.FamilyRestroom,
        tag = "settings_section_caregivers"
    )
}

@Composable
fun SettingsScreen(
    profile: BabyProfileEntity,
    settings: AppSettings,
    notificationStatus: NotificationScheduleStatus,
    playingSound: NotificationSoundOption?,
    storageReport: StorageReport,
    backupState: BackupOperationState,
    medicationReminders: List<MedicationReminderEntity>,
    onBack: () -> Unit,
    onSaveProfile: (BabyProfileEntity) -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSetAppPin: (String) -> Unit,
    onRefreshNotifications: () -> Unit,
    onSendTestNotification: (NotificationCategory) -> Result<Unit>,
    onPreviewSound: (NotificationSoundOption) -> com.example.notifications.SoundPreviewResult,
    onStopSoundPreview: () -> Unit,
    onSaveMedicationReminder: (MedicationReminderEntity) -> Unit,
    onDeleteMedicationReminder: (MedicationReminderEntity) -> Unit,
    onRefreshStorage: () -> Unit,
    onDeleteMediaFile: (File) -> Unit,
    onSaveBackupEmail: (String) -> Unit,
    onGenerateCompleteBackup: (password: String?) -> Unit,
    onSaveGeneratedBackupToUri: (File, Uri) -> Unit,
    onInspectBackupForRestore: (Uri) -> Unit,
    onConfirmRestoreBackup: (Uri, password: String?) -> Unit,
    onClearBackupState: () -> Unit,
    bottomPadding: PaddingValues
) {
    var activeSection by remember { mutableStateOf<SettingsSection?>(null) }

    BackHandler {
        if (activeSection != null) {
            onStopSoundPreview()
            activeSection = null
        } else {
            onBack()
        }
    }

    val headerTitle = activeSection?.title ?: "Configurações"
    val headerSubtitle = activeSection?.subtitle ?: "Armazenamento local, backup, alertas e privacidade"

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = headerTitle,
            subtitle = headerSubtitle,
            onBack = {
                if (activeSection != null) {
                    onStopSoundPreview()
                    activeSection = null
                } else {
                    onBack()
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 24.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeSection) {
                null -> {
                    // Quick offline badge
                    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(NightRoyal, NightMedium)))
                                    .border(1.5.dp, GoldBright, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = GoldLight, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "100% Local e Privado",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InkNavyDark
                                )
                                Text(
                                    text = "${LocalBackupManager.formatByteSize(storageReport.usedBytes)} usados no celular • ${notificationStatus.scheduledCount} lembretes locais",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkNavyMuted
                                )
                            }
                        }
                    }

                    SettingsSection.entries.forEach { section ->
                        AthillaPearlCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(section.tag),
                            onClick = { activeSection = section }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(CardTopIce)
                                        .border(1.2.dp, GoldBright.copy(alpha = 0.7f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = section.icon,
                                        contentDescription = section.title,
                                        tint = NightRoyal,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = section.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkNavyDark
                                    )
                                    Text(
                                        text = section.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkNavyMuted
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = NightRoyal
                                )
                            }
                        }
                    }
                }

                SettingsSection.NOTIFICATIONS -> SettingsNotificationsSection(
                    babyName = profile.name,
                    settings = settings,
                    status = notificationStatus,
                    playingSound = playingSound,
                    medicationReminders = medicationReminders,
                    onUpdateSettings = onUpdateSettings,
                    onRefreshNotifications = onRefreshNotifications,
                    onSendTestNotification = onSendTestNotification,
                    onPreviewSound = onPreviewSound,
                    onStopSoundPreview = onStopSoundPreview,
                    onSaveMedicationReminder = onSaveMedicationReminder,
                    onDeleteMedicationReminder = onDeleteMedicationReminder
                )

                SettingsSection.STORAGE_BACKUP -> SettingsBackupStorageSection(
                    settings = settings,
                    storageReport = storageReport,
                    backupState = backupState,
                    onRefreshStorage = onRefreshStorage,
                    onDeleteMediaFile = onDeleteMediaFile,
                    onSaveBackupEmail = onSaveBackupEmail,
                    onGenerateCompleteBackup = onGenerateCompleteBackup,
                    onSaveGeneratedBackupToUri = onSaveGeneratedBackupToUri,
                    onInspectBackupForRestore = onInspectBackupForRestore,
                    onConfirmRestoreBackup = onConfirmRestoreBackup,
                    onClearBackupState = onClearBackupState,
                    onRefreshNotifications = onRefreshNotifications
                )

                SettingsSection.PRIVACY_SECURITY -> SettingsPrivacySection(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onSetAppPin = onSetAppPin
                )

                SettingsSection.APPEARANCE -> SettingsAppearanceSection(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )

                SettingsSection.BABY_DATA -> SettingsBabyDataSection(
                    profile = profile,
                    onSaveProfile = onSaveProfile
                )

                SettingsSection.CAREGIVERS -> SettingsCaregiversSection(
                    profile = profile,
                    settings = settings,
                    onSaveProfile = onSaveProfile,
                    onSaveBackupEmail = onSaveBackupEmail
                )
            }
        }
    }
}

@Composable
private fun SettingsPrivacySection(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSetAppPin: (String) -> Unit
) {
    val context = LocalContext.current
    var showPinDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    val cameraGranted = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }

    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Bloqueio do aplicativo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkNavyDark
            )

            SettingsToggleRow(
                title = "Exigir desbloqueio ao abrir o Athilla",
                subtitle = "Protege as memórias e dados do bebê com biometria ou PIN local",
                checked = settings.appLockEnabled,
                testTag = "settings_app_lock_switch",
                onCheckedChange = { enable ->
                    if (enable && !settings.hasPinConfigured) {
                        showPinDialog = true
                    } else {
                        onUpdateSettings { it.copy(appLockEnabled = enable) }
                    }
                }
            )

            SettingsToggleRow(
                title = "Usar biometria do aparelho",
                subtitle = "Digital, reconhecimento facial ou senha do sistema quando disponível",
                checked = settings.useBiometric,
                enabled = settings.appLockEnabled,
                onCheckedChange = { bio -> onUpdateSettings { it.copy(useBiometric = bio) } }
            )

            OutlinedButton(
                onClick = { showPinDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("configure_pin_button")
            ) {
                Text(if (settings.hasPinConfigured) "Alterar PIN de 4 dígitos" else "Definir PIN de 4 dígitos")
            }

            if (!statusBanner.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftSuccessContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = statusBanner!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftSuccess,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }

    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Permissões do aparelho",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkNavyDark
            )
            Text(
                text = "• Fotos e vídeos: o Athilla usa o Seletor Oficial do Android (não solicita acesso amplo à galeria) e copia cada mídia para o armazenamento privado do app.\n" +
                    "• Câmera: ${if (cameraGranted) "Autorizada" else "Solicitada apenas ao fotografar pelo app"}.\n" +
                    "• Dados privados: nenhum dado pessoal é enviado a servidores externos.",
                style = MaterialTheme.typography.bodySmall,
                color = InkNavyMuted
            )
            OutlinedButton(
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    )
                    runCatching { context.startActivity(intent) }
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Gerenciar permissões no Android")
            }
        }
    }

    if (showPinDialog) {
        ConfigurePinDialog(
            onDismiss = { showPinDialog = false },
            onSavePin = { pin ->
                onSetAppPin(pin)
                onUpdateSettings { it.copy(appLockEnabled = true) }
                statusBanner = "PIN salvo e bloqueio do aplicativo ativado!"
                showPinDialog = false
            }
        )
    }
}

@Composable
private fun ConfigurePinDialog(
    onDismiss: () -> Unit,
    onSavePin: (String) -> Unit
) {
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Definir PIN local", color = InkNavyDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { if (it.length <= 4) pin1 = it.filter(Char::isDigit); error = null },
                    label = { Text("PIN de 4 dígitos") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { if (it.length <= 4) pin2 = it.filter(Char::isDigit); error = null },
                    label = { Text("Confirmar PIN") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!error.isNullOrBlank()) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = SoftDanger)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        pin1.length != 4 -> error = "Digite exatamente 4 números."
                        pin1 != pin2 -> error = "Os PINs não conferem."
                        else -> onSavePin(pin1)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
            ) { Text("Salvar PIN") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun SettingsAppearanceSection(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit
) {
    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Apresentação visual",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkNavyDark
            )
            Text(
                text = "Personalize detalhes sutis de exibição preservando o céu estrelado azul-marinho e os detalhes dourados do Athilla.",
                style = MaterialTheme.typography.bodySmall,
                color = InkNavyMuted
            )

            SettingsToggleRow(
                title = "Abrir painel \"Registrar agora\" na tela inicial",
                subtitle = "Exibe os atalhos de rotina prontos para uso ao abrir o aplicativo",
                checked = settings.showQuickRegisterOnStart,
                onCheckedChange = { v -> onUpdateSettings { it.copy(showQuickRegisterOnStart = v) } }
            )

            SettingsToggleRow(
                title = "Brilho estrelado iluminado",
                subtitle = "Realça suavemente as estrelas douradas e nuvens do fundo noturno",
                checked = settings.starrySparkleIntensity,
                onCheckedChange = { v -> onUpdateSettings { it.copy(starrySparkleIntensity = v) } }
            )

            SettingsToggleRow(
                title = "Visualização compacta em listas",
                subtitle = "Reduz margens internas em listas longas para ver mais registros na tela",
                checked = settings.compactCards,
                onCheckedChange = { v -> onUpdateSettings { it.copy(compactCards = v) } }
            )
        }
    }
}

@Composable
private fun SettingsBabyDataSection(
    profile: BabyProfileEntity,
    onSaveProfile: (BabyProfileEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember(profile) { mutableStateOf(profile.name) }
    var subtitle by remember(profile) { mutableStateOf(profile.subtitle) }
    var birthText by remember(profile) { mutableStateOf(DateUtils.formatDayMonthYear(profile.birthDateMillis)) }
    var bloodType by remember(profile) { mutableStateOf(profile.bloodType) }
    var pediatricianName by remember(profile) { mutableStateOf(profile.pediatricianName) }
    var pediatricianPhone by remember(profile) { mutableStateOf(profile.pediatricianPhone) }
    var photoUri by remember(profile) { mutableStateOf(profile.photoUri) }
    var saved by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = DiaryMediaStore.copyMediaToPermanentStorage(context, uri, isVideo = false)
                    .getOrNull() ?: uri.toString()
                photoUri = copied
                onSaveProfile(profile.copy(photoUri = copied))
                saved = true
            }
        }
    }

    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                AsyncImage(
                    model = photoUri ?: R.drawable.img_athilla_header_clean,
                    contentDescription = "Foto do bebê",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, GoldBright, CircleShape)
                )
                IconButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(NightRoyal)
                            .border(1.dp, GoldBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = "Trocar foto", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; saved = false },
                label = { Text("Nome do bebê") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it; saved = false },
                label = { Text("Subtítulo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val todayMillis = rememberCurrentLocalDateMillis()
            val previewBirthMillis = DateUtils.parseDateInput(birthText) ?: profile.birthDateMillis
            val liveAgeText = remember(previewBirthMillis, todayMillis) {
                DateUtils.calculateBabyAgeText(previewBirthMillis, todayMillis)
            }
            OutlinedTextField(
                value = birthText,
                onValueChange = { birthText = it; saved = false },
                label = { Text("Data de nascimento (dd/MM/aaaa)") },
                supportingText = {
                    Text(
                        text = "Idade atual: $liveAgeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = NightRoyal
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bloodType,
                onValueChange = { bloodType = it; saved = false },
                label = { Text("Tipo sanguíneo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pediatricianName,
                onValueChange = { pediatricianName = it; saved = false },
                label = { Text("Pediatra") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = pediatricianPhone,
                onValueChange = { pediatricianPhone = it; saved = false },
                label = { Text("Telefone do pediatra") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            if (saved) {
                Text("Dados do bebê atualizados!", style = MaterialTheme.typography.labelLarge, color = SoftSuccess)
            }

            Button(
                onClick = {
                    val parsedBirth = DateUtils.parseDateInput(birthText) ?: profile.birthDateMillis
                    onSaveProfile(
                        profile.copy(
                            name = name.trim().ifBlank { "Athilla" },
                            subtitle = subtitle.trim().ifBlank { "Meu pequeno universo ♡" },
                            birthDateMillis = parsedBirth,
                            bloodType = bloodType.trim(),
                            pediatricianName = pediatricianName.trim(),
                            pediatricianPhone = pediatricianPhone.trim(),
                            photoUri = photoUri
                        )
                    )
                    saved = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Salvar dados do bebê", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SettingsCaregiversSection(
    profile: BabyProfileEntity,
    settings: AppSettings,
    onSaveProfile: (BabyProfileEntity) -> Unit,
    onSaveBackupEmail: (String) -> Unit
) {
    var caregiverName by remember(profile) { mutableStateOf(profile.caregiverName) }
    var caregiverRelation by remember(profile) { mutableStateOf(profile.caregiverRelation) }
    var caregiverPhone by remember(profile) { mutableStateOf(profile.caregiverPhone) }
    var caregiverEmail by remember(profile, settings.backupEmail) {
        mutableStateOf(profile.caregiverEmail.ifBlank { settings.backupEmail })
    }
    var saved by remember { mutableStateOf(false) }

    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Dados dos responsáveis",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkNavyDark
            )
            Text(
                text = "Armazenados localmente no dispositivo para identificação familiar e envio de backups por e-mail.",
                style = MaterialTheme.typography.bodySmall,
                color = InkNavyMuted
            )

            OutlinedTextField(
                value = caregiverName,
                onValueChange = { caregiverName = it; saved = false },
                label = { Text("Nome da mãe, pai ou responsável") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("caregiver_name_input")
            )
            OutlinedTextField(
                value = caregiverRelation,
                onValueChange = { caregiverRelation = it; saved = false },
                label = { Text("Parentesco (ex: Mamãe, Papai)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = caregiverPhone,
                onValueChange = { caregiverPhone = it; saved = false },
                label = { Text("Telefone de contato") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = caregiverEmail,
                onValueChange = { caregiverEmail = it; saved = false },
                label = { Text("E-mail principal") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("caregiver_email_input")
            )

            if (saved) {
                Text("Dados dos responsáveis salvos!", style = MaterialTheme.typography.labelLarge, color = SoftSuccess)
            }

            Button(
                onClick = {
                    val cleanEmail = caregiverEmail.trim()
                    onSaveProfile(
                        profile.copy(
                            caregiverName = caregiverName.trim(),
                            caregiverRelation = caregiverRelation.trim().ifBlank { "Mamãe / Papai" },
                            caregiverPhone = caregiverPhone.trim(),
                            caregiverEmail = cleanEmail
                        )
                    )
                    if (cleanEmail.isNotBlank() && settings.backupEmail.isBlank()) {
                        onSaveBackupEmail(cleanEmail)
                    }
                    saved = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_caregivers_button")
            ) {
                Text("Salvar responsáveis", fontWeight = FontWeight.Bold)
            }
        }
    }
}
