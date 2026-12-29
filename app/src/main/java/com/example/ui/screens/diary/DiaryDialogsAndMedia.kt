package com.example.ui.screens.diary

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.DiaryAlbumEntity
import com.example.data.local.DiaryCategory
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.DiaryMonthCoverEntity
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
 * Reusable photo editing action sheet opened whenever the family taps ANY editable image:
 * Escolher da galeria | Tirar fotografia | Substituir imagem | Remover imagem.
 */
@Composable
fun PhotoActionMenuDialog(
    title: String,
    hasExistingPhoto: Boolean,
    isCircularFrame: Boolean = false,
    aspectRatio: Float = 1f,
    onDismiss: () -> Unit,
    onPhotoReady: (String) -> Unit,
    onRemovePhoto: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCropUri = uri
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null && file.exists() && file.length() > 0L) {
            pendingCropUri = Uri.fromFile(file)
        } else {
            file?.delete()
            if (!success) errorMessage = null
        }
        pendingCameraFile = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val (file, uri) = DiaryMediaStore.createCameraPhotoTarget(context)
                pendingCameraFile = file
                cameraLauncher.launch(uri)
            }.onFailure {
                errorMessage = "Não foi possível abrir a câmera neste dispositivo."
            }
        } else {
            errorMessage = "Permissão de câmera negada. Você pode escolher uma foto da galeria."
        }
    }

    fun launchCameraFlow() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            runCatching {
                val (file, uri) = DiaryMediaStore.createCameraPhotoTarget(context)
                pendingCameraFile = file
                cameraLauncher.launch(uri)
            }.onFailure {
                errorMessage = "Não foi possível abrir a câmera neste dispositivo."
            }
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (pendingCropUri != null) {
        PhotoCropFramingDialog(
            sourceUri = pendingCropUri!!,
            isCircular = isCircularFrame,
            aspectRatio = aspectRatio,
            onDismiss = { pendingCropUri = null },
            onConfirmed = { savedPath ->
                pendingCropUri = null
                onPhotoReady(savedPath)
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = InkNavyDark,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftDanger
                    )
                }

                Button(
                    onClick = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("photo_menu_gallery")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (hasExistingPhoto) "Substituir da galeria" else "Escolher da galeria",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = { launchCameraFlow() },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.4.dp, NightRoyal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("photo_menu_camera")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = NightRoyal, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Tirar fotografia", color = NightRoyal, fontWeight = FontWeight.Bold)
                }

                if (hasExistingPhoto) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                onRemovePhoto()
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.2.dp, SoftDanger.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("photo_menu_remove")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = SoftDanger, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Remover imagem", color = SoftDanger, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = InkNavyMuted, fontWeight = FontWeight.Bold)
            }
        }
    )
}

/**
 * Interactive zoom & pan crop framing dialog before permanently saving a photo to internal storage.
 */
