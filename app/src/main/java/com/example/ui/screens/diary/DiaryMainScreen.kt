package com.example.ui.screens.diary

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BabyProfileEntity
import com.example.data.local.DiaryAlbumEntity
import com.example.data.local.DiaryCategory
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.DiaryMonthCoverEntity
import com.example.ui.components.AthillaPearlCard
import com.example.ui.components.BabyFootprintsIcon
import com.example.ui.components.DiaryBlueCameraIcon
import com.example.ui.components.DiaryCalendarStarIcon
import com.example.ui.components.DiaryCategoryDatesIcon
import com.example.ui.components.DiaryCategoryFirstsIcon
import com.example.ui.components.DiaryCategoryMomentsIcon
import com.example.ui.components.DiaryCategoryNotesIcon
import com.example.ui.components.DiaryCategoryPhotosIcon
import com.example.ui.components.DiaryCategoryVideosIcon
import com.example.ui.components.DiaryMemoriesStackIcon
import com.example.ui.components.GlowingStarAccent
import com.example.ui.components.GoldenCrownBadge
import com.example.ui.components.GoldenRibbonBow
import com.example.ui.components.PearlCardTone
import com.example.ui.components.PuffyGoldHeartIcon
import com.example.ui.components.TimelineClockIcon
import com.example.ui.theme.CardDividerBlue
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldRich
import com.example.ui.theme.InkNavyDark
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.NightDeep
import com.example.ui.theme.NightNavy
import com.example.ui.theme.NightRoyal
import com.example.ui.theme.SoftDanger
import com.example.ui.viewmodel.DiarySummaryStats
import com.example.util.DateUtils
import com.example.util.DiaryMediaStore
import kotlinx.coroutines.launch

/**
 * Root coordinator for the complete Meu Diário module: switches cleanly between the exact
 * approved Meu Diário main screen and any of the 6 functional memory category sections.
 */
