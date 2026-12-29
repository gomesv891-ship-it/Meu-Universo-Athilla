package com.example.ui.screens.diary

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Videocam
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.DiaryAlbumEntity
import com.example.data.local.DiaryCategory
import com.example.data.local.DiaryEntryEntity
import com.example.ui.components.AthillaEmptyStateCard
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.DiaryCategoryDatesIcon
import com.example.ui.components.DiaryCategoryFirstsIcon
import com.example.ui.components.DiaryCategoryMomentsIcon
import com.example.ui.components.DiaryCategoryNotesIcon
import com.example.ui.components.DiaryCategoryPhotosIcon
import com.example.ui.components.DiaryCategoryVideosIcon
import com.example.ui.components.SubScreenTopBar
import com.example.ui.theme.CardMidPearl
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightDeep
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.util.DateUtils
import com.example.util.DiaryMediaStore
import kotlinx.coroutines.launch
import java.io.File

/**
 * Full-featured category detail screen maintaining 100% Athilla starry/pearl visual unity
 * across all 6 Meu Diário sections: Fotos, Momentos, Primeiras vezes, Datas especiais, Vídeos, Anotações.
 */
@Composable
fun DiaryCategoryDetailScreen(
    category: String,
    entries: List<DiaryEntryEntity>,
    albums: List<DiaryAlbumEntity>,
    onBack: () -> Unit,
    onAddNewForCategory: (String) -> Unit,
    onEditEntry: (DiaryEntryEntity) -> Unit,
    onSaveEntry: (DiaryEntryEntity) -> Unit,
    onDeleteEntry: (DiaryEntryEntity) -> Unit,
    onDeleteEntriesByIds: (List<Long>) -> Unit,
    onToggleFavorite: (DiaryEntryEntity) -> Unit,
    onSaveAlbum: (DiaryAlbumEntity) -> Unit,
    onDeleteAlbum: (DiaryAlbumEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var favoritesOnly by remember { mutableStateOf(false) }
    var selectedAlbumId by remember { mutableStateOf<Long?>(null) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showCreateAlbumDialog by remember { mutableStateOf(false) }
    var viewingEntry by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var deletingEntry by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var confirmBatchDelete by remember { mutableStateOf(false) }
    var pendingCameraPhotoFile by remember { mutableStateOf<File?>(null) }
    var pendingVideoFile by remember { mutableStateOf<File?>(null) }

    // Quick gallery import for Fotos (supports selecting multiple photos at once!)
    val quickPhotoMultiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val now = System.currentTimeMillis()
                uris.forEachIndexed { idx, uri ->
                    DiaryMediaStore.copyMediaToPermanentStorage(context, uri, isVideo = false)
                        .onSuccess { saved ->
                            onSaveEntry(
                                DiaryEntryEntity(
                                    title = "Foto de ${DateUtils.formatBirthDateShort(now)}",
                                    content = "",
                                    dateMillis = now + idx,
                                    photoUri = saved,
                                    category = DiaryCategory.FOTOS,
                                    albumId = selectedAlbumId
                                )
                            )
                        }
                }
            }
        }
    }

    val quickCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { ok ->
        val file = pendingCameraPhotoFile
        if (ok && file != null && file.exists() && file.length() > 0L) {
            val now = System.currentTimeMillis()
            onSaveEntry(
                DiaryEntryEntity(
                    title = "Foto de ${DateUtils.formatBirthDateShort(now)}",
                    content = "",
                    dateMillis = now,
                    photoUri = DiaryMediaStore.toFileUriString(file),
                    category = DiaryCategory.FOTOS,
                    albumId = selectedAlbumId
                )
            )
        } else {
            file?.delete()
        }
        pendingCameraPhotoFile = null
    }

    val quickPhotoCameraPerm = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val (file, uri) = DiaryMediaStore.createCameraPhotoTarget(context)
                pendingCameraPhotoFile = file
                quickCameraLauncher.launch(uri)
            }
        }
    }

    val quickVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                DiaryMediaStore.copyMediaToPermanentStorage(context, uri, isVideo = true)
                    .onSuccess { saved ->
                        val now = System.currentTimeMillis()
                        onSaveEntry(
                            DiaryEntryEntity(
                                title = "Vídeo de ${DateUtils.formatBirthDateShort(now)}",
                                content = "",
                                dateMillis = now,
                                videoUri = saved,
                                category = DiaryCategory.VIDEOS
                            )
                        )
                    }
            }
        }
    }

    val quickVideoRecord = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { ok ->
        val file = pendingVideoFile
        if (ok && file != null && file.exists() && file.length() > 0L) {
            val now = System.currentTimeMillis()
            onSaveEntry(
                DiaryEntryEntity(
                    title = "Vídeo de ${DateUtils.formatBirthDateShort(now)}",
                    content = "",
                    dateMillis = now,
                    videoUri = DiaryMediaStore.toFileUriString(file),
                    category = DiaryCategory.VIDEOS
                )
            )
        } else {
            file?.delete()
        }
        pendingVideoFile = null
    }

    val quickVideoCameraPerm = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val (file, uri) = DiaryMediaStore.createCameraVideoTarget(context)
                pendingVideoFile = file
                quickVideoRecord.launch(uri)
            }
        }
    }

    val filteredEntries = remember(entries, category, favoritesOnly, selectedAlbumId) {
        entries.filter { entry ->
            val matchesCat = when (category) {
                DiaryCategory.FOTOS -> entry.category == DiaryCategory.FOTOS || !entry.photoUri.isNullOrBlank()
                DiaryCategory.VIDEOS -> entry.category == DiaryCategory.VIDEOS || !entry.videoUri.isNullOrBlank()
                else -> entry.category == category
            }
            val matchesFav = !favoritesOnly || entry.isFavorite
            val matchesAlbum = selectedAlbumId == null || entry.albumId == selectedAlbumId
            matchesCat && matchesFav && matchesAlbum
        }.sortedByDescending { it.dateMillis }
    }

    val subtitle = when (category) {
        DiaryCategory.FOTOS -> "Galeria organizada por data e álbuns"
        DiaryCategory.MOMENTOS -> "Acontecimentos especiais do cotidiano"
        DiaryCategory.PRIMEIRAS_VEZES -> "Coleção das primeiras conquistas"
        DiaryCategory.DATAS_ESPECIAIS -> "Mesversários, datas comemorativas e reuniões"
        DiaryCategory.VIDEOS -> "Galeria de vídeos com reprodução no app"
        else -> "Histórias, sentimentos e desenvolvimento"
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SubScreenTopBar(
            title = DiaryCategory.label(category),
            subtitle = subtitle,
            onBack = onBack,
            onAddClick = { onAddNewForCategory(category) },
            addContentDescription = "Adicionar em ${DiaryCategory.label(category)}",
            addTestTag = "category_add_button"
        )

        // Category-specific quick action toolbar
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    leadingIcon = {
                        Icon(
                            imageVector = if (favoritesOnly) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Favoritas") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldBright,
                        selectedLabelColor = InkNavyDark,
                        containerColor = NightNavy.copy(alpha = 0.8f),
                        labelColor = Color.White
                    )
                )
            }

            if (category == DiaryCategory.FOTOS) {
                item {
                    CategoryActionPill(
                        label = "Galeria",
                        icon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            quickPhotoMultiPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
                item {
                    CategoryActionPill(
                        label = "Câmera",
                        icon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                runCatching {
                                    val (file, uri) = DiaryMediaStore.createCameraPhotoTarget(context)
                                    pendingCameraPhotoFile = file
                                    quickCameraLauncher.launch(uri)
                                }
                            } else {
                                quickPhotoCameraPerm.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )
                }
                item {
                    CategoryActionPill(
                        label = "+ Álbum",
                        icon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp)) },
                        onClick = { showCreateAlbumDialog = true }
                    )
                }
                item {
                    CategoryActionPill(
                        label = if (multiSelectMode) "Concluir (${selectedIds.size})" else "Selecionar",
                        icon = { Icon(Icons.Rounded.SelectAll, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            multiSelectMode = !multiSelectMode
                            selectedIds = emptySet()
                        }
                    )
                }
            }

            if (category == DiaryCategory.VIDEOS) {
                item {
                    CategoryActionPill(
                        label = "Importar vídeo",
                        icon = { Icon(Icons.Rounded.Videocam, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            quickVideoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    )
                }
                item {
                    CategoryActionPill(
                        label = "Gravar vídeo",
                        icon = { Icon(Icons.Rounded.PlayCircleFilled, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp)) },
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                runCatching {
                                    val (file, uri) = DiaryMediaStore.createCameraVideoTarget(context)
                                    pendingVideoFile = file
                                    quickVideoRecord.launch(uri)
                                }
                            } else {
                                quickVideoCameraPerm.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )
                }
            }
        }

        // Batch delete bar when multi-select is active in Fotos
        if (multiSelectMode && selectedIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${selectedIds.size} selecionada(s)",
                    color = GoldLight,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = { confirmBatchDelete = true },
                    colors = ButtonDefaults.buttonColors(containerColor = SoftDanger),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Excluir selecionadas", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Album chips row for Fotos
        if (category == DiaryCategory.FOTOS && albums.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedAlbumId == null,
                        onClick = { selectedAlbumId = null },
                        label = { Text("Todas as fotos") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color.White,
                            selectedLabelColor = InkNavyDark,
                            containerColor = NightDeep.copy(alpha = 0.7f),
                            labelColor = Color.White
                        )
                    )
                }
                items(albums, key = { it.id }) { album ->
                    FilterChip(
                        selected = selectedAlbumId == album.id,
                        onClick = { selectedAlbumId = if (selectedAlbumId == album.id) null else album.id },
                        label = { Text(album.name) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Excluir álbum ${album.name}",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        if (selectedAlbumId == album.id) selectedAlbumId = null
                                        onDeleteAlbum(album)
                                    }
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color.White,
                            selectedLabelColor = InkNavyDark,
                            containerColor = NightDeep.copy(alpha = 0.7f),
                            labelColor = Color.White
                        )
                    )
                }
            }
        }

        // Main Content
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .weight(1f),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 8.dp,
                bottom = bottomPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (filteredEntries.isEmpty()) {
                item {
                    AthillaEmptyStateCard(
                        title = "Nenhum registro em ${DiaryCategory.label(category)}",
                        message = when (category) {
                            DiaryCategory.FOTOS -> "Adicione fotos da galeria ou tire fotografias agora para montar o álbum do Athilla."
                            DiaryCategory.PRIMEIRAS_VEZES -> "Quando cada primeira conquista acontecer, registre aqui com fotos, data e detalhes especiais."
                            DiaryCategory.VIDEOS -> "Importe ou grave vídeos especiais do Athilla para assistir sempre que quiser."
                            DiaryCategory.ANOTACOES -> "Escreva sobre o dia a dia, sentimentos e o desenvolvimento do bebê."
                            else -> "Registre momentos inesquecíveis da família com fotos, vídeos e datas."
                        },
                        actionLabel = "+ Adicionar agora",
                        onAction = { onAddNewForCategory(category) },
                        icon = {
                            when (category) {
                                DiaryCategory.FOTOS -> DiaryCategoryPhotosIcon(48.dp)
                                DiaryCategory.MOMENTOS -> DiaryCategoryMomentsIcon(48.dp)
                                DiaryCategory.PRIMEIRAS_VEZES -> DiaryCategoryFirstsIcon(48.dp)
                                DiaryCategory.DATAS_ESPECIAIS -> DiaryCategoryDatesIcon(48.dp)
                                DiaryCategory.VIDEOS -> DiaryCategoryVideosIcon(48.dp)
                                else -> DiaryCategoryNotesIcon(48.dp)
                            }
                        }
                    )
                }
            } else if (category == DiaryCategory.FOTOS) {
                // Beautiful 2-column Polaroid photo gallery grouped into rows
                val photoEntries = filteredEntries.filter { !it.photoUri.isNullOrBlank() }
                val rows = photoEntries.chunked(2)
                items(rows) { rowPair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPair.forEach { photoEntry ->
                            val isSelected = photoEntry.id in selectedIds
                            PhotoGalleryCard(
                                entry = photoEntry,
                                multiSelectMode = multiSelectMode,
                                isSelected = isSelected,
                                onClick = {
                                    if (multiSelectMode) {
                                        selectedIds = if (isSelected) selectedIds - photoEntry.id else selectedIds + photoEntry.id
                                    } else {
                                        viewingEntry = photoEntry
                                    }
                                },
                                onToggleFavorite = { onToggleFavorite(photoEntry) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowPair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Rich 3D pearlescent cards for Momentos, Primeiras vezes, Datas especiais, Vídeos, Anotações
                items(filteredEntries, key = { it.id }) { entry ->
                    RichMemoryDetailCard(
                        entry = entry,
                        onOpenMedia = { viewingEntry = entry },
                        onToggleFavorite = { onToggleFavorite(entry) },
                        onEdit = { onEditEntry(entry) },
                        onDelete = { deletingEntry = entry }
                    )
                }
            }
        }
    }

    // Create Album Dialog
    if (showCreateAlbumDialog) {
        var albumName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateAlbumDialog = false },
            containerColor = CardMidPearl,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Novo Álbum de Fotos", color = InkNavyDark, fontWeight = FontWeight.ExtraBold) },
            text = {
                OutlinedTextField(
                    value = albumName,
                    onValueChange = { albumName = it },
                    label = { Text("Nome do álbum (ex.: Primeiro passeio)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (albumName.isNotBlank()) {
                            onSaveAlbum(DiaryAlbumEntity(name = albumName.trim()))
                            showCreateAlbumDialog = false
                        }
                    },
                    enabled = albumName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = NightRoyal)
                ) {
                    Text("Criar álbum", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateAlbumDialog = false }) {
                    Text("Cancelar", color = InkNavyMuted)
                }
            }
        )
    }

    if (viewingEntry != null) {
        val m = viewingEntry!!
        FullScreenMediaViewerDialog(
            photoUri = m.photoUri,
            videoUri = m.videoUri,
            title = m.title,
            subtitle = "${DiaryCategory.label(m.category)} • ${DateUtils.formatBirthDateShort(m.dateMillis)}",
            description = m.content,
            isFavorite = m.isFavorite,
            onToggleFavorite = {
                onToggleFavorite(m)
                viewingEntry = m.copy(isFavorite = !m.isFavorite)
            },
            onEdit = {
                viewingEntry = null
                onEditEntry(m)
            },
            onDelete = {
                viewingEntry = null
                deletingEntry = m
            },
            onDismiss = { viewingEntry = null }
        )
    }

    if (deletingEntry != null) {
        ConfirmDeleteMemoryDialog(
            title = "Confirmar exclusão",
            message = "Tem certeza que deseja excluir \"${deletingEntry!!.title}\"?",
            onConfirm = {
                onDeleteEntry(deletingEntry!!)
                deletingEntry = null
            },
            onDismiss = { deletingEntry = null }
        )
    }

    if (confirmBatchDelete) {
        ConfirmDeleteMemoryDialog(
            title = "Excluir fotos selecionadas?",
            message = "Deseja excluir permanentemente ${selectedIds.size} foto(s) selecionada(s)?",
            onConfirm = {
                onDeleteEntriesByIds(selectedIds.toList())
                selectedIds = emptySet()
                multiSelectMode = false
                confirmBatchDelete = false
            },
            onDismiss = { confirmBatchDelete = false }
        )
    }
}

