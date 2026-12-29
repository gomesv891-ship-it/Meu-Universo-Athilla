package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BabyProfileEntity
import com.example.data.local.GrowthRecordEntity
import com.example.data.local.HealthCategory
import com.example.data.local.HealthRecordEntity
import com.example.ui.components.AthillaEmptyStateCard
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.GrowthChartIcon
import com.example.ui.components.HealthHeartIcon
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.CardDividerBlue
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.CardTopIce
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.IconRoyalBlue
import com.example.ui.theme.IconSkyBlue
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftSuccess
import com.example.ui.theme.SoftSuccessContainer
import com.example.util.DateUtils
import java.util.Locale

private enum class GrowthMetric(val label: String, val unit: String) {
    WEIGHT("Peso", "kg"),
    HEIGHT("Altura", "cm"),
    HEAD("Perím. Cefálico", "cm")
}

@Composable
fun GrowthScreen(
    records: List<GrowthRecordEntity>,
    onBack: () -> Unit,
    onSave: (GrowthRecordEntity) -> Unit,
    onDelete: (GrowthRecordEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    BackHandler(onBack = onBack)
    var selectedMetric by remember { mutableStateOf(GrowthMetric.WEIGHT) }
    var editingRecord by remember { mutableStateOf<GrowthRecordEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val latest = records.firstOrNull()
    val chronological = remember(records) { records.sortedBy { it.dateMillis } }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = "Crescimento",
            subtitle = "Peso, altura, perímetro cefálico e gráficos",
            onBack = onBack,
            onAddClick = {
                editingRecord = null
                showDialog = true
            },
            addContentDescription = "Nova medição de crescimento",
            addTestTag = "add_growth_button"
        )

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (latest != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetricSummaryPill(
                            label = "Peso",
                            value = String.format(Locale("pt", "BR"), "%.2f kg", latest.weightKg),
                            modifier = Modifier.weight(1f)
                        )
                        MetricSummaryPill(
                            label = "Altura",
                            value = String.format(Locale("pt", "BR"), "%.1f cm", latest.heightCm),
                            modifier = Modifier.weight(1f)
                        )
                        MetricSummaryPill(
                            label = "Cefálico",
                            value = String.format(Locale("pt", "BR"), "%.1f cm", latest.headCircumferenceCm),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Gráfico de Evolução",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkNavyDark
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                GrowthMetric.entries.forEach { metric ->
                                    FilterChip(
                                        selected = selectedMetric == metric,
                                        onClick = { selectedMetric = metric },
                                        label = { Text(metric.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NightRoyal,
                                            selectedLabelColor = Color.White,
                                            containerColor = CardTopIce,
                                            labelColor = InkNavyDark
                                        )
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            val values = chronological.map {
                                when (selectedMetric) {
                                    GrowthMetric.WEIGHT -> it.weightKg
                                    GrowthMetric.HEIGHT -> it.heightCm
                                    GrowthMetric.HEAD -> it.headCircumferenceCm
                                }
                            }
                            EvolutionLineChart(
                                values = values,
                                labels = chronological.map { DateUtils.formatDayMonthYear(it.dateMillis).take(5) },
                                unit = selectedMetric.unit
                            )
                        }
                    }
                }
            }

            if (records.isEmpty()) {
                item {
                    AthillaEmptyStateCard(
                        title = "Nenhuma medição cadastrada",
                        message = "Registre peso, altura e perímetro cefálico para acompanhar a curva de crescimento do bebê.",
                        actionLabel = "Adicionar medição",
                        onAction = {
                            editingRecord = null
                            showDialog = true
                        },
                        icon = { GrowthChartIcon(size = 48.dp) }
                    )
                }
            } else {
                item {
                    Text(
                        text = "Histórico de Medições",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(records, key = { it.id }) { record ->
                    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = DateUtils.formatFullDate(record.dateMillis),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NightRoyal,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        editingRecord = record
                                        showDialog = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar medição", tint = NightRoyal, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onDelete(record) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir medição", tint = SoftDanger, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(
                                text = String.format(
                                    Locale("pt", "BR"),
                                    "Peso: %.2f kg  •  Altura: %.1f cm  •  Cefálico: %.1f cm",
                                    record.weightKg,
                                    record.heightCm,
                                    record.headCircumferenceCm
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkNavyDark,
                                fontWeight = FontWeight.Bold
                            )
                            if (record.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(record.notes, style = MaterialTheme.typography.bodySmall, color = InkNavyMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        GrowthFormDialog(
            existing = editingRecord,
            onDismiss = { showDialog = false },
            onSave = {
                onSave(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun MetricSummaryPill(label: String, value: String, modifier: Modifier = Modifier) {
    AthillaPearlCard(modifier = modifier, cornerRadius = 18.dp, elevation = 6.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkNavyMuted)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = InkNavyDark)
        }
    }
}

@Composable
fun EvolutionLineChart(
    values: List<Double>,
    labels: List<String>,
    unit: String,
    modifier: Modifier = Modifier
) {
    if (values.isEmpty()) return
    val minVal = values.min()
    val maxVal = values.max()
    val range = (maxVal - minVal).takeIf { it > 0.0001 } ?: 1.0

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Mín: ${String.format(Locale("pt", "BR"), "%.1f", minVal)} $unit",
                style = MaterialTheme.typography.labelSmall,
                color = InkNavyMuted
            )
            Text(
                text = "Máx: ${String.format(Locale("pt", "BR"), "%.1f", maxVal)} $unit",
                style = MaterialTheme.typography.labelSmall,
                color = NightRoyal,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val padH = 18.dp.toPx()
            val padV = 16.dp.toPx()
            val usableW = (size.width - padH * 2).coerceAtLeast(1f)
            val usableH = (size.height - padV * 2).coerceAtLeast(1f)

            // Horizontal reference grid lines
            for (i in 0..3) {
                val y = padV + usableH * (i / 3f)
                drawLine(
                    color = CardDividerBlue.copy(alpha = 0.35f),
                    start = Offset(padH, y),
                    end = Offset(size.width - padH, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val points = values.mapIndexed { idx, v ->
                val x = if (values.size == 1) {
                    size.width / 2f
                } else {
                    padH + usableW * (idx.toFloat() / (values.size - 1))
                }
                val norm = ((v - minVal) / range).toFloat()
                val y = padV + usableH * (1f - norm)
                Offset(x, y)
            }

            if (points.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(points.first().x, size.height - padV)
                    points.forEach { lineTo(it.x, it.y) }
                    lineTo(points.last().x, size.height - padV)
                    close()
                }
                drawPath(
                    fillPath,
                    brush = Brush.verticalGradient(
                        listOf(IconSkyBlue.copy(alpha = 0.32f), Color.Transparent)
                    )
                )

                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    linePath,
                    brush = Brush.horizontalGradient(listOf(IconRoyalBlue, IconSkyBlue)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            points.forEach { pt ->
                drawCircle(GoldRich, radius = 6.dp.toPx(), center = pt)
                drawCircle(Color.White, radius = 3.dp.toPx(), center = pt)
            }
        }
        if (labels.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(labels.first(), style = MaterialTheme.typography.labelSmall, color = InkNavyMuted)
                if (labels.size > 1) {
                    Text(labels.last(), style = MaterialTheme.typography.labelSmall, color = InkNavyMuted)
                }
            }
        }
    }
}

@Composable
private fun GrowthFormDialog(
    existing: GrowthRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (GrowthRecordEntity) -> Unit
) {
    var dateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(existing?.dateMillis ?: System.currentTimeMillis())) }
    var weightText by remember { mutableStateOf(existing?.weightKg?.toString() ?: "") }
    var heightText by remember { mutableStateOf(existing?.heightCm?.toString() ?: "") }
    var headText by remember { mutableStateOf(existing?.headCircumferenceCm?.toString() ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Nova Medição" else "Editar Medição",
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
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Data (dd/MM/aaaa)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Peso (kg) - ex: 5.4") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it },
                    label = { Text("Altura (cm) - ex: 58.5") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = headText,
                    onValueChange = { headText = it },
                    label = { Text("Perímetro cefálico (cm) - ex: 39.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
            val w = weightText.replace(',', '.').toDoubleOrNull()
            val h = heightText.replace(',', '.').toDoubleOrNull()
            val hc = headText.replace(',', '.').toDoubleOrNull()
            Button(
                onClick = {
                    if (w != null && h != null && hc != null) {
                        val parsedDate = DateUtils.parseDateInput(dateText) ?: existing?.dateMillis ?: System.currentTimeMillis()
                        onSave(
                            GrowthRecordEntity(
                                id = existing?.id ?: 0L,
                                dateMillis = parsedDate,
                                weightKg = w,
                                heightCm = h,
                                headCircumferenceCm = hc,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                enabled = w != null && h != null && hc != null,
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

@Composable
fun HealthScreen(
    profile: BabyProfileEntity,
    records: List<HealthRecordEntity>,
    onBack: () -> Unit,
    onSave: (HealthRecordEntity) -> Unit,
    onDelete: (HealthRecordEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    BackHandler(onBack = onBack)
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var editingRecord by remember { mutableStateOf<HealthRecordEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(records, selectedCategory) {
        if (selectedCategory == null) records else records.filter { it.category == selectedCategory }
    }

    val filters = listOf(
        null to "Todos",
        HealthCategory.CONSULTA to "Consultas",
        HealthCategory.MEDICAMENTO to "Medicamentos",
        HealthCategory.SINTOMA to "Sintomas"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = "Saúde",
            subtitle = "Consultas, medicamentos e sintomas",
            onBack = onBack,
            onAddClick = {
                editingRecord = null
                showDialog = true
            },
            addContentDescription = "Novo registro de saúde",
            addTestTag = "add_health_button"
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Informações de Saúde", style = MaterialTheme.typography.titleSmall, color = NightRoyal)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tipo sanguíneo: ${profile.bloodType.ifBlank { "Não informado (edite no Perfil)" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyDark
                            )
                            Text(
                                text = "Pediatra: ${profile.pediatricianName.ifBlank { "Não informado" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted
                            )
                        }
                        HealthHeartIcon(size = 38.dp)
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    AthillaEmptyStateCard(
                        title = "Histórico de saúde limpo",
                        message = "Anote consultas pediátricas, prescrições de medicamentos e acompanhamento de sintomas.",
                        actionLabel = "Registrar ocorrência",
                        onAction = {
                            editingRecord = null
                            showDialog = true
                        },
                        icon = { HealthHeartIcon(size = 48.dp) }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = NightRoyal
                                ) {
                                    Text(
                                        text = healthCategoryLabel(item.category),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = DateUtils.formatDayMonthYear(item.dateMillis),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkNavyMuted
                                )
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = { onSave(item.copy(resolved = !item.resolved)) }
                                ) {
                                    Icon(
                                        imageVector = if (item.resolved) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (item.resolved) "Marcar como ativo" else "Marcar como resolvido",
                                        tint = if (item.resolved) SoftSuccess else InkNavyMuted,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingRecord = item
                                        showDialog = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar", tint = NightRoyal, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onDelete(item) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir", tint = SoftDanger, modifier = Modifier.size(20.dp))
                                }
                            }
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = InkNavyDark)
                            if (item.doctorOrDosage.isNotBlank()) {
                                Text(
                                    text = item.doctorOrDosage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NightRoyal
                                )
                            }
                            if (item.details.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(item.details, style = MaterialTheme.typography.bodyMedium, color = InkNavyMuted)
                            }
                            if (item.resolved) {
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SoftSuccessContainer,
                                    border = BorderStroke(1.dp, SoftSuccess.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = "Concluído / Resolvido",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SoftSuccess,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        HealthFormDialog(
            existing = editingRecord,
            onDismiss = { showDialog = false },
            onSave = {
                onSave(it)
                showDialog = false
            }
        )
    }
}

private fun healthCategoryLabel(category: String): String = when (category) {
    HealthCategory.CONSULTA -> "Consulta"
    HealthCategory.MEDICAMENTO -> "Medicamento"
    else -> "Sintoma"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HealthFormDialog(
    existing: HealthRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (HealthRecordEntity) -> Unit
) {
    val cats = listOf(HealthCategory.CONSULTA, HealthCategory.MEDICAMENTO, HealthCategory.SINTOMA)
    var category by remember { mutableStateOf(existing?.category ?: HealthCategory.CONSULTA) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var doctorOrDosage by remember { mutableStateOf(existing?.doctorOrDosage ?: "") }
    var details by remember { mutableStateOf(existing?.details ?: "") }
    var dateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(existing?.dateMillis ?: System.currentTimeMillis())) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Novo Registro de Saúde" else "Editar Registro",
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
                            label = { Text(healthCategoryLabel(cat)) },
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
                    label = { Text("Título (ex: Pediatra 3 meses, Febre leve)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = doctorOrDosage,
                    onValueChange = { doctorOrDosage = it },
                    label = { Text("Médico / Dosagem / Temperatura") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Data (dd/MM/aaaa)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text("Observações e orientações") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val parsed = DateUtils.parseDateInput(dateText) ?: existing?.dateMillis ?: System.currentTimeMillis()
                        onSave(
                            HealthRecordEntity(
                                id = existing?.id ?: 0L,
                                category = category,
                                title = title.trim(),
                                details = details.trim(),
                                doctorOrDosage = doctorOrDosage.trim(),
                                dateMillis = parsed,
                                resolved = existing?.resolved ?: false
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