@Composable
fun DiaryModuleScreen(
    profile: BabyProfileEntity,
    entries: List<DiaryEntryEntity>,
    albums: List<DiaryAlbumEntity>,
    monthCovers: List<DiaryMonthCoverEntity>,
    stats: DiarySummaryStats,
    onBackToHome: () -> Unit,
    onUpdateBabyPhoto: (String?) -> Unit,
    onSaveEntry: (DiaryEntryEntity) -> Unit,
    onDeleteEntry: (DiaryEntryEntity) -> Unit,
    onDeleteEntriesByIds: (List<Long>) -> Unit,
    onToggleFavorite: (DiaryEntryEntity) -> Unit,
    onSaveAlbum: (DiaryAlbumEntity) -> Unit,
    onDeleteAlbum: (DiaryAlbumEntity) -> Unit,
    onSaveMonthCover: (DiaryMonthCoverEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    var activeCategory by remember { mutableStateOf<String?>(null) }
    var showNewMemoryDialog by remember { mutableStateOf(false) }
    var newMemoryInitialCategory by remember { mutableStateOf(DiaryCategory.MOMENTOS) }
    var newMemoryInitialDateMillis by remember { mutableStateOf<Long?>(null) }
    var editingMemory by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(statusBanner) {
        if (statusBanner != null) {
            kotlinx.coroutines.delay(2500)
            statusBanner = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (activeCategory == null) {
            DiaryMainScreen(
                profile = profile,
                entries = entries,
                monthCovers = monthCovers,
                stats = stats,
                onBack = onBackToHome,
                onOpenCategory = { activeCategory = it },
                onUpdateBabyPhoto = { uri ->
                    onUpdateBabyPhoto(uri)
                    statusBanner = if (uri != null) "Foto do Athilla atualizada!" else "Foto removida."
                },
                onSaveMonthCover = { cover ->
                    onSaveMonthCover(cover)
                    statusBanner = "Capa de ${DateUtils.formatMonthPill(cover.monthKey)} salva!"
                },
                onOpenNewMemory = { defaultDate ->
                    editingMemory = null
                    newMemoryInitialCategory = DiaryCategory.MOMENTOS
                    newMemoryInitialDateMillis = defaultDate
                    showNewMemoryDialog = true
                },
                onEditMemory = { entry ->
                    editingMemory = entry
                    showNewMemoryDialog = true
                },
                onDeleteMemory = { entry ->
                    onDeleteEntry(entry)
                    statusBanner = "Lembrança excluída."
                },
                onToggleFavorite = onToggleFavorite,
                bottomPadding = bottomPadding
            )
        } else {
            DiaryCategoryDetailScreen(
                category = activeCategory!!,
                entries = entries,
                albums = albums,
                onBack = { activeCategory = null },
                onAddNewForCategory = { cat ->
                    editingMemory = null
                    newMemoryInitialCategory = cat
                    newMemoryInitialDateMillis = System.currentTimeMillis()
                    showNewMemoryDialog = true
                },
                onEditEntry = { entry ->
                    editingMemory = entry
                    showNewMemoryDialog = true
                },
                onSaveEntry = { entry ->
                    onSaveEntry(entry)
                    statusBanner = "Salvo com sucesso!"
                },
                onDeleteEntry = { entry ->
                    onDeleteEntry(entry)
                    statusBanner = "Registro excluído."
                },
                onDeleteEntriesByIds = { ids ->
                    onDeleteEntriesByIds(ids)
                    statusBanner = "${ids.size} foto(s) excluída(s)."
                },
                onToggleFavorite = onToggleFavorite,
                onSaveAlbum = { album ->
                    onSaveAlbum(album)
                    statusBanner = "Álbum \"${album.name}\" salvo!"
                },
                onDeleteAlbum = { album ->
                    onDeleteAlbum(album)
                    statusBanner = "Álbum excluído."
                },
                bottomPadding = bottomPadding
            )
        }

        // Subtle confirmation toast pill at top
        if (statusBanner != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(22.dp),
                color = NightDeep.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, GoldBright),
                shadowElevation = 10.dp
            ) {
                Text(
                    text = statusBanner!!,
                    style = MaterialTheme.typography.labelLarge,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }

    if (showNewMemoryDialog) {
        NewOrEditMemoryDialog(
            existing = editingMemory,
            initialCategory = newMemoryInitialCategory,
            initialDateMillis = newMemoryInitialDateMillis,
            albums = albums,
            onDismiss = {
                showNewMemoryDialog = false
                editingMemory = null
            },
            onSave = { entry ->
                onSaveEntry(entry)
                showNewMemoryDialog = false
                editingMemory = null
                statusBanner = "Lembrança salva em Nossa História ♡"
            }
        )
    }
}

@Composable
private fun DiaryMainScreen(
    profile: BabyProfileEntity,
    entries: List<DiaryEntryEntity>,
    monthCovers: List<DiaryMonthCoverEntity>,
    stats: DiarySummaryStats,
    onBack: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onUpdateBabyPhoto: (String?) -> Unit,
    onSaveMonthCover: (DiaryMonthCoverEntity) -> Unit,
    onOpenNewMemory: (Long?) -> Unit,
    onEditMemory: (DiaryEntryEntity) -> Unit,
    onDeleteMemory: (DiaryEntryEntity) -> Unit,
    onToggleFavorite: (DiaryEntryEntity) -> Unit,
    bottomPadding: PaddingValues
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val timelineMonths = remember(profile.birthDateMillis, entries, monthCovers) {
        DateUtils.buildTimelineMonthKeys(
            birthMillis = profile.birthDateMillis,
            entryDateMillis = entries.map { it.dateMillis },
            customMonthKeys = monthCovers.map { it.monthKey }
        )
    }

    // Default to current month if in timeline, otherwise latest non-future or birth+2
    val defaultMonthKey = remember(timelineMonths) {
        val todayKey = DateUtils.toMonthKey(System.currentTimeMillis())
        when {
            todayKey in timelineMonths -> todayKey
            timelineMonths.size >= 3 -> timelineMonths[2]
            else -> timelineMonths.firstOrNull() ?: "2026-10"
        }
    }
    var selectedMonthKey by remember { mutableStateOf(defaultMonthKey) }
    LaunchedEffect(timelineMonths) {
        if (selectedMonthKey !in timelineMonths && timelineMonths.isNotEmpty()) {
            selectedMonthKey = timelineMonths.first()
        }
    }

    val coverByKey = remember(monthCovers) { monthCovers.associateBy { it.monthKey } }
    val selectedMonthIndex = timelineMonths.indexOf(selectedMonthKey).coerceAtLeast(0)
    val monthsSinceBirth = remember(profile.birthDateMillis, selectedMonthKey) {
        DateUtils.monthsBetween(profile.birthDateMillis, selectedMonthKey)
    }

    val activeCover = remember(coverByKey, selectedMonthKey, profile.birthDateMillis, monthsSinceBirth) {
        coverByKey[selectedMonthKey] ?: DiaryMonthCoverEntity(
            monthKey = selectedMonthKey,
            title = DateUtils.defaultMonthTitle(monthsSinceBirth),
            dateMillis = DateUtils.monthDateForBaby(profile.birthDateMillis, selectedMonthKey),
            description = "",
            mainPhotoUri = null,
            extraPhotoUris = ""
        )
    }

    val monthEntries = remember(entries, selectedMonthKey) {
        entries.filter { DateUtils.toMonthKey(it.dateMillis) == selectedMonthKey }
            .sortedByDescending { it.dateMillis }
    }

    // Dialog states
    var showBabyPhotoMenu by remember { mutableStateOf(false) }
    var showMonthMainPhotoMenu by remember { mutableStateOf(false) }
    var showEditMonthCoverDialog by remember { mutableStateOf(false) }
    var viewingMedia by remember { mutableStateOf<DiaryEntryEntity?>(null) }
    var viewingPlainPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deletingEntry by remember { mutableStateOf<DiaryEntryEntity?>(null) }

    val extraMonthPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val added = mutableListOf<String>()
                uris.forEach { uri ->
                    DiaryMediaStore.copyMediaToPermanentStorage(context, uri, isVideo = false)
                        .onSuccess { added.add(it) }
                }
                if (added.isNotEmpty()) {
                    val existing = DiaryMediaStore.parseExtraUris(activeCover.extraPhotoUris)
                    onSaveMonthCover(
                        activeCover.copy(
                            extraPhotoUris = DiaryMediaStore.encodeExtraUris(existing + added)
                        )
                    )
                }
            }
        }
    }

    val pillListState = rememberLazyListState()
    LaunchedEffect(selectedMonthIndex) {
        if (selectedMonthIndex in timelineMonths.indices) {
            pillListState.animateScrollToItem((selectedMonthIndex - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomPadding.calculateBottomPadding() + 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Exact Approved Meu Diário Header + Nossa História Card nestled right below
            Box(modifier = Modifier.fillMaxWidth()) {
                DiaryHeroHeader(onBack = onBack)

                // Cartão NOSSA HISTÓRIA overlapping bottom of header cloud edge cleanly
                NossaHistoriaCard(
                    babyName = profile.name,
                    photoUri = profile.photoUri,
                    stats = stats,
                    onAvatarClick = { showBabyPhotoMenu = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 100.dp, start = 12.dp, end = 12.dp)
                )
            }

            Spacer(Modifier.height(10.dp))

            // 2. Six Memory Categories Row (exact approved single-row 6-tile pearlescent bar)
            DiarySixCategoriesRow(
                onOpenCategory = onOpenCategory,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
            )

            Spacer(Modifier.height(12.dp))

            // 3. Linha do Tempo Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimelineClockIcon(size = 24.dp)
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Linha do Tempo",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    ),
                    color = Color.White
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "♡",
                    color = GoldBright,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.8.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(GoldLight, GoldBright, GoldRich.copy(alpha = 0.25f))
                            )
                        )
                )
            }

            Spacer(Modifier.height(9.dp))

            // 4. Month Navigation Pills Row (< Out 2026 | Nov 2026 | Dez 2026 | Jan 2027 >)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallCircleNavArrow(
                    isLeft = true,
                    enabled = selectedMonthIndex > 0,
                    onClick = {
                        if (selectedMonthIndex > 0) {
                            selectedMonthKey = timelineMonths[selectedMonthIndex - 1]
                        }
                    }
                )
                LazyRow(
                    state = pillListState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(timelineMonths) { _, key ->
                        val isSelected = key == selectedMonthKey
                        MonthPillChip(
                            label = DateUtils.formatMonthPill(key),
                            selected = isSelected,
                            onClick = { selectedMonthKey = key }
                        )
                    }
                }
                SmallCircleNavArrow(
                    isLeft = false,
                    enabled = selectedMonthIndex < timelineMonths.lastIndex,
                    onClick = {
                        if (selectedMonthIndex < timelineMonths.lastIndex) {
                            selectedMonthKey = timelineMonths[selectedMonthIndex + 1]
                        }
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

            // 5. Customizable Monthly Cover Polaroid Card ("Meu segundo mês ♡")
            MonthCoverPolaroidCard(
                cover = activeCover,
                monthEntries = monthEntries,
                onMainPhotoClick = { showMonthMainPhotoMenu = true },
                onEditCoverClick = { showEditMonthCoverDialog = true },
                onThumbnailClick = { photo ->
                    viewingPlainPhoto = photo to activeCover.title
                },
                onAddMorePhotosClick = {
                    extraMonthPhotoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(12.dp))

            // 6. Bottom Golden-Line Cloud Timeline (Meu nascimento — 1º mês — 2º mês — Próximos momentos)
            GoldenCloudTimelineRow(
                birthDateMillis = profile.birthDateMillis,
                timelineMonths = timelineMonths,
                coverByKey = coverByKey,
                selectedMonthKey = selectedMonthKey,
                onSelectMonth = { selectedMonthKey = it },
                onNextMomentsClick = { onOpenNewMemory(activeCover.dateMillis) },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))

            // 7. Prominent 3D "+ Nova Lembrança" Gold-Rimmed Button
            NewMemoryPrimaryButton(
                onClick = { onOpenNewMemory(activeCover.dateMillis) },
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .testTag("diary_new_memory_button")
            )

            // 8. Chronological Golden-Line Events for the Selected Month (real persisted memories!)
            if (monthEntries.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                MonthTimelineEventsSection(
                    monthKey = selectedMonthKey,
                    entries = monthEntries,
                    onEntryPhotoClick = { viewingMedia = it },
                    onEditEntry = onEditMemory,
                    onDeleteEntry = { deletingEntry = it },
                    onToggleFavorite = onToggleFavorite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                )
            }
        }
    }

    // --- Dialogs ---
    if (showBabyPhotoMenu) {
        PhotoActionMenuDialog(
            title = "Foto de ${profile.name}",
            hasExistingPhoto = !profile.photoUri.isNullOrBlank(),
            isCircularFrame = true,
            aspectRatio = 1f,
            onDismiss = { showBabyPhotoMenu = false },
            onPhotoReady = { saved ->
                onUpdateBabyPhoto(saved)
                showBabyPhotoMenu = false
            },
            onRemovePhoto = {
                onUpdateBabyPhoto(null)
            }
        )
    }

    if (showMonthMainPhotoMenu) {
        PhotoActionMenuDialog(
            title = "Foto principal — ${DateUtils.formatMonthPill(selectedMonthKey)}",
            hasExistingPhoto = !activeCover.mainPhotoUri.isNullOrBlank(),
            isCircularFrame = false,
            aspectRatio = 0.85f,
            onDismiss = { showMonthMainPhotoMenu = false },
            onPhotoReady = { saved ->
                onSaveMonthCover(activeCover.copy(mainPhotoUri = saved))
                showMonthMainPhotoMenu = false
            },
            onRemovePhoto = {
                onSaveMonthCover(activeCover.copy(mainPhotoUri = null))
            }
        )
    }

    if (showEditMonthCoverDialog) {
        EditMonthCoverDialog(
            cover = activeCover,
            onDismiss = { showEditMonthCoverDialog = false },
            onSave = { updated ->
                onSaveMonthCover(updated)
                showEditMonthCoverDialog = false
            }
        )
    }

    if (viewingMedia != null) {
        val m = viewingMedia!!
        FullScreenMediaViewerDialog(
            photoUri = m.photoUri,
            videoUri = m.videoUri,
            title = m.title,
            subtitle = "${DiaryCategory.label(m.category)} • ${DateUtils.formatBirthDateShort(m.dateMillis)}",
            description = m.content,
            isFavorite = m.isFavorite,
            onToggleFavorite = {
                onToggleFavorite(m)
                viewingMedia = m.copy(isFavorite = !m.isFavorite)
            },
            onEdit = {
                viewingMedia = null
                onEditMemory(m)
            },
            onDelete = {
                viewingMedia = null
                deletingEntry = m
            },
            onDismiss = { viewingMedia = null }
        )
    }

    if (viewingPlainPhoto != null) {
        FullScreenMediaViewerDialog(
            photoUri = viewingPlainPhoto!!.first,
            title = viewingPlainPhoto!!.second,
            subtitle = DateUtils.formatMonthHeaderUpper(selectedMonthKey),
            onDismiss = { viewingPlainPhoto = null }
        )
    }

    if (deletingEntry != null) {
        ConfirmDeleteMemoryDialog(
            title = "Excluir lembrança?",
            message = "Deseja remover \"${deletingEntry!!.title}\" permanentemente do Meu Diário?",
            onConfirm = {
                onDeleteMemory(deletingEntry!!)
                deletingEntry = null
            },
            onDismiss = { deletingEntry = null }
        )
    }
}