@Composable
private fun CategoryActionPill(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = NightRoyal,
        border = BorderStroke(1.2.dp, GoldBright.copy(alpha = 0.75f))
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun PhotoGalleryCard(
    entry: DiaryEntryEntity,
    multiSelectMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    AthillaPearlCard(
        modifier = modifier.testTag("photo_tile_${entry.id}"),
        cornerRadius = 20.dp,
        elevation = 10.dp,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(7.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) GoldBright else Color.White,
                        shape = RoundedCornerShape(14.dp)
                    )
            ) {
                AsyncImage(
                    model = entry.photoUri,
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                if (multiSelectMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (isSelected) "Selecionada" else "Não selecionada",
                        tint = if (isSelected) GoldBright else Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(24.dp)
                    )
                } else {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(NightDeep.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favoritar foto",
                                tint = if (entry.isFavorite) GoldBright else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = entry.title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = InkNavyDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 3.dp)
            )
            Text(
                text = DateUtils.formatBirthDateShort(entry.dateMillis),
                style = MaterialTheme.typography.labelSmall,
                color = InkNavyMuted,
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
            )
        }
    }
}

@Composable
private fun RichMemoryDetailCard(
    entry: DiaryEntryEntity,
    onOpenMedia: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val extraThumbs = remember(entry.extraPhotoUris) {
        DiaryMediaStore.parseExtraUris(entry.extraPhotoUris)
    }

    AthillaPearlCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_detail_card_${entry.id}"),
        cornerRadius = 24.dp,
        elevation = 12.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NightRoyal,
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = DateUtils.formatBirthDateShort(entry.dateMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favoritar",
                        tint = if (entry.isFavorite) GoldRich else InkNavyMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Editar", tint = NightRoyal, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir", tint = SoftDanger, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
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

            // Video preview banner (tappable to play inside app!)
            if (!entry.videoUri.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(165.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF153D8B), Color(0xFF041438)))
                        )
                        .border(1.8.dp, GoldBright, RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenMedia),
                    contentAlignment = Alignment.Center
                ) {
                    if (!entry.photoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = entry.photoUri,
                            contentDescription = "Capa do vídeo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x66020B24))
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleFilled,
                            contentDescription = "Reproduzir vídeo",
                            tint = GoldBright,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Toque para reproduzir vídeo",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else if (!entry.photoUri.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                AsyncImage(
                    model = entry.photoUri,
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.4.dp, GoldBright.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenMedia)
                )
            }

            if (extraThumbs.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(extraThumbs) { thumb ->
                        AsyncImage(
                            model = thumb,
                            contentDescription = "Foto adicional",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.2.dp, Color.White, RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenMedia)
                        )
                    }
                }
            }
        }
    }
}
