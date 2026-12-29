package com.example.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.MedicationReminderEntity
import com.example.data.local.NotificationCategory
import com.example.data.local.NotificationSoundOption
import com.example.notifications.NotificationScheduleStatus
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsNotificationsSection(
    babyName: String,
    settings: AppSettings,
    status: NotificationScheduleStatus,
    playingSound: NotificationSoundOption?,
    medicationReminders: List<MedicationReminderEntity>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRefreshNotifications: () -> Unit,
    onSendTestNotification: (NotificationCategory) -> Result<Unit>,
    onPreviewSound: (NotificationSoundOption) -> com.example.notifications.SoundPreviewResult,
    onStopSoundPreview: () -> Unit,
    onSaveMedicationReminder: (MedicationReminderEntity) -> Unit,
    onDeleteMedicationReminder: (MedicationReminderEntity) -> Unit
) {
    val context = LocalContext.current
    var feedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var audioFeedbackBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showTimeDialog by remember { mutableStateOf(false) }
    var showSoundDialogForCategory by remember { mutableStateOf<NotificationCategory?>(null) }
    var showGlobalSoundDialog by remember { mutableStateOf(false) }
    var showMedicationDialog by remember { mutableStateOf(false) }
    var editingMedication by remember { mutableStateOf<MedicationReminderEntity?>(null) }

    fun handlePreview(option: NotificationSoundOption) {
        val result = onPreviewSound(option)
        audioFeedbackBanner = (result.started && !result.deviceVolumeZero) to result.message
    }

    DisposableEffect(Unit) {
        onDispose { onStopSoundPreview() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        onRefreshNotifications()
        feedbackBanner = if (granted) {
            true to "Permissão concedida! Os lembretes locais foram agendados."
        } else {
            false to "Permissão negada. Você pode ativar as notificações nas configurações do sistema."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Permission & Native Scheduling Status Card
        AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val allOk = status.permissionGranted && status.notificationsEnabledInSystem
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (allOk) SoftSuccessContainer else SoftWarningContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (allOk) Icons.Rounded.NotificationsActive else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (allOk) SoftSuccess else SoftWarning
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (allOk) "Notificações nativas ativas" else "Permissão de notificação necessária",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkNavyDark
                        )
                        Text(
                            text = if (allOk) {
                                "${status.scheduledCount} lembretes locais agendados (funcionam offline e com o app fechado)"
                            } else {
                                "Autorize as notificações do sistema para receber lembretes de vacinas, agenda, medicamentos e datas especiais."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkNavyMuted
                        )
                    }
                }

                if (!status.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SoftDangerContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = status.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftDanger,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (!allOk) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.permissionGranted) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("request_notification_permission_button")
                            ) {
                                Text("Permitir alertas", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Ajustes Android")
                        }
                    }
                }

                feedbackBanner?.let { (ok, msg) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ok) SoftSuccessContainer else SoftDangerContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (ok) SoftSuccess else SoftDanger,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // 2. Master Toggle & Category Toggles
        AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SettingsToggleRow(
                    title = "Ativar notificações locais",
                    subtitle = "Dispara alertas diretamente no aparelho sem precisar de internet",
                    checked = settings.notificationsEnabled,
                    testTag = "settings_notifications_master_switch",
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.permissionGranted) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        onUpdateSettings { it.copy(notificationsEnabled = enabled) }
                    }
                )

                HorizontalDivider(color = CardDividerBlue.copy(alpha = 0.45f))

                SettingsToggleRow(
                    title = "Vacinas",
                    subtitle = "Ex: \"Está chegando a hora da próxima vacina do $babyName!\"",
                    checked = settings.vaccinesEnabled,
                    enabled = settings.notificationsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(vaccinesEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Agenda e consultas",
                    subtitle = "Ex: \"Você tem um compromisso com $babyName amanhã às 14h.\"",
                    checked = settings.agendaEnabled,
                    enabled = settings.notificationsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(agendaEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Medicamentos cadastrados",
                    subtitle = "Ex: \"Horário de medicamento cadastrado para $babyName.\"",
                    checked = settings.medicationsEnabled,
                    enabled = settings.notificationsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(medicationsEnabled = v) } }
                )
                SettingsToggleRow(
                    title = "Datas especiais e mesversários",
                    subtitle = "Ex: \"Amanhã é um dia especial: mais um mês de $babyName!\"",
                    checked = settings.specialDatesEnabled,
                    enabled = settings.notificationsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(specialDatesEnabled = v) } }
                )
            }
        }

        // 3. Lead Time & Preferred Reminder Time
        AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Antecedência e horário",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkNavyDark
                )

                Text(
                    text = "Avisar com antecedência:",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkNavyMuted
                )

                val leadOptions = listOf(
                    0 to "Somente no dia",
                    1 to "1 dia antes",
                    2 to "2 dias antes",
                    7 to "7 dias antes"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    leadOptions.forEach { (days, label) ->
                        FilterChip(
                            selected = settings.leadTimeDays == days,
                            onClick = { onUpdateSettings { it.copy(leadTimeDays = days) } },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightRoyal,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Horário padrão dos lembretes",
                            style = MaterialTheme.typography.titleSmall,
                            color = InkNavyDark
                        )
                        Text(
                            text = "Usado para vacinas, datas especiais e avisos prévios",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkNavyMuted
                        )
                    }
                    OutlinedButton(
                        onClick = { showTimeDialog = true },
                        modifier = Modifier.height(48.dp).testTag("edit_reminder_time_button")
                    ) {
                        Text(settings.formattedReminderTime(), fontWeight = FontWeight.Bold, color = NightRoyal)
                    }
                }
            }
        }

        // 4. Custom Notification Sounds & Vibration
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
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = NightRoyal)
                    Text(
                        text = "Sons e vibração",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkNavyDark
                    )
                }

                // Global Sound Row
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardTopIce,
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showGlobalSoundDialog = true }
                        .testTag("select_global_sound_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Som principal do Athilla", style = MaterialTheme.typography.labelMedium, color = InkNavyMuted)
                            Text(
                                text = settings.globalSound.label,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = InkNavyDark
                            )
                        }
                        val isPlayingGlobal = playingSound == settings.globalSound
                        IconButton(
                            onClick = { handlePreview(settings.globalSound) },
                            modifier = Modifier.testTag("preview_global_sound_button")
                        ) {
                            Icon(
                                imageVector = if (isPlayingGlobal) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlayingGlobal) "Parar prévia do som" else "Ouvir prévia do som",
                                tint = if (isPlayingGlobal) SoftDanger else NightRoyal
                            )
                        }
                    }
                }

                // Live audio playback status banner
                val activePlaybackText = when {
                    playingSound != null -> true to "Reproduzindo agora: ${playingSound.label}..."
                    else -> audioFeedbackBanner
                }
                activePlaybackText?.let { (ok, msg) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ok) SoftSuccessContainer else SoftWarningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (ok) SoftSuccess else SoftWarning,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Per-category custom sounds
                Text(
                    text = "Som por categoria (opcional):",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkNavyMuted
                )
                NotificationCategory.entries.forEach { cat ->
                    val effective = settings.soundFor(cat)
                    val isCustom = when (cat) {
                        NotificationCategory.VACCINES -> settings.vaccinesSound != null
                        NotificationCategory.AGENDA -> settings.agendaSound != null
                        NotificationCategory.MEDICATIONS -> settings.medicationsSound != null
                        NotificationCategory.SPECIAL_DATES -> settings.specialDatesSound != null
                    }
                    val isPlayingCat = playingSound == effective
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSoundDialogForCategory = cat }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.title, style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                            Text(
                                text = if (isCustom) effective.label else "${effective.label} (padrão)",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted
                            )
                        }
                        IconButton(onClick = { handlePreview(effective) }) {
                            Icon(
                                imageVector = if (isPlayingCat) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlayingCat) "Parar som de ${cat.title}" else "Ouvir som de ${cat.title}",
                                tint = if (isPlayingCat) SoftDanger else NightRoyal
                            )
                        }
                    }
                }

                HorizontalDivider(color = CardDividerBlue.copy(alpha = 0.45f))

                SettingsToggleRow(
                    title = "Vibração nas notificações",
                    subtitle = "Vibra suavemente ao exibir lembretes",
                    checked = settings.vibrationEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(vibrationEnabled = v) } }
                )

                // Test Notification Buttons
                Text(
                    text = "Testar notificação nativa agora:",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkNavyMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotificationCategory.entries.forEach { cat ->
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !status.permissionGranted) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val res = onSendTestNotification(cat)
                                    feedbackBanner = res.fold(
                                        onSuccess = { true to "Notificação de teste (${cat.title}) enviada!" },
                                        onFailure = { false to (it.message ?: "Não foi possível enviar o teste.") }
                                    )
                                }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("test_notification_${cat.key}_button")
                        ) {
                            Text("Testar ${cat.title}")
                        }
                    }
                }
            }
        }

        // 5. User-Registered Medication Schedules (Strictly NO medical/dose recommendations)
        AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Horários de medicamentos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkNavyDark
                        )
                        Text(
                            text = "Lembra apenas os horários cadastrados pelos responsáveis, sem sugerir doses ou tratamentos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkNavyMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            editingMedication = null
                            showMedicationDialog = true
                        },
                        modifier = Modifier.testTag("add_medication_reminder_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(NightRoyal),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Adicionar horário", tint = GoldBright)
                        }
                    }
                }

                if (medicationReminders.isEmpty()) {
                    Text(
                        text = "Nenhum horário cadastrado ainda. Toque em + para registrar um lembrete diário.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyMuted
                    )
                } else {
                    medicationReminders.forEach { med ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CardTopIce,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        editingMedication = med
                                        showMedicationDialog = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${"%02d:%02d".format(med.hour, med.minute)} • ${med.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = InkNavyDark
                                    )
                                    if (med.notes.isNotBlank()) {
                                        Text(
                                            text = med.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkNavyMuted
                                        )
                                    }
                                }
                                Switch(
                                    checked = med.enabled,
                                    onCheckedChange = { active ->
                                        onSaveMedicationReminder(med.copy(enabled = active))
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = NightRoyal)
                                )
                                IconButton(onClick = { onDeleteMedicationReminder(med) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Excluir lembrete de medicamento",
                                        tint = SoftDanger
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTimeDialog) {
        ReminderTimeDialog(
            initialHour = settings.reminderHour,
            initialMinute = settings.reminderMinute,
            onDismiss = { showTimeDialog = false },
            onSave = { h, m ->
                onUpdateSettings { it.copy(reminderHour = h, reminderMinute = m) }
                showTimeDialog = false
            }
        )
    }

    if (showGlobalSoundDialog) {
        SoundPickerDialog(
            title = "Som principal das notificações",
            selected = settings.globalSound,
            playingSound = playingSound,
            allowFollowGlobal = false,
            onPreview = { option ->
                val result = onPreviewSound(option)
                audioFeedbackBanner = (result.started && !result.deviceVolumeZero) to result.message
                result
            },
            onDismiss = {
                onStopSoundPreview()
                showGlobalSoundDialog = false
            },
            onSelect = { chosen ->
                onStopSoundPreview()
                if (chosen != null) {
                    onUpdateSettings { it.copy(globalSound = chosen) }
                }
                showGlobalSoundDialog = false
            }
        )
    }

    showSoundDialogForCategory?.let { category ->
        val currentOverride = when (category) {
            NotificationCategory.VACCINES -> settings.vaccinesSound
            NotificationCategory.AGENDA -> settings.agendaSound
            NotificationCategory.MEDICATIONS -> settings.medicationsSound
            NotificationCategory.SPECIAL_DATES -> settings.specialDatesSound
        }
        SoundPickerDialog(
            title = "Som para ${category.title}",
            selected = currentOverride,
            playingSound = playingSound,
            allowFollowGlobal = true,
            onPreview = { option ->
                val result = onPreviewSound(option)
                audioFeedbackBanner = (result.started && !result.deviceVolumeZero) to result.message
                result
            },
            onDismiss = {
                onStopSoundPreview()
                showSoundDialogForCategory = null
            },
            onSelect = { chosen ->
                onStopSoundPreview()
                onUpdateSettings { s ->
                    when (category) {
                        NotificationCategory.VACCINES -> s.copy(vaccinesSound = chosen)
                        NotificationCategory.AGENDA -> s.copy(agendaSound = chosen)
                        NotificationCategory.MEDICATIONS -> s.copy(medicationsSound = chosen)
                        NotificationCategory.SPECIAL_DATES -> s.copy(specialDatesSound = chosen)
                    }
                }
                showSoundDialogForCategory = null
            }
        )
    }

    if (showMedicationDialog) {
        MedicationReminderFormDialog(
            existing = editingMedication,
            onDismiss = { showMedicationDialog = false },
            onSave = { item ->
                onSaveMedicationReminder(item)
                showMedicationDialog = false
            }
        )
    }
}

@Composable
fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    testTag: String? = null,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) InkNavyDark else InkNavyMuted.copy(alpha = 0.6f)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkNavyMuted.copy(alpha = if (enabled) 1f else 0.55f)
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = NightRoyal),
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun SoundPickerDialog(
    title: String,
    selected: NotificationSoundOption?,
    playingSound: NotificationSoundOption?,
    allowFollowGlobal: Boolean,
    onPreview: (NotificationSoundOption) -> com.example.notifications.SoundPreviewResult,
    onDismiss: () -> Unit,
    onSelect: (NotificationSoundOption?) -> Unit
) {
    var dialogAudioStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = InkNavyDark) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val activeStatus = when {
                    playingSound != null -> true to "Tocando agora: ${playingSound.label}"
                    dialogAudioStatus != null -> dialogAudioStatus
                    else -> null
                }
                activeStatus?.let { (ok, msg) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (ok) SoftSuccessContainer else SoftWarningContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (playingSound != null) Icons.Rounded.GraphicEq else Icons.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = if (ok) SoftSuccess else SoftWarning,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (ok) SoftSuccess else SoftWarning
                            )
                        }
                    }
                }
                if (allowFollowGlobal) {
                    SoundOptionRow(
                        label = "Seguir som principal",
                        subtitle = "Usa o toque definido como padrão no Athilla",
                        isSelected = selected == null,
                        isPlaying = false,
                        showPreview = false,
                        testTag = "sound_option_follow_global",
                        onSelect = { onSelect(null) },
                        onPreview = {}
                    )
                }
                NotificationSoundOption.entries.forEach { option ->
                    SoundOptionRow(
                        label = option.label,
                        subtitle = option.subtitle,
                        isSelected = selected == option,
                        isPlaying = playingSound == option,
                        showPreview = option != NotificationSoundOption.SILENT,
                        testTag = "sound_option_${option.id}",
                        onSelect = { onSelect(option) },
                        onPreview = {
                            val res = onPreview(option)
                            dialogAudioStatus = (res.started && !res.deviceVolumeZero) to res.message
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
private fun SoundOptionRow(
    label: String,
    subtitle: String,
    isSelected: Boolean,
    isPlaying: Boolean,
    showPreview: Boolean,
    testTag: String,
    onSelect: () -> Unit,
    onPreview: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected || isPlaying) CardTopIce else Color.White.copy(alpha = 0.7f),
        border = BorderStroke(
            width = if (isSelected || isPlaying) 1.5.dp else 1.dp,
            color = if (isSelected || isPlaying) GoldRich else CardDividerBlue.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onSelect)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = if (isSelected) NightRoyal else InkNavyMuted.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                Text(
                    text = if (isPlaying) "Reproduzindo agora..." else subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPlaying) NightRoyal else InkNavyMuted,
                    fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal
                )
            }
            if (showPreview) {
                IconButton(
                    onClick = onPreview,
                    modifier = Modifier.testTag("${testTag}_play")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Parar $label" else "Pré-visualizar $label",
                        tint = if (isPlaying) GoldRich else NightRoyal
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onSave: (Int, Int) -> Unit
) {
    var hourText by remember { mutableStateOf("%02d".format(initialHour)) }
    var minuteText by remember { mutableStateOf("%02d".format(initialMinute)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Horário dos lembretes", color = InkNavyDark) },
        text = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                    label = { Text("Hora (0-23)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Text(":", style = MaterialTheme.typography.headlineSmall, color = InkNavyDark)
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                    label = { Text("Minuto (0-59)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val h = (hourText.toIntOrNull() ?: initialHour).coerceIn(0, 23)
                    val m = (minuteText.toIntOrNull() ?: initialMinute).coerceIn(0, 59)
                    onSave(h, m)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun MedicationReminderFormDialog(
    existing: MedicationReminderEntity?,
    onDismiss: () -> Unit,
    onSave: (MedicationReminderEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var hourText by remember { mutableStateOf("%02d".format(existing?.hour ?: 8)) }
    var minuteText by remember { mutableStateOf("%02d".format(existing?.minute ?: 0)) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Novo lembrete de medicamento" else "Editar lembrete",
                color = InkNavyDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Cadastre apenas o nome e horário definidos pelo pediatra ou responsável.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavyMuted
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome do medicamento / vitamina") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hourText,
                        onValueChange = { if (it.length <= 2) hourText = it.filter(Char::isDigit) },
                        label = { Text("Hora (0-23)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minuteText,
                        onValueChange = { if (it.length <= 2) minuteText = it.filter(Char::isDigit) },
                        label = { Text("Minuto (0-59)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observação pessoal (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotBlank()) {
                        onSave(
                            MedicationReminderEntity(
                                id = existing?.id ?: 0L,
                                name = trimmed,
                                hour = (hourText.toIntOrNull() ?: 8).coerceIn(0, 23),
                                minute = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59),
                                enabled = existing?.enabled ?: true,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
            ) { Text("Salvar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