@Composable
private fun DiaryHeroHeader(onBack: () -> Unit) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_diary_header_clean)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        AsyncImage(
            model = R.drawable.img_diary_header_clean,
            contentDescription = "Cabeçalho Meu Diário com caderno dourado, caligrafia Meu Diário, Cada momento uma lembrança para sempre, bebê Athilla com touca de duas orelhinhas, ursinho e lua crescente",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.FillWidth,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1024f / 248f)
        )

        // Exact Top-Left Interactive Circular Sapphire Back Button
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 8.dp, start = 6.dp)
                .testTag("diary_back_button")
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(8.dp, CircleShape, ambientColor = Color(0xFF5D92FF), spotColor = Color(0xFF5D92FF))
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF1D4CA8), Color(0xFF061B4D))))
                    .border(
                        width = 1.6.dp,
                        brush = Brush.linearGradient(listOf(Color(0xFF8CB9FF), Color(0xFF2855A8))),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Voltar para Início",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun NossaHistoriaCard(
    babyName: String,
    photoUri: String?,
    stats: DiarySummaryStats,
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lastDateText = stats.lastMemoryDateMillis?.let { DateUtils.formatBirthDateShort(it) } ?: "Sem registros"

    Box(modifier = modifier) {
        // Horizontal pearlescent card shifted slightly down so crown & circle rim sit proudly
        AthillaPearlCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp)
                .testTag("nossa_historia_card"),
            cornerRadius = 26.dp,
            elevation = 16.dp,
            tone = PearlCardTone.WARM_PEARL
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 98.dp, end = 10.dp, top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PuffyGoldHeartIcon(size = 15.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Nossa História",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.5.sp
                            ),
                            color = InkNavyDark
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Lembranças
                        Column(
                            modifier = Modifier.weight(0.95f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            DiaryMemoriesStackIcon(size = 24.dp)
                            Text(
                                text = stats.totalMemories.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp
                                ),
                                color = InkNavyDark
                            )
                            Text(
                                text = "Lembranças",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = InkNavyDark,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(42.dp)
                                .background(CardDividerBlue.copy(alpha = 0.65f))
                        )

                        // Fotos
                        Column(
                            modifier = Modifier.weight(0.80f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            DiaryBlueCameraIcon(size = 24.dp)
                            Text(
                                text = stats.totalPhotos.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp
                                ),
                                color = InkNavyDark
                            )
                            Text(
                                text = "Fotos",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = InkNavyDark,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(42.dp)
                                .background(CardDividerBlue.copy(alpha = 0.65f))
                        )

                        // Última lembrança
                        Column(
                            modifier = Modifier
                                .weight(1.30f)
                                .padding(start = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            DiaryCalendarStarIcon(size = 24.dp)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "Última lembrança",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                color = InkNavyDark,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = lastDateText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = InkNavyDark,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Overlapping Left Circular Gold-Rimmed Customizable Profile Photo + Golden Crown
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 4.dp, top = 4.dp)
                .size(92.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .shadow(10.dp, CircleShape, ambientColor = GoldRich, spotColor = GoldBright)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFF1A4BA6), Color(0xFF0A245E))))
                    .border(
                        width = 3.5.dp,
                        brush = Brush.linearGradient(listOf(GoldLight, GoldBright, GoldRich, GoldBright)),
                        shape = CircleShape
                    )
                    .clickable(onClick = onAvatarClick)
                    .testTag("nossa_historia_avatar"),
                contentAlignment = Alignment.Center
            ) {
                if (!photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Foto de perfil do $babyName (toque para personalizar)",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = "Adicionar foto de $babyName",
                            tint = GoldLight,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Foto",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }

            // Golden Crown perched on top-left rim
            GoldenCrownBadge(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = (-6).dp, y = (-16).dp)
                    .size(width = 38.dp, height = 24.dp)
                    .graphicsLayer { rotationZ = -12f }
            )

            // Tiny puffy golden heart at bottom-right rim
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = (-2).dp)
            ) {
                PuffyGoldHeartIcon(size = 18.dp)
            }
        }
    }
}

