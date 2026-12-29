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
import com.example.data.local.BreastfeedingMode
import com.example.data.local.MealCategory
import com.example.data.local.MealUnit
import com.example.data.local.RoutineRecordEntity
import com.example.data.local.RoutineType
import com.example.data.local.VaccineEntity
import com.example.data.local.defaultBirthDateMillis
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.CardTopIce
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightRoyal
import com.example.util.DateUtils
import com.example.util.rememberCurrentLocalDateMillis

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineEntryDialog(
    initialType: String,
    existingRecord: RoutineRecordEntity? = null,
    babyBirthDateMillis: Long = defaultBirthDateMillis(),
    onDismiss: () -> Unit,
    onSave: (RoutineRecordEntity) -> Unit
) {
    val type = existingRecord?.type ?: initialType

    if (type == RoutineType.FEEDING) {
        MealEntryDialog(
            existingRecord = existingRecord,
            babyBirthDateMillis = babyBirthDateMillis,
            onDismiss = onDismiss,
            onSave = onSave
        )
        return
    }

    val subtypeOptions = when (type) {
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
                RoutineType.BATH -> (existingRecord?.durationMinutes ?: 15).toString()
                else -> "0"
            }
        )
    }
    var volumeText by remember {
        mutableStateOf(
            when (type) {
                RoutineType.MEDICATION -> (existingRecord?.volumeMl ?: 5).takeIf { it > 0 }?.toString() ?: ""
                else -> ""
            }
        )
    }
    var notes by remember { mutableStateOf(existingRecord?.notes ?: "") }

    val dialogTitle = when (type) {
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

                if (type == RoutineType.BATH) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Duração (minutos)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (type == RoutineType.MEDICATION) {
                    OutlinedTextField(
                        value = volumeText,
                        onValueChange = { volumeText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Dose (ml ou gotas)") },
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
                        RoutineType.BATH -> minutesText.toIntOrNull() ?: 0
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MealEntryDialog(
    existingRecord: RoutineRecordEntity?,
    babyBirthDateMillis: Long,
    onDismiss: () -> Unit,
    onSave: (RoutineRecordEntity) -> Unit
) {
    val todayMillis = rememberCurrentLocalDateMillis()
    val ageMonths = remember(babyBirthDateMillis, todayMillis) {
        DateUtils.calculateBabyAgeMonths(babyBirthDateMillis, todayMillis)
    }
    val primaryCategories = remember(ageMonths) {
        MealCategory.primaryCategoriesForAgeMonths(ageMonths)
    }
    val secondaryCategories = remember(ageMonths) {
        MealCategory.secondaryCategoriesForAgeMonths(ageMonths)
    }

    val initialCategory = remember(existingRecord) {
        existingRecord?.resolvedMealCategory() ?: primaryCategories.first()
    }
    var mealCategory by remember { mutableStateOf(initialCategory) }
    var showAllCategories by remember {
        mutableStateOf(initialCategory in secondaryCategories)
    }
    var breastfeedingMode by remember {
        mutableStateOf(
            existingRecord?.breastfeedingMode?.ifBlank {
                if (existingRecord.subtype.lowercase().contains("ordenhado")) BreastfeedingMode.ORDENHADO
                else BreastfeedingMode.DIRETA
            } ?: BreastfeedingMode.DIRETA
        )
    }
    var foodName by remember { mutableStateOf(existingRecord?.foodName ?: "") }

    val initialTimestamp = existingRecord?.timestampMillis ?: System.currentTimeMillis()
    var dateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(initialTimestamp)) }
    var timeText by remember { mutableStateOf(DateUtils.formatTime(initialTimestamp)) }

    var quantityText by remember {
        val qty = existingRecord?.resolvedQuantity() ?: 0.0
        mutableStateOf(
            if (qty > 0.0) {
                if (qty % 1.0 == 0.0) qty.toInt().toString() else qty.toString()
            } else {
                ""
            }
        )
    }
    var quantityUnit by remember {
        mutableStateOf(
            existingRecord?.resolvedUnit() ?: MealCategory.defaultUnit(initialCategory)
        )
    }
    var offeredVolumeText by remember {
        val offered = existingRecord?.offeredVolumeMl ?: 0
        mutableStateOf(if (offered > 0) offered.toString() else "")
    }
    var durationMinutesText by remember {
        val dur = existingRecord?.durationMinutes ?: 0
        mutableStateOf(if (dur > 0) dur.toString() else "")
    }
    var reactions by remember { mutableStateOf(existingRecord?.reactions ?: "") }
    var notes by remember { mutableStateOf(existingRecord?.notes ?: "") }

    val visibleCategories = if (showAllCategories) MealCategory.all else primaryCategories

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MealsPlateIcon(size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (existingRecord == null) "Registrar Refeição" else "Editar Refeição",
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Phase-adapted neutral info note (informative only, never a medical diagnosis)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GoldLight.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = MealCategory.phaseContextLabel(ageMonths),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                Text(
                    text = "Tipo de alimento",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkNavyMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    visibleCategories.forEach { cat ->
                        val selected = mealCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = {
                                mealCategory = cat
                                quantityUnit = MealCategory.defaultUnit(cat)
                            },
                            label = { Text(MealCategory.label(cat)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightRoyal,
                                selectedLabelColor = Color.White,
                                containerColor = CardTopIce,
                                labelColor = InkNavyDark
                            ),
                            modifier = Modifier.testTag("meal_cat_$cat")
                        )
                    }
                }

                if (secondaryCategories.isNotEmpty()) {
                    TextButton(
                        onClick = { showAllCategories = !showAllCategories },
                        modifier = Modifier.testTag("toggle_all_meal_categories")
                    ) {
                        Text(
                            text = if (showAllCategories) {
                                "Mostrar apenas categorias da fase atual"
                            } else {
                                "Ver outras categorias (+${secondaryCategories.size})"
                            },
                            color = NightRoyal,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Leite materno specific mode: Amamentação direta vs Leite ordenhado
                if (mealCategory == MealCategory.LEITE_MATERNO) {
                    Text(
                        text = "Forma de oferta",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkNavyMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        BreastfeedingMode.all.forEach { mode ->
                            FilterChip(
                                selected = breastfeedingMode == mode,
                                onClick = { breastfeedingMode = mode },
                                label = { Text(BreastfeedingMode.label(mode)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NightRoyal,
                                    selectedLabelColor = Color.White,
                                    containerColor = CardTopIce,
                                    labelColor = InkNavyDark
                                ),
                                modifier = Modifier.testTag("breast_mode_$mode")
                            )
                        }
                    }

                    if (breastfeedingMode == BreastfeedingMode.DIRETA) {
                        OutlinedTextField(
                            value = durationMinutesText,
                            onValueChange = { durationMinutesText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Duração (minutos - opcional)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Mamadeira specific: Volume oferecido + Volume consumido
                if (mealCategory == MealCategory.MAMADEIRA) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = offeredVolumeText,
                            onValueChange = { offeredVolumeText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Oferecido (ml)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bottle_offered_input")
                        )
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = { quantityText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(6) },
                            label = { Text("Consumido (ml)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bottle_consumed_input")
                        )
                    }
                }

                OutlinedTextField(
                    value = foodName,
                    onValueChange = { foodName = it },
                    label = {
                        Text(
                            when (mealCategory) {
                                MealCategory.LEITE_MATERNO -> "Detalhe (ex: peito esquerdo/direito - opcional)"
                                MealCategory.FORMULA -> "Nome da fórmula (opcional)"
                                MealCategory.MAMADEIRA -> "Conteúdo (ex: leite materno ou fórmula)"
                                MealCategory.AGUA -> "Detalhe (ex: água filtrada - opcional)"
                                else -> "Nome do alimento (ex: banana, papinha de abóbora)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meal_food_name_input")
                )

                // Date & Time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it.take(10) },
                        label = { Text("Data (dd/MM/aaaa)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.25f)
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it.take(5) },
                        label = { Text("Horário (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Quantity & Unit (for all categories except Mamadeira which already captures offered/consumed ml)
                if (mealCategory != MealCategory.MAMADEIRA) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(6) },
                        label = {
                            Text(
                                if (mealCategory == MealCategory.LEITE_MATERNO && breastfeedingMode == BreastfeedingMode.DIRETA) {
                                    "Quantidade consumida (opcional)"
                                } else {
                                    "Quantidade consumida"
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meal_quantity_input")
                    )

                    Text(
                        text = "Unidade de medida",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkNavyMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MealUnit.all.forEach { unit ->
                            FilterChip(
                                selected = quantityUnit == unit,
                                onClick = { quantityUnit = unit },
                                label = { Text(unit) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NightRoyal,
                                    selectedLabelColor = Color.White,
                                    containerColor = CardTopIce,
                                    labelColor = InkNavyDark
                                )
                            )
                        }
                    }
                }

                // Reactions or feeding difficulties
                Text(
                    text = "Reações ou dificuldades alimentares (opcional)",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkNavyMuted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MealCategory.quickReactions.forEach { tag ->
                        val selected = reactions.equals(tag, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { reactions = if (selected) "" else tag },
                            label = { Text(tag) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldBright,
                                selectedLabelColor = InkNavyDark,
                                containerColor = CardTopIce,
                                labelColor = InkNavyDark
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = reactions,
                    onValueChange = { reactions = it },
                    label = { Text("Descrever reação ou dificuldade (opcional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meal_reactions_input")
                )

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
                    val parsedTs = DateUtils.parseDateTimeInput(dateText, timeText)
                        ?: existingRecord?.timestampMillis
                        ?: System.currentTimeMillis()
                    val parsedQty = quantityText.replace(',', '.').toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val finalUnit = if (mealCategory == MealCategory.MAMADEIRA) MealUnit.ML else quantityUnit
                    val finalVolumeMl = if (finalUnit == MealUnit.ML) parsedQty.toInt() else 0
                    val finalOffered = if (mealCategory == MealCategory.MAMADEIRA) {
                        offeredVolumeText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    } else {
                        0
                    }
                    val finalBreastMode = if (mealCategory == MealCategory.LEITE_MATERNO) breastfeedingMode else ""
                    val finalDuration = if (mealCategory == MealCategory.LEITE_MATERNO && breastfeedingMode == BreastfeedingMode.DIRETA) {
                        durationMinutesText.toIntOrNull()?.coerceAtLeast(0) ?: 0
                    } else {
                        0
                    }
                    val summarySubtype = buildString {
                        append(MealCategory.label(mealCategory))
                        if (mealCategory == MealCategory.LEITE_MATERNO) {
                            append(" (${BreastfeedingMode.label(breastfeedingMode)})")
                        }
                        if (foodName.isNotBlank()) {
                            append(" • ")
                            append(foodName.trim())
                        }
                    }
                    onSave(
                        RoutineRecordEntity(
                            id = existingRecord?.id ?: 0L,
                            type = RoutineType.FEEDING,
                            timestampMillis = parsedTs,
                            durationMinutes = finalDuration,
                            volumeMl = finalVolumeMl,
                            subtype = summarySubtype,
                            notes = notes.trim(),
                            mealCategory = mealCategory,
                            foodName = foodName.trim(),
                            quantity = parsedQty,
                            quantityUnit = finalUnit,
                            breastfeedingMode = finalBreastMode,
                            offeredVolumeMl = finalOffered,
                            reactions = reactions.trim()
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
