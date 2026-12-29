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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.MilestoneCategory
import com.example.data.local.MilestoneEntity
import com.example.ui.components.AthillaEmptyStateCard
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.BabyFootprintsIcon
import com.example.ui.components.DiaryCameraIcon
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.CardTopIce
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.util.DateUtils

@Composable
fun DiaryScreen(
    entries: List<DiaryEntryEntity>,
    onBack: () -> Unit,
    onSave: (DiaryEntryEntity) -> Unit,
    onDelete: (DiaryEntryEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    BackHandler(onBack = onBack)
    var editingEntry by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = "Meu Diário",
            subtitle = "Memórias, fotos e registros diários",
            onBack = onBack,
            onAddClick = {
                editingEntry = null
                showDialog = true
            },
            addContentDescription = "Novo registro no diário",
            addTestTag = "add_diary_button"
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
            if (entries.isEmpty()) {
                item {
                    AthillaEmptyStateCard(
                        title = "O diário está pronto",
                        message = "Guarde momentos especiais, fotos e observações do dia a dia organizados por data.",
                        actionLabel = "Escrever primeira memória",
                        onAction = {
                            editingEntry = null
                            showDialog = true
                        },
                        icon = { DiaryCameraIcon(size = 48.dp) }
                    )
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    AthillaPearlCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("diary_card_${entry.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = NightRoyal,
                                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = DateUtils.formatFullDate(entry.dateMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CardTopIce
                                ) {
                                    Text(
                                        text = entry.mood,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkNavyDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        editingEntry = entry
                                        showDialog = true
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Editar registro do diário",
                                        tint = NightRoyal,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(onClick = { onDelete(entry) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Excluir registro do diário",
                                        tint = SoftDanger,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = InkNavyDark
                            )
                            if (entry.content.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = entry.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkNavyMuted
                                )
                            }
                            if (!entry.photoUri.isNullOrBlank()) {
                                Spacer(Modifier.height(10.dp))
                                AsyncImage(
                                    model = entry.photoUri,
                                    contentDescription = "Foto do diário: ${entry.title}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(190.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, GoldBright.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        DiaryFormDialog(
            existing = editingEntry,
            onDismiss = { showDialog = false },
            onSave = {
                onSave(it)
                showDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiaryFormDialog(
    existing: DiaryEntryEntity?,
    onDismiss: () -> Unit,
    onSave: (DiaryEntryEntity) -> Unit
) {
    val context = LocalContext.current
    val moods = listOf("Feliz", "Calmo", "Sonolento", "Curioso", "Agitado")
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var mood by remember { mutableStateOf(existing?.mood ?: moods.first()) }
    var dateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(existing?.dateMillis ?: System.currentTimeMillis())) }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Novo Registro no Diário" else "Editar Registro",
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
                    label = { Text("Título do momento") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("diary_title_input")
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Data (dd/MM/aaaa)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Humor do bebê", style = MaterialTheme.typography.labelLarge, color = InkNavyMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    moods.forEach { item ->
                        FilterChip(
                            selected = mood == item,
                            onClick = { mood = item },
                            label = { Text(item) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightRoyal,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("Observações e história") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri == null) "Adicionar foto" else "Trocar foto")
                }
                if (!photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Pré-visualização da foto selecionada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val parsedDate = DateUtils.parseDateInput(dateText) ?: existing?.dateMillis ?: System.currentTimeMillis()
                        onSave(
                            DiaryEntryEntity(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                content = content.trim(),
                                dateMillis = parsedDate,
                                mood = mood,
                                photoUri = photoUri
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier.testTag("save_diary_button")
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
fun DiscoveriesScreen(
    milestones: List<MilestoneEntity>,
    onBack: () -> Unit,
    onSave: (MilestoneEntity) -> Unit,
    onDelete: (MilestoneEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    BackHandler(onBack = onBack)
    var selectedFilter by remember { mutableStateOf<String?>(null) }
    var editingItem by remember { mutableStateOf<MilestoneEntity?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    val filtered = remember(milestones, selectedFilter) {
        if (selectedFilter == null) milestones else milestones.filter { it.category == selectedFilter }
    }

    val categories = listOf(
        null to "Todas",
        MilestoneCategory.PRIMEIRA_VEZ to "Primeiras vezes",
        MilestoneCategory.MOTOR to "Motor",
        MilestoneCategory.COGNITIVO to "Cognitivo",
        MilestoneCategory.SOCIAL to "Social"
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = "Descobertas",
            subtitle = "Marcos do desenvolvimento e primeiras vezes",
            onBack = onBack,
            onAddClick = {
                editingItem = null
                showDialog = true
            },
            addContentDescription = "Nova descoberta",
            addTestTag = "add_milestone_button"
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { (key, label) ->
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
            if (filtered.isEmpty()) {
                item {
                    AthillaEmptyStateCard(
                        title = "Nenhuma descoberta registrada",
                        message = "Registre o primeiro sorriso, primeiro rolamento, novas habilidades e conquistas inesquecíveis.",
                        actionLabel = "Registrar descoberta",
                        onAction = {
                            editingItem = null
                            showDialog = true
                        },
                        icon = { BabyFootprintsIcon(size = 48.dp) }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    AthillaPearlCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("milestone_card_${item.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = NightRoyal
                                ) {
                                    Text(
                                        text = milestoneCategoryLabel(item.category),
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
                                    onClick = {
                                        editingItem = item
                                        showDialog = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Editar marco", tint = NightRoyal, modifier = Modifier.size(20.dp))
                                }
                                IconButton(onClick = { onDelete(item) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir marco", tint = SoftDanger, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(item.title, style = MaterialTheme.typography.titleLarge, color = InkNavyDark)
                            if (item.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = InkNavyMuted)
                            }
                            if (!item.photoUri.isNullOrBlank()) {
                                Spacer(Modifier.height(10.dp))
                                AsyncImage(
                                    model = item.photoUri,
                                    contentDescription = "Foto da descoberta: ${item.title}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        MilestoneFormDialog(
            existing = editingItem,
            onDismiss = { showDialog = false },
            onSave = {
                onSave(it)
                showDialog = false
            }
        )
    }
}

private fun milestoneCategoryLabel(cat: String): String = when (cat) {
    MilestoneCategory.MOTOR -> "Motor"
    MilestoneCategory.COGNITIVO -> "Cognitivo"
    MilestoneCategory.SOCIAL -> "Social"
    else -> "Primeira vez"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MilestoneFormDialog(
    existing: MilestoneEntity?,
    onDismiss: () -> Unit,
    onSave: (MilestoneEntity) -> Unit
) {
    val context = LocalContext.current
    val categoryList = listOf(
        MilestoneCategory.PRIMEIRA_VEZ,
        MilestoneCategory.MOTOR,
        MilestoneCategory.COGNITIVO,
        MilestoneCategory.SOCIAL
    )
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: MilestoneCategory.PRIMEIRA_VEZ) }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var dateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(existing?.dateMillis ?: System.currentTimeMillis())) }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }

    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = com.example.util.DiaryMediaStore.copyMediaToPermanentStorage(
                    context = context,
                    sourceUri = uri,
                    isVideo = false
                ).getOrNull() ?: uri.toString()
                photoUri = copied
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = if (existing == null) "Nova Descoberta" else "Editar Descoberta",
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
                    label = { Text("Conquista ou marco") },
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
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categoryList.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(milestoneCategoryLabel(item)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NightRoyal,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Detalhes especiais") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUri == null) "Adicionar foto" else "Alterar foto")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        val parsed = DateUtils.parseDateInput(dateText) ?: existing?.dateMillis ?: System.currentTimeMillis()
                        onSave(
                            MilestoneEntity(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                category = category,
                                description = description.trim(),
                                dateMillis = parsed,
                                photoUri = photoUri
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
