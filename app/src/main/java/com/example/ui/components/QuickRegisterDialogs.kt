package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AgendaEventEntity
import com.example.data.local.RoutineRecordEntity
import com.example.data.local.RoutineType
import com.example.data.local.VaccineEntity
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.CardTopIce
import com.example.ui.theme.GoldBright
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightRoyal
import com.example.util.DateUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineEntryDialog(
    initialType: String,
    existingRecord: RoutineRecordEntity? = null,
    onDismiss: () -> Unit,
    onSave: (RoutineRecordEntity) -> Unit
) {
    val type = existingRecord?.type ?: initialType
    val subtypeOptions = when (type) {
        RoutineType.FEEDING -> listOf("Peito esquerdo", "Peito direito", "Mamadeira", "Fórmula")
        RoutineType.SLEEP -> listOf("Soneca", "Sono noturno", "Colo")
        RoutineType.DIAPER -> listOf("Xixi", "Cocô", "Ambos", "Seca")
        RoutineType.BATH -> listOf("Banho relaxante", "Banho de sol", "Higiene")
        else -> listOf("Vitamina D", "Analgésico", "Probiótico", "Outro")
    }

    var subtype by remember {
        mutableStateOf(existingRecord?.subtype?.ifBlank { subtypeOptions.first() } ?: subtypeOptions.first())
    }
    var customMedName by remember {
        mutableStateOf(
            if (type == RoutineType.MEDICATION && existingRecord != null && existingRecord.subtype !in subtypeOptions) {
                existingRecord.subtype
            } else {
                ""
            }
        )
    }
    var hoursText by remember {
        mutableStateOf(
            if (type == RoutineType.SLEEP) ((existingRecord?.durationMinutes ?: 60) / 60).toString() else "0"
        )
    }
    var minutesText by remember {
        mutableStateOf(
            when (type) {
                RoutineType.SLEEP -> ((existingRecord?.durationMinutes ?: 60) % 60).toString()
                RoutineType.FEEDING -> (existingRecord?.durationMinutes ?: 20).toString()
                RoutineType.BATH -> (existingRecord?.durationMinutes ?: 15).toString()
                else -> "0"
            }
        )
    }
    var volumeText by remember {
        mutableStateOf(
            when (type) {
                RoutineType.FEEDING -> (existingRecord?.volumeMl ?: 120).takeIf { it > 0 }?.toString() ?: ""
                RoutineType.MEDICATION -> (existingRecord?.volumeMl ?: 5).takeIf { it > 0 }?.toString() ?: ""
                else -> ""
            }
        )
    }
    var notes by remember { mutableStateOf(existingRecord?.notes ?: "") }

    val dialogTitle = when (type) {
        RoutineType.FEEDING -> if (existingRecord == null) "Registrar Mamada" else "Editar Mamada"
        RoutineType.SLEEP -> if (existingRecord == null) "Registrar Sono" else "Editar Sono"
        RoutineType.DIAPER -> if (existingRecord == null) "Registrar Fralda" else "Editar Fralda"
        RoutineType.BATH -> if (existingRecord == null) "Registrar Banho" else "Editar Banho"
        else -> if (existingRecord == null) "Registrar Medicamento" else "Editar Medicamento"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (type) {
                    RoutineType.FEEDING -> BabyBottleIcon(size = 28.dp)
                    RoutineType.SLEEP -> SleepMoonIcon(size = 28.dp)
                    RoutineType.DIAPER -> DiaperIcon(size = 28.dp)
                    RoutineType.BATH -> BathtubIcon(size = 28.dp)
                    else -> MedicineBottleIcon(size = 28.dp)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = dialogTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkNavyDark
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = when (type) {
                        RoutineType.MEDICATION -> "Tipo / Medicamento"
                        else -> "Detalhes"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = InkNavyMuted
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    subtypeOptions.forEach { option ->
                        val selected = subtype == option
                        FilterChip(
                            selected = selected,
                            onClick = { subtype = option },
                            label = { Text(option) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightRoyal,
                                selectedLabelColor = Color.White,
                                containerColor = CardTopIce,
                                labelColor = InkNavyDark
                            )
                        )
                    }
                }

                if (type == RoutineType.MEDICATION && subtype == "Outro") {
                    OutlinedTextField(
                        value = customMedName,
                        onValueChange = { customMedName = it },
                        label = { Text("Nome do medicamento") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (type == RoutineType.SLEEP) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = hoursText,
                            onValueChange = { hoursText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Horas") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sleep_hours_input")
                        )
                        OutlinedTextField(
                            value = minutesText,
                            onValueChange = { minutesText = it.filter(Char::isDigit).take(2) },
                            label = { Text("Minutos") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sleep_minutes_input")
                        )
                    }
                }

                if (type == RoutineType.FEEDING || type == RoutineType.BATH) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Duração (minutos)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (type == RoutineType.FEEDING || type == RoutineType.MEDICATION) {
                    OutlinedTextField(
                        value = volumeText,
                        onValueChange = { volumeText = it.filter(Char::isDigit).take(4) },
                        label = {
                            Text(if (type == RoutineType.FEEDING) "Volume (ml - opcional)" else "Dose (ml ou gotas)")
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val totalDuration = when (type) {
                        RoutineType.SLEEP -> (hoursText.toIntOrNull() ?: 0) * 60 + (minutesText.toIntOrNull() ?: 0)
                        RoutineType.FEEDING, RoutineType.BATH -> minutesText.toIntOrNull() ?: 0
                        else -> 0
                    }
                    val finalSubtype = if (type == RoutineType.MEDICATION && subtype == "Outro" && customMedName.isNotBlank()) {
                        customMedName.trim()
                    } else {
                        subtype
                    }
                    onSave(
                        RoutineRecordEntity(
                            id = existingRecord?.id ?: 0L,
                            type = type,
                            timestampMillis = existingRecord?.timestampMillis ?: System.currentTimeMillis(),
                            durationMinutes = totalDuration,
                            volumeMl = volumeText.toIntOrNull() ?: 0,
                            subtype = finalSubtype,
                            notes = notes.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier.testTag("save_routine_button")
            ) {
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = InkNavyMuted)
            }
        }
    )
}

@Composable
fun NotificationsSummaryDialog(
    pendingVaccines: List<VaccineEntity>,
    upcomingAgenda: List<AgendaEventEntity>,
    onDismiss: () -> Unit,
    onOpenVaccines: () -> Unit,
    onOpenAgenda: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "Lembretes do Universo",
                style = MaterialTheme.typography.titleLarge,
                color = InkNavyDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (upcomingAgenda.isEmpty() && pendingVaccines.isEmpty()) {
                    Text(
                        text = "Tudo em dia! Nenhum compromisso ou vacina pendente no momento.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkNavyMuted
                    )
                } else {
                    if (upcomingAgenda.isNotEmpty()) {
                        Text(
                            text = "Próximos compromissos",
                            style = MaterialTheme.typography.titleSmall,
                            color = NightRoyal
                        )
                        upcomingAgenda.take(3).forEach { event ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CardTopIce,
                                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(event.title, style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                                    Text(
                                        DateUtils.formatDateTime(event.dateTimeMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkNavyMuted
                                    )
                                }
                            }
                        }
                    }

                    if (pendingVaccines.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Próximas vacinas",
                            style = MaterialTheme.typography.titleSmall,
                            color = NightRoyal
                        )
                        pendingVaccines.take(3).forEach { vaccine ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CardTopIce,
                                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        "${vaccine.name} (${vaccine.dose})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkNavyDark
                                    )
                                    Text(
                                        "${vaccine.recommendedAge} • ${DateUtils.formatDayMonthYear(vaccine.scheduledDateMillis)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkNavyMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    onDismiss()
                    onOpenAgenda()
                }) {
                    Text("Agenda", color = NightRoyal, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        onDismiss()
                        onOpenVaccines()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
                ) {
                    Text("Vacinas", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar", color = InkNavyMuted)
            }
        }
    )
}