@Composable
private fun DiarySixCategoriesRow(
    onOpenCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        DiaryCategoryTile(
            label = "Fotos",
            testTag = "diary_cat_photos",
            modifier = Modifier.weight(1f),
            onClick = { onOpenCategory(DiaryCategory.FOTOS) },
            icon = { DiaryCategoryPhotosIcon(size = 30.dp) }
        )
        DiaryCategoryTile(
            label = "Momentos",
            testTag = "diary_cat_moments",
            modifier = Modifier.weight(1f),
            onClick = { onOpenCategory(DiaryCategory.MOMENTOS) },
            icon = { DiaryCategoryMomentsIcon(size = 30.dp) }
        )
        DiaryCategoryTile(
            label = "Primeiras\nvezes",
            testTag = "diary_cat_firsts",
            modifier = Modifier.weight(1f),
            onClick = { onOpenCategory(DiaryCategory.PRIMEIRAS_VEZES) },
            icon = { DiaryCategoryFirstsIcon(size = 30.dp) }
        )
        DiaryCategoryTile(
            label = "Datas\nespeciais",
            testTag = "diary_cat_dates",
            modifier = Modifier.weight(1f),
            onClick = { onOpenCategory(DiaryCategory.DATAS_ESPECIAIS) },
            icon = { DiaryCategoryDatesIcon(size = 30.dp) }
        )
        DiaryCategoryTile(
            label = "Vídeos",
            testTag = "diary_cat_videos",
            modifier = Modifier.weight(1f),
            onClick = { onOpenCategory(DiaryCategory.VIDEOS) },
            icon = { DiaryCategoryVideosIcon(size = 30.dp) }
        )
        DiaryCategoryTile(
            label = "Anotações",
            testTag = "diary_cat_notes",
            modifier = Modifier.weight(1f),
            onClick = { onOpenCategory(DiaryCategory.ANOTACOES) },
            icon = { DiaryCategoryNotesIcon(size = 30.dp) }
        )
    }
}

