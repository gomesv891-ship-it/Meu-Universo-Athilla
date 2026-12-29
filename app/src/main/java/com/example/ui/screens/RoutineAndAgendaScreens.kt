package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.AgendaCategory
import com.example.data.local.AgendaEventEntity
import com.example.data.local.BreastfeedingMode
import com.example.data.local.MealCategory
import com.example.data.local.MealUnit
import com.example.data.local.RoutineRecordEntity
import com.example.data.local.RoutineType
import com.example.ui.components.AgendaCalendarIcon
import com.example.ui.components.AthillaEmptyStateCard
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.BathtubIcon
import com.example.ui.components.DiaperIcon
import com.example.ui.components.MealsPlateIcon
import com.example.ui.components.MedicineBottleIcon
import com.example.ui.components.SleepMoonIcon
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftSuccess
import com.example.ui.viewmodel.TodayRoutineSummary
import com.example.util.DateUtils
import java.util.Calendar

private enum class RoutinePeriodFilter(val label: String) {
    DAY("Dia"),
    WEEK("Semana"),
    MONTH("Mês"),
    ALL("Tudo")
}

@Composable
fun RoutineScreen(
    records: List<RoutineRecordEntity>,
    todaySummary: TodayRoutineSummary,
    onBack: () -> Unit,
    onQuickAdd: (String) -> Unit,
    onEdit: (RoutineRecordEntity) -> Unit,
    onDelete: (RoutineRecordEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    BackHandler(onBack = onBack)
    var selectedFilter by remember { mutableStateOf<String?>(null) }
    var selectedPeriod by remember { mutableStateOf(RoutinePeriodFilter.ALL) }

    val periodFiltered = remember(records, selectedPeriod) {
        val now = System.currentTimeMillis()
        when (selectedPeriod) {
            RoutinePeriodFilter.DAY -> records.filter { DateUtils.isToday(it.timestampMillis) }
            RoutinePeriodFilter.WEEK -> {
                val cutoff = now - 7L * 24L * 60L * 60L * 1000L
                records.filter { it.timestampMillis >= cutoff }
            }
            RoutinePeriodFilter.MONTH -> {
                val cutoff = now - 30L * 24L * 60L * 60L * 1000L
                records.filter { it.timestampMillis >= cutoff }
            }
            RoutinePeriodFilter.ALL -> records
        }
    }

    val filtered = remember(periodFiltered, selectedFilter) {
        if (selectedFilter == null) periodFiltered else periodFiltered.filter { it.type == selectedFilter }
    }

    val periodMealsCount = remember(periodFiltered, todaySummary, selectedPeriod) {
        if (selectedPeriod == RoutinePeriodFilter.DAY) todaySummary.feedingsCount
        else periodFiltered.count { it.type == RoutineType.FEEDING }
    }
    val periodSleepMinutes = remember(periodFiltered, todaySummary, selectedPeriod) {
        if (selectedPeriod == RoutinePeriodFilter.DAY) todaySummary.sleepMinutes
        else periodFiltered.filter { it.type == RoutineType.SLEEP }.sumOf { it.durationMinutes }
    }
    val periodDiapersCount = remember(periodFiltered, todaySummary, selectedPeriod) {
        if (selectedPeriod == RoutinePeriodFilter.DAY) todaySummary.diapersCount
        else periodFiltered.count { it.type == RoutineType.DIAPER }
    }
    val periodSuffix = when (selectedPeriod) {
        RoutinePeriodFilter.DAY -> "hoje"
        RoutinePeriodFilter.WEEK -> "7 dias"
        RoutinePeriodFilter.MONTH -> "30 dias"
        RoutinePeriodFilter.ALL -> "total"
    }

    val filterOptions = listOf(
        null to "Todas",
        RoutineType.FEEDING to "Refeições",
        RoutineType.SLEEP to "Sono",
        RoutineType.DIAPER to "Fraldas",
        RoutineType.BATH to "Banhos",
        RoutineType.MEDICATION to "Medicamentos"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = "Rotina",
            subtitle = "Refeições, sono, fraldas, banhos e medicamentos",
            onBack = onBack,
            onAddClick = { onQuickAdd(selectedFilter ?: RoutineType.FEEDING) },
            addContentDescription = "Registrar atividade na rotina",
            addTestTag = "add_routine_button"
        )

        // Category chips
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterOptions) { (key, label) ->
                FilterChip(
                    selected = selectedFilter == key,
                    onClick = { selectedFilter = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldBright,
                        selectedLabelColor = InkNavyDark,
                        containerColor = NightNavy.copy(alpha = 0.75f),
                        labelColor = Color.White
                    )
                )
            }
        }

        // Period chips: Dia | Semana | Mês | Tudo
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(RoutinePeriodFilter.entries) { period ->
                FilterChip(
                    selected = selectedPeriod == period,
                    onClick = { selectedPeriod = period },
                    label = { Text(period.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color.White,
                        selectedLabelColor = InkNavyDark,
                        containerColor = NightNavy.copy(alpha = 0.55f),
                        labelColor = GoldLight
                    ),
                    modifier = Modifier.testTag("routine_period_${period.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp, horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            MealsPlateIcon(size = 28.dp)
                            Text("Refeições", style = MaterialTheme.typography.labelSmall, color = InkNavyMuted)
                            Text("$periodMealsCount ($periodSuffix)", style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SleepMoonIcon(size = 28.dp)
                            Text("Sono", style = MaterialTheme.typography.labelSmall, color = InkNavyMuted)
                            Text(DateUtils.formatSleepDuration(periodSleepMinutes), style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            DiaperIcon(size = 28.dp)
                            Text("Fraldas", style = MaterialTheme.typography.labelSmall, color = InkNavyMuted)
                            Text("$periodDiapersCount ($periodSuffix)", style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    AthillaEmptyStateCard(
                        title = "Nenhum registro encontrado",
                        message = "Use o botão + para registrar refeições, sono, trocas de fralda, banhos ou medicamentos.",
                        actionLabel = "Registrar agora",
                        onAction = { onQuickAdd(selectedFilter ?: RoutineType.FEEDING) },
                        icon = { MealsPlateIcon(size = 48.dp) }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { record ->
                    AthillaPearlCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("routine_item_${record.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            when (record.type) {
                                RoutineType.FEEDING -> MealsPlateIcon(size = 34.dp)
                                RoutineType.SLEEP -> SleepMoonIcon(size = 34.dp)
                                RoutineType.DIAPER -> DiaperIcon(size = 34.dp)
                                RoutineType.BATH -> BathtubIcon(size = 34.dp)
                                else -> MedicineBottleIcon(size = 34.dp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                val titleText = if (record.type == RoutineType.FEEDING) {
                                    buildMealRecordTitle(record)
                                } else {
                                    "${routineTypeTitle(record.type)} • ${record.subtype.ifBlank { "Registro" }}"
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkNavyDark
                                )
                                val detailParts = if (record.type == RoutineType.FEEDING) {
                                    buildMealDetailParts(record)
                                } else {
                                    buildList {
                                        if (record.durationMinutes > 0) {
                                            add(
                                                if (record.type == RoutineType.SLEEP) {
                                                    DateUtils.formatSleepDuration(record.durationMinutes)
                                                } else {
                                                    "${record.durationMinutes} min"
                                                }
                                            )
                                        }
                                        if (record.volumeMl > 0) {
                                            add("Dose: ${record.volumeMl}")
                                        }
                                        add(DateUtils.formatDateTime(record.timestampMillis))
                                    }
                                }
                                Text(
                                    text = detailParts.joinToString("  •  "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkNavyMuted
                                )
                                if (record.type == RoutineType.FEEDING && record.reactions.isNotBlank()) {
                                    Text(
                                        text = "Reação / dificuldade: ${record.reactions}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = NightRoyal
                                    )
                                }
                                if (record.notes.isNotBlank()) {
                                    Text(
                                        text = record.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NightRoyal
                                    )
                                }
                            }
                            IconButton(onClick = { onEdit(record) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar registro", tint = NightRoyal, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDelete(record) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir registro", tint = SoftDanger, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun buildMealRecordTitle(record: RoutineRecordEntity): String {
    val category = record.resolvedMealCategory()
    val categoryLabel = MealCategory.label(category)
    return buildString {
        append(categoryLabel)
        if (category == MealCategory.LEITE_MATERNO && record.breastfeedingMode.isNotBlank()) {
            append(" (${BreastfeedingMode.label(record.breastfeedingMode)})")
        }
        when {
            record.foodName.isNotBlank() -> {
                append(" • ")
                append(record.foodName)
            }
            record.subtype.isNotBlank() &&
                !record.subtype.startsWith(categoryLabel, ignoreCase = true) -> {
                append(" • ")
                append(record.subtype)
            }
        }
    }
}

private fun buildMealDetailParts(record: RoutineRecordEntity): List<String> = buildList {
    val category = record.resolvedMealCategory()
    val consumed = record.resolvedQuantity()
    val unit = record.resolvedUnit()
    if (category == MealCategory.MAMADEIRA && record.offeredVolumeMl > 0) {
        if (consumed > 0.0) {
            add("Consumido ${consumed.toInt()} ml de ${record.offeredVolumeMl} ml")
        } else {
            add("Oferecido ${record.offeredVolumeMl} ml")
        }
    } else if (consumed > 0.0) {
        add(MealUnit.formatAmount(consumed, unit))
    }
    if (record.durationMinutes > 0) {
        add("${record.durationMinutes} min")
    }
    add(DateUtils.formatDateTime(record.timestampMillis))
}

private fun routineTypeTitle(type: String): String = when (type) {
    RoutineType.FEEDING -> "Refeições"
    RoutineType.SLEEP -> "Sono"
    RoutineType.DIAPER -> "Fralda"
    RoutineType.BATH -> "Banho"
    else -> "Medicamento"
}

@Composable
fun AgendaScreen(
    events: List<AgendaEventEntity>,
    onBack: () -> Unit,
    onSave: (AgendaEventEntity) -> Unit,
    onDelete: (AgendaEventEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    BackHandler(onBack = onBack)
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var editingEvent by remember { mutableStateOf<AgendaEventEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(events, selectedCategory) {
        if (selectedCategory == null) events else events.filter { it.category == selectedCategory }
    }

    val filters = listOf(
        null to "Todos",
        AgendaCategory.CONSULTA to "Consultas",
        AgendaCategory.VACINA to "Vacinas",
        AgendaCategory.COMPROMISSO to "Compromissos",
        AgendaCategory.LEMBRETE to "Lembretes"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = "Agenda",
            subtitle = "Consultas, vacinas, compromissos e lembretes",
            onBack = onBack,
            onAddClick = {
                editingEvent = null
                showDialog = true
            },
            addContentDescription = "Novo compromisso na agenda",
            addTestTag = "add_agenda_button"
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters) { (key, label) ->
                FilterChip(
                    selected = selectedCategory == key,
                    onClick = { selectedCategory = key },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldBright,
                        selectedLabelColor = InkNavyDark,
                        containerColor = NightNavy.copy(alpha = 0.75f),
                        labelColor = Color.White
                    )
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    AthillaEmptyStateCard(
                        title = "Agenda livre",
                        message = "Adicione consultas médicas, datas de vacinação, exames e lembretes importantes.",
                        actionLabel = "Agendar compromisso",
                        onAction = {
                            editingEvent = null
                            showDialog = true
                        },
                        icon = { AgendaCalendarIcon(size = 48.dp) }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { event ->
                    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onSave(event.copy(completed = !event.completed)) }
                            ) {
                                Icon(
                                    imageVector = if (event.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (event.completed) "Marcar como pendente" else "Marcar como concluído",
                                    tint = if (event.completed) SoftSuccess else NightRoyal,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = NightRoyal,
                                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.4f))
                                    ) {
                                        Text(
                                            text = agendaCategoryLabel(event.category),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldLight,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = DateUtils.formatDateTime(event.dateTimeMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkNavyMuted
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkNavyDark,
                                    textDecoration = if (event.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (event.location.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = InkNavyMuted,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(event.location, style = MaterialTheme.typography.bodySmall, color = InkNavyMuted)
                                    }
                                }
                                if (event.notes.isNotBlank()) {
                                    Text(event.notes, style = MaterialTheme.typography.bodySmall, color = InkNavyMuted)
                                }
                            }
                            IconButton(
                                onClick = {
                                    editingEvent = event
                                    showDialog = true
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar compromisso", tint = NightRoyal, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDelete(event) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir compromisso", tint = SoftDanger, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AgendaFormDialog(
            existing = editingEvent,
            onDismiss = { showDialog = false },
            onSave = {
                onSave(it)
                showDialog = false
            }
        )
    }
}

private fun agendaCategoryLabel(cat: String): String = when (cat) {
    AgendaCategory.CONSULTA -> "Consulta"
    AgendaCategory.VACINA -> "Vacina"
    AgendaCategory.COMPROMISSO -> "Compromisso"
    else -> "Lembrete"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgendaFormDialog(
    existing: AgendaEventEntity?,
    onDismiss: () -> Unit,
    onSave: (AgendaEventEntity) -> Unit
) {
    val cats = listOf(
        AgendaCategory.CONSULTA,
        AgendaCategory.VACINA,
        AgendaCategory.COMPROMISSO,
        AgendaCategory.LEMBRETE
    )
    var category by remember { mutableStateOf(existing?.category ?: AgendaCategory.CONSULTA) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var dateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(existing?.dateTimeMillis ?: System.currentTimeMillis())) }
    var timeText by remember { mutableStateOf(DateUtils.formatTime(existing?.dateTimeMillis ?: System.currentTimeMillis())) }
    var location by remember { mutableStateOf(existing?.location ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Novo Compromisso" else "Editar Compromisso",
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(agendaCategoryLabel(cat)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightRoyal,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("Data (dd/MM/aaaa)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = timeText,
                        onValueChange = { timeText = it },
                        label = { Text("Hora (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Local (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val baseDate = DateUtils.parseDateInput(dateText) ?: existing?.dateTimeMillis ?: System.currentTimeMillis()
                        val parts = timeText.trim().split(":")
                        val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
                        val min = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = baseDate
                            set(Calendar.HOUR_OF_DAY, hour)
                            set(Calendar.MINUTE, min)
                        }
                        onSave(
                            AgendaEventEntity(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                category = category,
                                dateTimeMillis = cal.timeInMillis,
                                location = location.trim(),
                                notes = notes.trim(),
                                completed = existing?.completed ?: false
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
            ) {
                Text("Salvar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = InkNavyMuted) }
        }
    )
}