@Composable
fun PhotoCropFramingDialog(
    sourceUri: Uri,
    isCircular: Boolean,
    aspectRatio: Float = 1f,
    onDismiss: () -> Unit,
    onConfirmed: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var isSaving by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val frameShape = if (isCircular) CircleShape else RoundedCornerShape(22.dp)

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(28.dp),
            color = CardMidPearl,
            border = BorderStroke(1.8.dp, GoldBright)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Ajustar enquadramento",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkNavyDark,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Arraste ou ajuste o zoom para enquadrar a foto do Athilla",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkNavyMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(if (isCircular) 1f else aspectRatio)
                        .clip(frameShape)
                        .background(NightDeep)
                        .border(3.dp, GoldBright, frameShape)
                        .clipToBounds()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 3.2f)
                                scale = nextScale
                                val maxShift = size.width * 0.45f * (nextScale - 0.5f).coerceAtLeast(0.5f)
                                offsetX = (offsetX + pan.x).coerceIn(-maxShift, maxShift)
                                offsetY = (offsetY + pan.y).coerceIn(-maxShift, maxShift)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = sourceUri,
                        contentDescription = "Prévia do enquadramento",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Zoom",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkNavyDark,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(10.dp))
                    Slider(
                        value = scale,
                        onValueChange = { scale = it },
                        valueRange = 1f..3f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = GoldRich,
                            activeTrackColor = NightRoyal
                        )
                    )
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftDanger,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancelar", color = InkNavyMuted, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            isSaving = true
                            errorText = null
                            scope.launch {
                                // Convert pixel pan to normalized fraction (~260dp preview reference)
                                val normDiv = 720f
                                val res = DiaryMediaStore.saveFramedPhoto(
                                    context = context,
                                    sourceUri = sourceUri,
                                    scale = scale,
                                    offsetXFraction = (offsetX / normDiv).coerceIn(-0.45f, 0.45f),
                                    offsetYFraction = (offsetY / normDiv).coerceIn(-0.45f, 0.45f),
                                    aspectRatio = if (isCircular) 1f else aspectRatio
                                )
                                isSaving = false
                                res.onSuccess { savedPath ->
                                    onConfirmed(savedPath)
                                }.onFailure { err ->
                                    errorText = err.message ?: "Erro ao salvar imagem."
                                }
                            }
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("confirm_crop_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Usar foto", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Complete form dialog for "+ Nova Lembrança" or editing any memory across all 6 categories.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewOrEditMemoryDialog(
    existing: DiaryEntryEntity?,
    initialCategory: String = DiaryCategory.MOMENTOS,
    initialDateMillis: Long? = null,
    albums: List<DiaryAlbumEntity>,
    onDismiss: () -> Unit,
    onSave: (DiaryEntryEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(existing?.title ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: initialCategory) }
    var dateText by remember {
        mutableStateOf(
            DateUtils.formatDayMonthYear(existing?.dateMillis ?: initialDateMillis ?: System.currentTimeMillis())
        )
    }
    var content by remember { mutableStateOf(existing?.content ?: "") }
    var photoUri by remember { mutableStateOf(existing?.photoUri) }
    var videoUri by remember { mutableStateOf(existing?.videoUri) }
    var extraPhotos by remember {
        mutableStateOf(DiaryMediaStore.parseExtraUris(existing?.extraPhotoUris ?: ""))
    }
    var selectedAlbumId by remember { mutableStateOf(existing?.albumId) }
    var isFavorite by remember { mutableStateOf(existing?.isFavorite ?: false) }

    var showMainPhotoMenu by remember { mutableStateOf(false) }
    var isImportingMedia by remember { mutableStateOf(false) }
    var mediaError by remember { mutableStateOf<String?>(null) }
    var pendingVideoFile by remember { mutableStateOf<File?>(null) }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) {
            isImportingMedia = true
            mediaError = null
            scope.launch {
                val added = mutableListOf<String>()
                uris.forEach { uri ->
                    DiaryMediaStore.copyMediaToPermanentStorage(context, uri, isVideo = false)
                        .onSuccess { added.add(it) }
                        .onFailure { mediaError = "Algumas fotos não puderam ser importadas." }
                }
                if (photoUri == null && added.isNotEmpty()) {
                    photoUri = added.first()
                    extraPhotos = (extraPhotos + added.drop(1)).distinct()
                } else {
                    extraPhotos = (extraPhotos + added).distinct()
                }
                isImportingMedia = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isImportingMedia = true
            mediaError = null
            scope.launch {
                DiaryMediaStore.copyMediaToPermanentStorage(context, uri, isVideo = true)
                    .onSuccess { saved -> videoUri = saved }
                    .onFailure { mediaError = it.message ?: "Erro ao importar vídeo." }
                isImportingMedia = false
            }
        }
    }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val file = pendingVideoFile
        if (success && file != null && file.exists() && file.length() > 0L) {
            videoUri = DiaryMediaStore.toFileUriString(file)
        } else {
            file?.delete()
        }
        pendingVideoFile = null
    }

    val videoCameraPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val (file, uri) = DiaryMediaStore.createCameraVideoTarget(context)
                pendingVideoFile = file
                recordVideoLauncher.launch(uri)
            }.onFailure {
                mediaError = "Não foi possível abrir a câmera para vídeo."
            }
        } else {
            mediaError = "Permissão de câmera negada. Você pode importar um vídeo da galeria."
        }
    }

    val firstTimeSuggestions = listOf(
        "Primeiro sorriso",
        "Primeiro banho",
        "Primeiro passeio",
        "Primeiro brinquedo",
        "Primeiro dentinho",
        "Primeira viagem",
        "Primeiro alimento"
    )
    val specialDateSuggestions = listOf(
        "Mesversário",
        "Aniversário",
        "Natal",
        "Ano-Novo",
        "Reunião em família"
    )

    if (showMainPhotoMenu) {
        PhotoActionMenuDialog(
            title = "Foto da lembrança",
            hasExistingPhoto = !photoUri.isNullOrBlank(),
            isCircularFrame = false,
            aspectRatio = 4f / 3f,
            onDismiss = { showMainPhotoMenu = false },
            onPhotoReady = { saved ->
                photoUri = saved
                showMainPhotoMenu = false
            },
            onRemovePhoto = {
                photoUri = null
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp),
            shape = RoundedCornerShape(28.dp),
            color = CardMidPearl,
            border = BorderStroke(1.8.dp, GoldBright)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (existing == null) "Nova Lembrança" else "Editar Lembrança",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkNavyDark,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { isFavorite = !isFavorite }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favoritar lembrança",
                            tint = if (isFavorite) GoldRich else InkNavyMuted
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Fechar", tint = InkNavyDark)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Category selector
                    Text(
                        text = "Categoria",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkNavyDark,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DiaryCategory.all.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(DiaryCategory.label(cat), fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NightRoyal,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    // Helpful optional quick title suggestions (never auto-created!)
                    if (existing == null && (category == DiaryCategory.PRIMEIRAS_VEZES || category == DiaryCategory.DATAS_ESPECIAIS)) {
                        val suggestions = if (category == DiaryCategory.PRIMEIRAS_VEZES) firstTimeSuggestions else specialDateSuggestions
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(suggestions) { suggestion ->
                                Surface(
                                    onClick = { title = suggestion },
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = suggestion,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkNavyDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Título da lembrança") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("memory_title_input")
                    )

                    OutlinedTextField(
                        value = dateText,
                        onValueChange = { dateText = it },
                        label = { Text("Data do acontecimento (dd/MM/aaaa)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("Descrição e história especial") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (albums.isNotEmpty() && (category == DiaryCategory.FOTOS || category == DiaryCategory.MOMENTOS)) {
                        Text(
                            text = "Álbum (opcional)",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkNavyDark,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedAlbumId == null,
                                    onClick = { selectedAlbumId = null },
                                    label = { Text("Sem álbum") }
                                )
                            }
                            items(albums, key = { it.id }) { album ->
                                FilterChip(
                                    selected = selectedAlbumId == album.id,
                                    onClick = { selectedAlbumId = album.id },
                                    label = { Text(album.name) }
                                )
                            }
                        }
                    }

                    // Main Photo & Extra Photos
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showMainPhotoMenu = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (photoUri == null) "Foto principal" else "Trocar foto",
                                maxLines = 1,
                                fontSize = 12.sp
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                multiPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("+ Mais fotos", maxLines = 1, fontSize = 12.sp)
                        }
                    }

                    // Video import / record buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                videoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (videoUri == null) "Importar vídeo" else "Trocar vídeo",
                                maxLines = 1,
                                fontSize = 12.sp
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    runCatching {
                                        val (file, uri) = DiaryMediaStore.createCameraVideoTarget(context)
                                        pendingVideoFile = file
                                        recordVideoLauncher.launch(uri)
                                    }.onFailure {
                                        mediaError = "Não foi possível gravar vídeo."
                                    }
                                } else {
                                    videoCameraPermission.launch(Manifest.permission.CAMERA)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayCircleFilled, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Gravar vídeo", maxLines = 1, fontSize = 12.sp)
                        }
                    }

                    if (isImportingMedia) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Salvando mídia com segurança...", style = MaterialTheme.typography.bodySmall, color = InkNavyMuted)
                        }
                    }

                    if (mediaError != null) {
                        Text(mediaError!!, style = MaterialTheme.typography.bodySmall, color = SoftDanger)
                    }

                    // Preview main photo + extra photos
                    if (!photoUri.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, GoldBright, RoundedCornerShape(16.dp))
                                .clickable { showMainPhotoMenu = true }
                        ) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Foto principal selecionada",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    if (extraPhotos.isNotEmpty()) {
                        Text(
                            text = "Fotos adicionais (${extraPhotos.size}) — toque para remover",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkNavyMuted
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(extraPhotos) { extra ->
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, GoldBright, RoundedCornerShape(12.dp))
                                        .clickable { extraPhotos = extraPhotos - extra }
                                ) {
                                    AsyncImage(
                                        model = extra,
                                        contentDescription = "Miniatura adicional",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    if (!videoUri.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = NightNavy,
                            border = BorderStroke(1.dp, GoldBright)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = GoldLight)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Vídeo anexado e salvo localmente",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { videoUri = null }) {
                                    Text("Remover", color = GoldLight, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Prominent 3D Gold-Rimmed "SALVAR LEMBRANÇA" button
                Button(
                    onClick = {
                        val trimmed = title.trim()
                        if (trimmed.isNotBlank()) {
                            val parsedDate = DateUtils.parseDateInput(dateText)
                                ?: existing?.dateMillis
                                ?: initialDateMillis
                                ?: System.currentTimeMillis()
                            onSave(
                                DiaryEntryEntity(
                                    id = existing?.id ?: 0L,
                                    title = trimmed,
                                    content = content.trim(),
                                    dateMillis = parsedDate,
                                    mood = existing?.mood ?: "Feliz",
                                    photoUri = photoUri,
                                    category = category,
                                    albumId = selectedAlbumId,
                                    videoUri = videoUri,
                                    extraPhotoUris = DiaryMediaStore.encodeExtraUris(extraPhotos),
                                    isFavorite = isFavorite,
                                    createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                                )
                            )
                        }
                    },
                    enabled = title.isNotBlank() && !isImportingMedia,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                    border = BorderStroke(2.dp, GoldBright),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_memory_button")
                ) {
                    Text(
                        text = "SALVAR LEMBRANÇA",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Full customization dialog for each independent Monthly Cover (main photo, extra photos, title, date, description).
 */
@Composable
fun EditMonthCoverDialog(
    cover: DiaryMonthCoverEntity,
    onDismiss: () -> Unit,
    onSave: (DiaryMonthCoverEntity) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(cover.title) }
    var dateText by remember { mutableStateOf(DateUtils.formatDayMonthYear(cover.dateMillis)) }
    var description by remember { mutableStateOf(cover.description) }
    var mainPhotoUri by remember { mutableStateOf(cover.mainPhotoUri) }
    var extraPhotos by remember { mutableStateOf(DiaryMediaStore.parseExtraUris(cover.extraPhotoUris)) }
    var showMainPhotoMenu by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }

    val extraPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            isImporting = true
            scope.launch {
                val added = mutableListOf<String>()
                uris.forEach { uri ->
                    DiaryMediaStore.copyMediaToPermanentStorage(context, uri, isVideo = false)
                        .onSuccess { added.add(it) }
                }
                extraPhotos = (extraPhotos + added).distinct()
                isImporting = false
            }
        }
    }

    if (showMainPhotoMenu) {
        PhotoActionMenuDialog(
            title = "Foto principal do mês",
            hasExistingPhoto = !mainPhotoUri.isNullOrBlank(),
            isCircularFrame = false,
            aspectRatio = 0.85f,
            onDismiss = { showMainPhotoMenu = false },
            onPhotoReady = { saved ->
                mainPhotoUri = saved
                showMainPhotoMenu = false
            },
            onRemovePhoto = { mainPhotoUri = null }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Personalizar capa — ${DateUtils.formatMonthPill(cover.monthKey)}",
                style = MaterialTheme.typography.titleLarge,
                color = InkNavyDark,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NightNavy.copy(alpha = 0.14f))
                        .border(2.dp, GoldBright, RoundedCornerShape(18.dp))
                        .clickable { showMainPhotoMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (!mainPhotoUri.isNullOrBlank()) {
                        AsyncImage(
                            model = mainPhotoUri,
                            contentDescription = "Foto principal do mês",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = NightRoyal, modifier = Modifier.size(34.dp))
                            Spacer(Modifier.height(4.dp))
                            Text("Toque para escolher ou tirar a foto principal", color = InkNavyDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título personalizado") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it },
                    label = { Text("Data do acontecimento (dd/MM/aaaa)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição especial do mês") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        extraPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Adicionar fotografias adicionais (${extraPhotos.size})")
                }

                if (isImporting) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }

                if (extraPhotos.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(extraPhotos) { uriStr ->
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, GoldBright, RoundedCornerShape(12.dp))
                                    .clickable { extraPhotos = extraPhotos - uriStr }
                            ) {
                                AsyncImage(
                                    model = uriStr,
                                    contentDescription = "Foto adicional do mês",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedDate = DateUtils.parseDateInput(dateText) ?: cover.dateMillis
                    onSave(
                        cover.copy(
                            title = title.trim().ifBlank { cover.title },
                            dateMillis = parsedDate,
                            description = description.trim(),
                            mainPhotoUri = mainPhotoUri,
                            extraPhotoUris = DiaryMediaStore.encodeExtraUris(extraPhotos)
                        )
                    )
                },
                enabled = !isImporting,
                colors = ButtonDefaults.buttonColors(containerColor = NightRoyal),
                modifier = Modifier.testTag("save_month_cover_button")
            ) {
                Text("Salvar capa", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = InkNavyMuted)
            }
        }
    )
}

/**
 * Full-screen viewer for both high-res photos (with pinch-zoom) and in-app video playback (VideoView + MediaController).
 */
@Composable
fun FullScreenMediaViewerDialog(
    photoUri: String?,
    videoUri: String? = null,
    title: String,
    subtitle: String,
    description: String = "",
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF5030D2B))
        ) {
            // Main Media Area
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 84.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!videoUri.isNullOrBlank()) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                val controller = MediaController(ctx)
                                controller.setAnchorView(this)
                                setMediaController(controller)
                                setVideoURI(Uri.parse(videoUri))
                                setOnPreparedListener { mp ->
                                    mp.isLooping = false
                                    start()
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                    )
                } else if (!photoUri.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, gestureZoom, _ ->
                                    zoom = (zoom * gestureZoom).coerceIn(1f, 3.5f)
                                    if (zoom > 1f) {
                                        panX += pan.x
                                        panY += pan.y
                                    } else {
                                        panX = 0f
                                        panY = 0f
                                    }
                                }
                            }
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = panX
                                translationY = panY
                            }
                    )
                }
            }

            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Brush.verticalGradient(listOf(Color(0xCC020B26), Color.Transparent)))
                    .padding(horizontal = 12.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Fechar visualização", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = GoldLight)
                }
                if (onToggleFavorite != null) {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favoritar",
                            tint = if (isFavorite) GoldBright else Color.White
                        )
                    }
                }
                if (onEdit != null) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar", tint = Color.White)
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Excluir", tint = SoftDanger)
                    }
                }
            }

            // Bottom description overlay
            if (description.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD020B26))))
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteMemoryDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardMidPearl,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(title, style = MaterialTheme.typography.titleLarge, color = InkNavyDark, fontWeight = FontWeight.ExtraBold)
        },
        text = {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = InkNavyMuted)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = SoftDanger),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text("Excluir", fontWeight = FontWeight.Bold, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = InkNavyMuted, fontWeight = FontWeight.Bold)
            }
        }
    )
}