@Composable
private fun DiaryCategoryTile(
    label: String,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    AthillaPearlCard(
        modifier = modifier
            .height(74.dp)
            .testTag(testTag),
        cornerRadius = 17.dp,
        elevation = 10.dp,
        tone = PearlCardTone.WARM_PEARL,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 9.4.sp,
                    lineHeight = 10.6.sp,
                    letterSpacing = (-0.25).sp
                ),
                color = InkNavyDark,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
private fun SmallCircleNavArrow(
    isLeft: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        enabled = enabled
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(if (enabled) Color(0xFFF3F6FE) else Color(0x88D0D9EC))
                .border(1.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isLeft) Icons.AutoMirrored.Rounded.KeyboardArrowLeft else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = if (isLeft) "Mês anterior" else "Próximo mês",
                tint = if (enabled) InkNavyDark else InkNavyMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MonthPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .height(36.dp)
            .then(
                if (selected) {
                    Modifier
                        .shadow(10.dp, shape, ambientColor = GoldRich, spotColor = GoldBright)
                        .clip(shape)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF1A4FA8), NightNavy, NightDeep))
                        )
                        .border(
                            width = 2.2.dp,
                            brush = Brush.linearGradient(listOf(GoldLight, GoldBright, GoldRich, GoldBright)),
                            shape = shape
                        )
                } else {
                    Modifier
                        .shadow(5.dp, shape, ambientColor = Color(0x66041033))
                        .clip(shape)
                        .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFE6ECFA))))
                        .border(1.dp, Color.White, shape)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 12.5.sp
            ),
            color = if (selected) Color.White else InkNavyDark,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun MonthCoverPolaroidCard(
    cover: DiaryMonthCoverEntity,
    monthEntries: List<DiaryEntryEntity>,
    onMainPhotoClick: () -> Unit,
    onEditCoverClick: () -> Unit,
    onThumbnailClick: (String) -> Unit,
    onAddMorePhotosClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Combine extra photos from this month's cover + real photos from this month's memories (deduplicated)
    val allExtraPhotos = remember(cover, monthEntries) {
        val list = linkedSetOf<String>()
        DiaryMediaStore.parseExtraUris(cover.extraPhotoUris).forEach { list.add(it) }
        monthEntries.forEach { entry ->
            entry.photoUri?.takeIf { it.isNotBlank() && it != cover.mainPhotoUri }?.let { list.add(it) }
            DiaryMediaStore.parseExtraUris(entry.extraPhotoUris).forEach {
                if (it != cover.mainPhotoUri) list.add(it)
            }
        }
        list.toList()
    }

    val visibleThumbs = allExtraPhotos.take(3)
    val overflowCount = (allExtraPhotos.size - 3).coerceAtLeast(0)

    AthillaPearlCard(
        modifier = modifier.testTag("month_cover_card"),
        cornerRadius = 26.dp,
        elevation = 16.dp,
        tone = PearlCardTone.WARM_PEARL
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Tilted Cream-Bordered Polaroid Frame + Golden Silk Bow + Heart Stamp
            Box(
                modifier = Modifier
                    .weight(0.45f)
                    .padding(end = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.84f)
                        .graphicsLayer { rotationZ = -4.2f }
                        .shadow(10.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x88041033))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFFF8E8))
                        .border(2.dp, Color(0xFFF2D9A0), RoundedCornerShape(16.dp))
                        .clickable(onClick = onMainPhotoClick)
                        .padding(6.dp)
                        .testTag("month_cover_main_photo"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF153E8D), Color(0xFF0A245B)))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!cover.mainPhotoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = cover.mainPhotoUri,
                                contentDescription = "Fotografia principal de ${cover.title}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CameraAlt,
                                    contentDescription = "Adicionar foto da capa",
                                    tint = GoldLight,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Toque para\nadicionar foto",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp,
                                        lineHeight = 13.sp
                                    ),
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Golden silk bow perched on top-left corner of the Polaroid
                GoldenRibbonBow(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = (-8).dp, y = (-8).dp)
                        .size(48.dp)
                )

                // Cute cream Polaroid heart stamp at bottom-right corner
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 4.dp, y = 4.dp)
                        .graphicsLayer { rotationZ = 10f }
                        .size(30.dp)
                        .shadow(4.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFF8E8))
                        .border(1.2.dp, Color(0xFFE7C785), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    PuffyGoldHeartIcon(size = 17.dp)
                }
            }

            // Right Side: Golden Title Ribbon + ... Button + Date + Description + Thumbnails
            Column(
                modifier = Modifier.weight(0.55f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Golden ribbon title banner
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFFFE99A), Color(0xFFFFD866), Color(0xFFFFCC4D))
                                )
                            )
                            .border(1.2.dp, Color(0xFFE5AE35), RoundedCornerShape(10.dp))
                            .clickable(onClick = onEditCoverClick)
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cover.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            ),
                            color = InkNavyDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onEditCoverClick,
                        modifier = Modifier.testTag("edit_month_cover_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .shadow(4.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color(0xFFEBF1FD))
                                .border(1.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Personalizar capa do mês",
                                tint = InkNavyDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Date row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DiaryCalendarStarIcon(size = 16.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = DateUtils.formatBirthDateShort(cover.dateMillis),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = InkNavyDark
                    )
                }

                // Special description
                Text(
                    text = cover.description.ifBlank {
                        "Toque em ••• para escrever uma descrição especial deste mês ♡"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = if (cover.description.isBlank()) FontWeight.Medium else FontWeight.SemiBold,
                        fontStyle = if (cover.description.isBlank()) FontStyle.Italic else FontStyle.Normal
                    ),
                    color = if (cover.description.isBlank()) InkNavyMuted else InkNavyDark,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.clickable(onClick = onEditCoverClick)
                )

                Spacer(Modifier.height(2.dp))

                // Additional Thumbnails Row + "+N fotos" / "+ Foto" tile
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleThumbs.forEach { thumb ->
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.4.dp, Color.White, RoundedCornerShape(10.dp))
                                .clickable { onThumbnailClick(thumb) }
                        ) {
                            AsyncImage(
                                model = thumb,
                                contentDescription = "Miniatura do mês",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Fill empty slots visually or show +N fotos / + Foto trigger
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(3.dp, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF6F1EE))
                            .border(1.2.dp, Color.White, RoundedCornerShape(10.dp))
                            .clickable(onClick = onAddMorePhotosClick)
                            .testTag("add_month_extra_photos_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (overflowCount > 0) "+$overflowCount" else "+",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp
                                ),
                                color = InkNavyDark
                            )
                            Text(
                                text = "fotos",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp
                                ),
                                color = InkNavyDark
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoldenCloudTimelineRow(
    birthDateMillis: Long,
    timelineMonths: List<String>,
    coverByKey: Map<String, DiaryMonthCoverEntity>,
    selectedMonthKey: String,
    onSelectMonth: (String) -> Unit,
    onNextMomentsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayMonths = remember(timelineMonths) { timelineMonths.take(4) }

    Box(modifier = modifier) {
        // Glowing golden horizontal connector line behind the cloud badges
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp)
        ) {
            val lineY = 20.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(Color.Transparent, GoldBright, GoldLight, GoldBright, Color.Transparent)
                ),
                start = Offset(24.dp.toPx(), lineY),
                end = Offset(size.width - 24.dp.toPx(), lineY),
                strokeWidth = 2.6.dp.toPx()
            )
            // Small golden connector dots between milestones
            val dots = listOf(0.27f, 0.50f, 0.73f)
            dots.forEach { fx ->
                drawCircle(
                    brush = Brush.radialGradient(listOf(GoldLight, GoldBright, GoldDeep)),
                    radius = 4.2.dp.toPx(),
                    center = Offset(size.width * fx, lineY)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            displayMonths.take(3).forEachIndexed { idx, monthKey ->
                val monthsSince = DateUtils.monthsBetween(birthDateMillis, monthKey)
                val dateMillis = coverByKey[monthKey]?.dateMillis
                    ?: DateUtils.monthDateForBaby(birthDateMillis, monthKey)
                val isSelected = monthKey == selectedMonthKey
                CloudMilestoneNode(
                    title = DateUtils.shortCloudLabel(monthsSince),
                    dateSubtitle = DateUtils.formatShortDayMonthYear(dateMillis),
                    selected = isSelected,
                    onClick = { onSelectMonth(monthKey) },
                    badge = {
                        when (idx) {
                            0 -> BabyFootprintsIcon(size = 24.dp)
                            1 -> PuffyGoldHeartIcon(size = 24.dp)
                            else -> GlowingStarAccent(modifier = Modifier.size(28.dp))
                        }
                    }
                )
            }

            // 4th Cloud: "Próximos momentos"
            CloudMilestoneNode(
                title = "Próximos\nmomentos",
                dateSubtitle = null,
                selected = false,
                onClick = onNextMomentsClick,
                badge = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Adicionar próximos momentos",
                        tint = InkNavyDark,
                        modifier = Modifier.size(22.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun CloudMilestoneNode(
    title: String,
    dateSubtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    badge: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .width(92.dp)
            .height(94.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.TopCenter
    ) {
        // Sculpted fluffy cloud body
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .align(Alignment.BottomCenter)
        ) {
            val w = size.width
            val h = size.height
            val cloudPath = Path().apply {
                moveTo(w * 0.18f, h * 0.88f)
                cubicTo(w * 0.00f, h * 0.88f, w * 0.00f, h * 0.42f, w * 0.16f, h * 0.38f)
                cubicTo(w * 0.18f, h * 0.12f, w * 0.40f, h * 0.08f, w * 0.50f, h * 0.14f)
                cubicTo(w * 0.60f, h * 0.08f, w * 0.82f, h * 0.12f, w * 0.84f, h * 0.38f)
                cubicTo(w * 1.00f, h * 0.42f, w * 1.00f, h * 0.88f, w * 0.82f, h * 0.88f)
                close()
            }
            if (selected) {
                drawPath(
                    cloudPath,
                    color = GoldBright.copy(alpha = 0.52f),
                    style = Stroke(width = 8.dp.toPx())
                )
            }
            drawPath(
                cloudPath,
                brush = if (selected) {
                    Brush.verticalGradient(listOf(Color(0xFFFFFBF0), Color(0xFFFFEEB6)))
                } else {
                    Brush.verticalGradient(listOf(Color.White, Color(0xFFEAF0FC)))
                }
            )
            drawPath(
                cloudPath,
                color = if (selected) GoldBright else Color.White,
                style = Stroke(width = if (selected) 2.2.dp.toPx() else 1.4.dp.toPx())
            )
        }

        // Top Circular Icon Badge
        Box(
            modifier = Modifier
                .size(34.dp)
                .shadow(6.dp, CircleShape, ambientColor = if (selected) GoldBright else Color(0x55041033))
                .clip(CircleShape)
                .background(if (selected) Color(0xFFFFF4CC) else Color.White)
                .border(
                    width = if (selected) 2.dp else 1.2.dp,
                    color = if (selected) GoldBright else Color(0xFFDDE6FA),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            badge()
        }

        // Text inside cloud
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 10.sp,
                    lineHeight = 11.2.sp
                ),
                color = InkNavyDark,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            if (!dateSubtitle.isNullOrBlank()) {
                Text(
                    text = dateSubtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.6.sp
                    ),
                    color = InkNavyMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun NewMemoryPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = modifier
            .height(54.dp)
            .shadow(16.dp, shape, ambientColor = GoldRich, spotColor = GoldBright)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF1D56BC),
                        0.5f to Color(0xFF0C317B),
                        1.0f to Color(0xFF051845)
                    )
                )
            )
            .border(
                width = 3.dp,
                brush = Brush.linearGradient(listOf(GoldLight, GoldBright, GoldRich, GoldBright, GoldLight)),
                shape = shape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Nova Lembrança",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                ),
                color = Color.White
            )
        }
    }
}

