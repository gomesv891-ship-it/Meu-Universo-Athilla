package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BabyProfileEntity
import com.example.data.local.SavingsTransactionEntity
import com.example.data.local.VaccineEntity
import com.example.ui.components.AthillaEmptyStateCard
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.PiggyBankIcon
import com.example.ui.components.SubScreenTopBar
import com.example.ui.components.VaccineSyringeIcon
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.CardTopIce
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightMedium
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.ui.theme.SoftDangerContainer
import com.example.ui.theme.SoftSuccess
import com.example.ui.theme.SoftSuccessContainer
import com.example.ui.theme.SoftWarning
import com.example.ui.theme.SoftWarningContainer
import com.example.util.DateUtils
import com.example.util.rememberCurrentLocalDateMillis
import kotlin.math.roundToLong

@Composable
fun VaccinesScreen(
    vaccines: List<VaccineEntity>,
    onToggleApplied: (VaccineEntity) -> Unit,
    onSave: (VaccineEntity) -> Unit,
    onDelete: (VaccineEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    var filter by remember { mutableStateOf("TODAS") } // TODAS, PROXIMAS, REALIZADAS
    var editingVaccine by remember { mutableStateOf<VaccineEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val appliedCount = remember(vaccines) { vaccines.count { it.applied } }
    val totalCount = vaccines.size.coerceAtLeast(1)
    val filtered = remember(vaccines, filter) {
        when (filter) {
            "PROXIMAS" -> vaccines.filter { !it.applied }
            "REALIZADAS" -> vaccines.filter { it.applied }
            else -> vaccines
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = "Vacinas",
            subtitle = "Calendário de vacinação e doses",
            onBack = null,
            onAddClick = {
                editingVaccine = null
                showDialog = true
            },
            addContentDescription = "Adicionar nova vacina",
            addTestTag = "add_vaccine_button"
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                listOf(
                    "TODAS" to "Todas (${vaccines.size})",
                    "PROXIMAS" to "Próximas (${vaccines.count { !it.applied }})",
                    "REALIZADAS" to "Realizadas ($appliedCount)"
                )
            ) { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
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
            item {
                AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VaccineSyringeIcon(size = 28.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Progresso da Carteirinha", style = MaterialTheme.typography.titleMedium, color = InkNavyDark)
                                Text(
                                    "$appliedCount de ${vaccines.size} doses realizadas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkNavyMuted
                                )
                            }
                            Text(
                                "${(appliedCount * 100) / totalCount}%",
                                style = MaterialTheme.typography.titleLarge,
                                color = NightRoyal
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { appliedCount.toFloat() / totalCount.toFloat() },
                            color = NightRoyal,
                            trackColor = CardTopIce,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    AthillaEmptyStateCard(
                        title = "Nenhuma vacina nesta categoria",
                        message = "Toque no botão + acima para cadastrar uma vacina personalizada.",
                        icon = { VaccineSyringeIcon(size = 44.dp) }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { vaccine ->
                    AthillaPearlCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vaccine_card_${vaccine.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onToggleApplied(vaccine) },
                                modifier = Modifier.testTag("toggle_vaccine_${vaccine.id}")
                            ) {
                                Icon(
                                    imageVector = if (vaccine.applied) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = if (vaccine.applied) "Marcar como pendente" else "Marcar vacina como aplicada",
                                    tint = if (vaccine.applied) SoftSuccess else NightRoyal,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (vaccine.applied) SoftSuccessContainer else SoftWarningContainer
                                    ) {
                                        Text(
                                            text = if (vaccine.applied) "Realizada" else vaccine.recommendedAge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (vaccine.applied) SoftSuccess else SoftWarning,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = vaccine.dose,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkNavyMuted
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(vaccine.name, style = MaterialTheme.typography.titleMedium, color = InkNavyDark)
                                Text(
                                    text = if (vaccine.applied && vaccine.appliedDateMillis != null) {
                                        "Aplicada em ${DateUtils.formatDayMonthYear(vaccine.appliedDateMillis)}"
                                    } else {
                                        "Prevista para ${DateUtils.formatDayMonthYear(vaccine.scheduledDateMillis)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkNavyMuted
                                )
                                if (vaccine.lotNumber.isNotBlank()) {
                                    Text(
                                        text = "Lote: ${vaccine.lotNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = NightRoyal
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    editingVaccine = vaccine
                                    showDialog = true
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar vacina", tint = NightRoyal, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDelete(vaccine) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir vacina", tint = SoftDanger, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        VaccineFormDialog(
            existing = editingVaccine,
            onDismiss = { showDialog = false },
            onSave = {
                onSave(it)
                showDialog = false
            }
        )
    }
}

@Composable
private fun VaccineFormDialog(
    existing: VaccineEntity?,
    onDismiss: () -> Unit,
    onSave: (VaccineEntity) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var dose by remember { mutableStateOf(existing?.dose ?: "1ª dose") }
    var recommendedAge by remember { mutableStateOf(existing?.recommendedAge ?: "2 meses") }
    var dateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(existing?.scheduledDateMillis ?: System.currentTimeMillis())) }
    var lotNumber by remember { mutableStateOf(existing?.lotNumber ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var applied by remember { mutableStateOf(existing?.applied ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Nova Vacina" else "Editar Vacina",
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
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome da vacina") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dose,
                        onValueChange = { dose = it },
                        label = { Text("Dose") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = recommendedAge,
                        onValueChange = { recommendedAge = it },
                        label = { Text("Idade") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Data prevista / aplicação (dd/MM/aaaa)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lotNumber,
                    onValueChange = { lotNumber = it },
                    label = { Text("Lote (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações / Posto") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Dose já aplicada?", style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                    Switch(
                        checked = applied,
                        onCheckedChange = { applied = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = NightRoyal)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val parsed = DateUtils.parseDateInput(dateText) ?: existing?.scheduledDateMillis ?: System.currentTimeMillis()
                        onSave(
                            VaccineEntity(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                dose = dose.trim(),
                                recommendedAge = recommendedAge.trim(),
                                scheduledDateMillis = parsed,
                                appliedDateMillis = if (applied) (existing?.appliedDateMillis ?: parsed) else null,
                                applied = applied,
                                lotNumber = lotNumber.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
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
fun SavingsScreen(
    profile: BabyProfileEntity,
    transactions: List<SavingsTransactionEntity>,
    onSaveTransaction: (SavingsTransactionEntity) -> Unit,
    onDeleteTransaction: (SavingsTransactionEntity) -> Unit,
    onUpdateGoalCents: (Long) -> Unit,
    bottomPadding: PaddingValues
) {
    var editingTx by remember { mutableStateOf<SavingsTransactionEntity?>(null) }
    var isDepositMode by remember { mutableStateOf(true) }
    var showTxDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }

    val totalBalanceCents = remember(transactions) { transactions.sumOf { it.amountCents } }
    val goalCents = profile.savingsGoalCents.coerceAtLeast(100L)
    val progress = (totalBalanceCents.coerceAtLeast(0L).toFloat() / goalCents.toFloat()).coerceIn(0f, 1f)

    // Cumulative evolution points for the chart
    val evolutionPoints = remember(transactions) {
        val sorted = transactions.sortedBy { it.dateMillis }
        var running = 0L
        sorted.map { tx ->
            running += tx.amountCents
            DateUtils.formatDayMonthYear(tx.dateMillis).take(5) to (running / 100.0)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = "Poupança",
            subtitle = "Futuro e reserva financeira do ${profile.name}",
            onBack = null,
            onAddClick = {
                editingTx = null
                isDepositMode = true
                showTxDialog = true
            },
            addContentDescription = "Novo depósito na poupança",
            addTestTag = "add_savings_button"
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
            item {
                AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PiggyBankIcon(size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Saldo Acumulado", style = MaterialTheme.typography.labelLarge, color = InkNavyMuted)
                                Text(
                                    text = DateUtils.formatCurrencyBrl(totalBalanceCents),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = InkNavyDark
                                )
                            }
                            TextButton(onClick = { showGoalDialog = true }) {
                                Text("Editar meta", color = NightRoyal, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Meta: ${DateUtils.formatCurrencyBrl(goalCents)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted
                            )
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = NightRoyal
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = GoldRich,
                            trackColor = CardTopIce,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )

                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    editingTx = null
                                    isDepositMode = true
                                    showTxDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("savings_deposit_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Depositar", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    editingTx = null
                                    isDepositMode = false
                                    showTxDialog = true
                                },
                                border = BorderStroke(1.2.dp, NightRoyal),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = null, tint = NightRoyal, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Retirada", color = NightRoyal, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (evolutionPoints.isNotEmpty()) {
                item {
                    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Evolução do Valor Guardado",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkNavyDark
                            )
                            Spacer(Modifier.height(10.dp))
                            EvolutionLineChart(
                                values = evolutionPoints.map { it.second },
                                labels = evolutionPoints.map { it.first },
                                unit = "R$"
                            )
                        }
                    }
                }
            }

            if (transactions.isEmpty()) {
                item {
                    AthillaEmptyStateCard(
                        title = "Comece o cofrinho do ${profile.name}",
                        message = "Registre depósitos, presentes em dinheiro e acompanhe a evolução rumo à meta financeira.",
                        actionLabel = "Fazer primeiro depósito",
                        onAction = {
                            editingTx = null
                            isDepositMode = true
                            showTxDialog = true
                        },
                        icon = { PiggyBankIcon(size = 48.dp) }
                    )
                }
            } else {
                item {
                    Text(
                        text = "Histórico de Contribuições",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                items(transactions, key = { it.id }) { tx ->
                    val isDeposit = tx.amountCents >= 0
                    AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                                Text(
                                    text = "${tx.contributor} • ${DateUtils.formatDayMonthYear(tx.dateMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkNavyMuted
                                )
                                if (tx.notes.isNotBlank()) {
                                    Text(tx.notes, style = MaterialTheme.typography.bodySmall, color = InkNavyMuted)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDeposit) SoftSuccessContainer else SoftDangerContainer
                            ) {
                                Text(
                                    text = (if (isDeposit) "+" else "") + DateUtils.formatCurrencyBrl(tx.amountCents),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isDeposit) SoftSuccess else SoftDanger,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingTx = tx
                                    isDepositMode = tx.amountCents >= 0
                                    showTxDialog = true
                                }
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar contribuição", tint = NightRoyal, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDeleteTransaction(tx) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir contribuição", tint = SoftDanger, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTxDialog) {
        SavingsTransactionDialog(
            existing = editingTx,
            isDeposit = isDepositMode,
            onDismiss = { showTxDialog = false },
            onSave = {
                onSaveTransaction(it)
                showTxDialog = false
            }
        )
    }

    if (showGoalDialog) {
        SavingsGoalDialog(
            currentGoalCents = goalCents,
            onDismiss = { showGoalDialog = false },
            onSave = {
                onUpdateGoalCents(it)
                showGoalDialog = false
            }
        )
    }
}

@Composable
private fun SavingsTransactionDialog(
    existing: SavingsTransactionEntity?,
    isDeposit: Boolean,
    onDismiss: () -> Unit,
    onSave: (SavingsTransactionEntity) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title ?: if (isDeposit) "Depósito mensal" else "Retirada") }
    var amountText by remember {
        mutableStateOf(
            existing?.let { (kotlin.math.abs(it.amountCents) / 100.0).toString() } ?: ""
        )
    }
    var contributor by remember { mutableStateOf(existing?.contributor ?: "Papai e Mamãe") }
    var dateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(existing?.dateMillis ?: System.currentTimeMillis())) }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (isDeposit) "Registrar Depósito" else "Registrar Retirada",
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
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Descrição") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Valor (R$) - ex: 250.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contributor,
                    onValueChange = { contributor = it },
                    label = { Text("Quem contribuiu") },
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
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val parsedValue = amountText.replace(',', '.').toDoubleOrNull()
            Button(
                onClick = {
                    if (title.isNotBlank() && parsedValue != null && parsedValue > 0.0) {
                        val cents = (parsedValue * 100.0).roundToLong() * (if (isDeposit) 1L else -1L)
                        val date = DateUtils.parseDateInput(dateText) ?: existing?.dateMillis ?: System.currentTimeMillis()
                        onSave(
                            SavingsTransactionEntity(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                amountCents = cents,
                                dateMillis = date,
                                contributor = contributor.trim().ifBlank { "Família" },
                                notes = notes.trim()
                            )
                        )
                    }
                },
                enabled = title.isNotBlank() && parsedValue != null && parsedValue > 0.0,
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
private fun SavingsGoalDialog(
    currentGoalCents: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    var goalText by remember { mutableStateOf((currentGoalCents / 100.0).toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Meta Financeira", style = MaterialTheme.typography.titleLarge, color = InkNavyDark) },
        text = {
            OutlinedTextField(
                value = goalText,
                onValueChange = { goalText = it },
                label = { Text("Valor da meta (R$)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            val value = goalText.replace(',', '.').toDoubleOrNull()
            Button(
                onClick = { if (value != null && value > 0) onSave((value * 100.0).roundToLong()) },
                enabled = value != null && value > 0,
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
            ) {
                Text("Atualizar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = InkNavyMuted) }
        }
    )
}

@Composable
fun ProfileScreen(
    profile: BabyProfileEntity,
    onSaveProfile: (BabyProfileEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: (() -> Unit)? = null,
    bottomPadding: PaddingValues
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(profile.name) }
    var subtitle by remember { mutableStateOf(profile.subtitle) }
    var birthDateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(profile.birthDateMillis)) }
    var bloodType by remember { mutableStateOf(profile.bloodType) }
    var pediatricianName by remember { mutableStateOf(profile.pediatricianName) }
    var pediatricianPhone by remember { mutableStateOf(profile.pediatricianPhone) }
    var notificationsEnabled by remember { mutableStateOf(profile.notificationsEnabled) }
    var photoUri by remember { mutableStateOf(profile.photoUri) }
    var savedBanner by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        name = profile.name
        subtitle = profile.subtitle
        birthDateText = DateUtils.formatDayMonthYear(profile.birthDateMillis)
        bloodType = profile.bloodType
        pediatricianName = profile.pediatricianName
        pediatricianPhone = profile.pediatricianPhone
        notificationsEnabled = profile.notificationsEnabled
        photoUri = profile.photoUri
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = com.example.util.DiaryMediaStore.copyMediaToPermanentStorage(
                    context = context,
                    sourceUri = uri,
                    isVideo = false
                ).getOrNull() ?: uri.toString()
                photoUri = copied
                onSaveProfile(profile.copy(photoUri = copied))
            }
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_athilla_header_clean)
    } else {
        null
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = "Perfil do Bebê",
            subtitle = "Dados do ${profile.name} e configurações",
            onBack = onBack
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
                    bottom = bottomPadding.calculateBottomPadding() + 20.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Avatar Card
            AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        AsyncImage(
                            model = photoUri ?: R.drawable.img_athilla_header_clean,
                            contentDescription = "Foto de perfil do bebê $name",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(104.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 3.dp,
                                    brush = Brush.linearGradient(listOf(GoldLight, GoldBright, GoldRich)),
                                    shape = CircleShape
                                )
                        )
                        IconButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("profile_pick_photo_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(NightRoyal)
                                    .border(1.5.dp, GoldBright, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = "Escolher foto do bebê",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    val todayMillis = rememberCurrentLocalDateMillis()
                    val dynamicAge = remember(profile.birthDateMillis, todayMillis) {
                        DateUtils.calculateBabyAgeText(profile.birthDateMillis, todayMillis)
                    }
                    Text(profile.name, style = MaterialTheme.typography.headlineMedium, color = InkNavyDark)
                    Text(
                        text = "$dynamicAge • Nascido em ${DateUtils.formatBirthDateShort(profile.birthDateMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkNavyMuted
                    )
                }
            }

            // Prominent Settings Entry Card inside Perfil
            AthillaPearlCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_settings_button"),
                onClick = onOpenSettings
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
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(NightRoyal, NightMedium))
                            )
                            .border(1.5.dp, GoldBright, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Configurações do aplicativo",
                            tint = GoldLight,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Configurações",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkNavyDark
                        )
                        Text(
                            text = "Notificações, sons, armazenamento local, backup, privacidade e responsáveis",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkNavyMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = NightRoyal,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Form Card
            AthillaPearlCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Dados Pessoais", style = MaterialTheme.typography.titleMedium, color = InkNavyDark)

                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            savedBanner = false
                        },
                        label = { Text("Nome do bebê") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                    )

                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = {
                            subtitle = it
                            savedBanner = false
                        },
                        label = { Text("Subtítulo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = birthDateText,
                        onValueChange = {
                            birthDateText = it
                            savedBanner = false
                        },
                        label = { Text("Data de nascimento (dd/MM/aaaa)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("profile_birthdate_input")
                    )

                    OutlinedTextField(
                        value = bloodType,
                        onValueChange = {
                            bloodType = it
                            savedBanner = false
                        },
                        label = { Text("Tipo sanguíneo (ex: O+)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = pediatricianName,
                        onValueChange = {
                            pediatricianName = it
                            savedBanner = false
                        },
                        label = { Text("Pediatra") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = pediatricianPhone,
                        onValueChange = {
                            pediatricianPhone = it
                            savedBanner = false
                        },
                        label = { Text("Telefone do pediatra") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Lembretes no aplicativo", style = MaterialTheme.typography.titleSmall, color = InkNavyDark)
                            Text(
                                "Exibir indicador dourado no sino para vacinas e agenda",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted
                            )
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = {
                                notificationsEnabled = it
                                savedBanner = false
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = NightRoyal)
                        )
                    }

                    if (savedBanner) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SoftSuccessContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Alterações salvas com sucesso!",
                                style = MaterialTheme.typography.labelLarge,
                                color = SoftSuccess,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val parsedBirth = DateUtils.parseDateInput(birthDateText) ?: profile.birthDateMillis
                            onSaveProfile(
                                profile.copy(
                                    name = name.trim().ifBlank { "Athilla" },
                                    subtitle = subtitle.trim().ifBlank { "Meu pequeno universo ♡" },
                                    birthDateMillis = parsedBirth,
                                    bloodType = bloodType.trim(),
                                    pediatricianName = pediatricianName.trim(),
                                    pediatricianPhone = pediatricianPhone.trim(),
                                    notificationsEnabled = notificationsEnabled,
                                    photoUri = photoUri
                                )
                            )
                            savedBanner = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_profile_button")
                    ) {
                        Text("Salvar Perfil", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