/**
 * Golden-line chronological vertical timeline for the selected month's actual saved memories.
 */
@Composable
private fun MonthTimelineEventsSection(
    monthKey: String,
    entries: List<DiaryEntryEntity>,
    onEntryPhotoClick: (DiaryEntryEntity) -> Unit,
    onEditEntry: (DiaryEntryEntity) -> Unit,
    onDeleteEntry: (DiaryEntryEntity) -> Unit,
    onToggleFavorite: (DiaryEntryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = DateUtils.formatMonthHeaderUpper(monthKey),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            ),
            color = GoldLight,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
        )

        entries.forEachIndexed { idx, entry ->
            val extraThumbs = remember(entry.extraPhotoUris) {
                DiaryMediaStore.parseExtraUris(entry.extraPhotoUris)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Golden vertical timeline rail + round framed photo/star node
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(50.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(6.dp, CircleShape, spotColor = GoldBright)
                            .clip(CircleShape)
                            .background(NightNavy)
                            .border(2.2.dp, GoldBright, CircleShape)
                            .clickable { onEntryPhotoClick(entry) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (!entry.photoUri.isNullOrBlank()) {
                            AsyncImage(
                                model = entry.photoUri,
                                contentDescription = entry.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (!entry.videoUri.isNullOrBlank()) {
                            Icon(Icons.Rounded.PlayCircleFilled, contentDescription = null, tint = GoldBright, modifier = Modifier.size(26.dp))
                        } else {
                            PuffyGoldHeartIcon(size = 20.dp)
                        }
                    }
                    if (idx < entries.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(2.4.dp)
                                .height(64.dp)
                                .background(
                                    Brush.verticalGradient(listOf(GoldBright, GoldRich.copy(alpha = 0.45f)))
                                )
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                // 3D Pearlescent Event Card
                AthillaPearlCard(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("timeline_entry_${entry.id}"),
                    cornerRadius = 22.dp,
                    elevation = 10.dp
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NightRoyal
                            ) {
                                Text(
                                    text = DiaryCategory.label(entry.category),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = DateUtils.formatDayMonthYear(entry.dateMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkNavyMuted,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { onToggleFavorite(entry) }) {
                                Icon(
                                    imageVector = if (entry.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favoritar",
                                    tint = if (entry.isFavorite) GoldRich else InkNavyMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkNavyDark
                        )

                        if (entry.content.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = entry.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = InkNavyMuted,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!entry.photoUri.isNullOrBlank() || extraThumbs.isNotEmpty() || !entry.videoUri.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val thumbs = listOfNotNull(entry.photoUri) + extraThumbs
                                thumbs.take(3).forEach { uri ->
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.2.dp, Color.White, RoundedCornerShape(10.dp))
                                            .clickable { onEntryPhotoClick(entry) }
                                    ) {
                                        AsyncImage(
                                            model = uri,
                                            contentDescription = entry.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                if (!entry.videoUri.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(NightNavy)
                                            .border(1.2.dp, GoldBright, RoundedCornerShape(10.dp))
                                            .clickable { onEntryPhotoClick(entry) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayCircleFilled, contentDescription = "Reproduzir vídeo", tint = GoldBright, modifier = Modifier.size(26.dp))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { onEditEntry(entry) }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Editar lembrança", tint = NightRoyal, modifier = Modifier.size(19.dp))
                            }
                            IconButton(onClick = { onDeleteEntry(entry) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir lembrança", tint = SoftDanger, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
