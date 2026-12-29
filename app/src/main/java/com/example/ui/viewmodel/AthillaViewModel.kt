package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AgendaEventEntity
import com.example.data.local.AppSettings
import com.example.data.local.AppSettingsStore
import com.example.data.local.AthillaDatabase
import com.example.data.local.BabyProfileEntity
import com.example.data.local.DiaryAlbumEntity
import com.example.data.local.DiaryEntryEntity
import com.example.data.local.DiaryMonthCoverEntity
import com.example.data.local.GrowthRecordEntity
import com.example.data.local.HealthRecordEntity
import com.example.data.local.HomeInventoryEntity
import com.example.data.local.MedicationReminderEntity
import com.example.data.local.MilestoneEntity
import com.example.data.local.NotificationCategory
import com.example.data.local.NotificationSoundOption
import com.example.data.local.PurchaseHistoryEntity
import com.example.data.local.RoutineRecordEntity
import com.example.data.local.RoutineType
import com.example.data.local.SavingsTransactionEntity
import com.example.data.local.ShoppingItemEntity
import com.example.data.local.VaccineEntity
import com.example.data.repository.AthillaRepository
import com.example.notifications.AthillaNotificationManager
import com.example.notifications.NotificationScheduleStatus
import com.example.util.BackupPreview
import com.example.util.DateUtils
import com.example.util.DiaryMediaStore
import com.example.util.LocalBackupManager
import com.example.util.StorageReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

data class TodayRoutineSummary(
    val feedingsCount: Int = 0,
    val sleepMinutes: Int = 0,
    val diapersCount: Int = 0
)

data class DiarySummaryStats(
    val totalMemories: Int = 0,
    val totalPhotos: Int = 0,
    val lastMemoryDateMillis: Long? = null
)

sealed interface BackupOperationState {
    data object Idle : BackupOperationState
    data class Busy(val message: String) : BackupOperationState
    data class GeneratedReady(val backup: com.example.util.GeneratedBackupResult) : BackupOperationState
    data class ConfirmRestore(val uri: Uri, val preview: BackupPreview) : BackupOperationState
    data class Success(val message: String, val restoredFromBackup: Boolean = false) : BackupOperationState
    data class Error(val message: String) : BackupOperationState
}

class AthillaViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database: AthillaDatabase by lazy { AthillaDatabase.getInstance(appContext) }
    private val repository: AthillaRepository by lazy { AthillaRepository(database) }
    private val settingsStore = AppSettingsStore(appContext, preloadAsync = true)

    val appSettings: StateFlow<AppSettings> = settingsStore.settings

    val babyProfile: StateFlow<BabyProfileEntity> by lazy {
        repository.babyProfile.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = BabyProfileEntity()
        )
    }

    val routineRecords: StateFlow<List<RoutineRecordEntity>> by lazy {
        repository.routineRecords.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val todayRoutineSummary: StateFlow<TodayRoutineSummary> by lazy {
        repository.routineRecords
            .map { list ->
                val today = list.filter { DateUtils.isToday(it.timestampMillis) }
                TodayRoutineSummary(
                    feedingsCount = today.count { it.type == RoutineType.FEEDING },
                    sleepMinutes = today.filter { it.type == RoutineType.SLEEP }.sumOf { it.durationMinutes },
                    diapersCount = today.count { it.type == RoutineType.DIAPER }
                )
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = TodayRoutineSummary()
            )
    }

    val diaryEntries: StateFlow<List<DiaryEntryEntity>> by lazy {
        repository.diaryEntries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val diaryAlbums: StateFlow<List<DiaryAlbumEntity>> by lazy {
        repository.diaryAlbums.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val diaryMonthCovers: StateFlow<List<DiaryMonthCoverEntity>> by lazy {
        repository.diaryMonthCovers.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val diarySummaryStats: StateFlow<DiarySummaryStats> by lazy {
        combine(
            repository.diaryEntries,
            repository.diaryMonthCovers
        ) { entries, covers ->
            val uniquePhotos = linkedSetOf<String>()
            entries.forEach { entry ->
                entry.photoUri?.takeIf { it.isNotBlank() }?.let { uniquePhotos.add(it) }
                DiaryMediaStore.parseExtraUris(entry.extraPhotoUris).forEach { uniquePhotos.add(it) }
            }
            covers.forEach { cover ->
                cover.mainPhotoUri?.takeIf { it.isNotBlank() }?.let { uniquePhotos.add(it) }
                DiaryMediaStore.parseExtraUris(cover.extraPhotoUris).forEach { uniquePhotos.add(it) }
            }
            val latestDate = entries.maxOfOrNull { it.dateMillis }
                ?: covers.filter { !it.mainPhotoUri.isNullOrBlank() || it.description.isNotBlank() }
                    .maxOfOrNull { it.dateMillis }
            DiarySummaryStats(
                totalMemories = entries.size,
                totalPhotos = uniquePhotos.size,
                lastMemoryDateMillis = latestDate
            )
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = DiarySummaryStats()
            )
    }

    val growthRecords: StateFlow<List<GrowthRecordEntity>> by lazy {
        repository.growthRecords.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val healthRecords: StateFlow<List<HealthRecordEntity>> by lazy {
        repository.healthRecords.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val milestones: StateFlow<List<MilestoneEntity>> by lazy {
        repository.milestones.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val agendaEvents: StateFlow<List<AgendaEventEntity>> by lazy {
        repository.agendaEvents.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val vaccines: StateFlow<List<VaccineEntity>> by lazy {
        repository.vaccines.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val hasPendingReminders: StateFlow<Boolean> by lazy {
        combine(
            appSettings.map { it.notificationsEnabled }.distinctUntilChanged(),
            repository.vaccines.map { list -> list.any { !it.applied } }.distinctUntilChanged(),
            repository.agendaEvents.map { list -> list.any { !it.completed } }.distinctUntilChanged()
        ) { enabled, hasVaccines, hasAgenda ->
            enabled && (hasVaccines || hasAgenda)
        }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = false
            )
    }

    val savingsTransactions: StateFlow<List<SavingsTransactionEntity>> by lazy {
        repository.savingsTransactions.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val medicationReminders: StateFlow<List<MedicationReminderEntity>> by lazy {
        repository.medicationReminders.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val shoppingItems: StateFlow<List<ShoppingItemEntity>> by lazy {
        repository.shoppingItems.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val homeInventory: StateFlow<List<HomeInventoryEntity>> by lazy {
        repository.homeInventory.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    val purchaseHistory: StateFlow<List<PurchaseHistoryEntity>> by lazy {
        repository.purchaseHistory.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    @Volatile
    private var quickRegisterUserToggled = false
    private val _quickRegisterExpanded = MutableStateFlow(true)
    val quickRegisterExpanded: StateFlow<Boolean> = _quickRegisterExpanded.asStateFlow()

    private val _storageReport = MutableStateFlow(StorageReport())
    val storageReport: StateFlow<StorageReport> = _storageReport.asStateFlow()

    private val _notificationStatus = MutableStateFlow(NotificationScheduleStatus())
    val notificationStatus: StateFlow<NotificationScheduleStatus> = _notificationStatus.asStateFlow()

    private val _backupState = MutableStateFlow<BackupOperationState>(BackupOperationState.Idle)
    val backupState: StateFlow<BackupOperationState> = _backupState.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val loadedSettings = settingsStore.loadFromDisk()
            if (!quickRegisterUserToggled) {
                _quickRegisterExpanded.value = loadedSettings.showQuickRegisterOnStart
            }
            repository.ensureDefaultsInitialized()
            // Defer alarm/channel IPC and disk storage inspection slightly so the initial
            // MainActivity surface sync completes well within Android's 1000ms budget.
            delay(450L)
            rescheduleNotificationsInternal()
            refreshStorageReportInternal()
        }
    }

    fun setQuickRegisterExpanded(expanded: Boolean) {
        quickRegisterUserToggled = true
        _quickRegisterExpanded.value = expanded
    }

    fun toggleQuickRegister() {
        quickRegisterUserToggled = true
        _quickRegisterExpanded.value = !_quickRegisterExpanded.value
    }

    // --- Profile & Caregivers ---
    fun saveProfile(profile: BabyProfileEntity) = viewModelScope.launch {
        repository.saveProfile(profile)
        // Keep master notification switch in sync if changed from Profile screen
        if (settingsStore.current().notificationsEnabled != profile.notificationsEnabled) {
            settingsStore.update { it.copy(notificationsEnabled = profile.notificationsEnabled) }
        }
        rescheduleNotificationsInternal()
    }

    fun updateBabyPhotoUri(photoUri: String?) = viewModelScope.launch {
        val current = babyProfile.value
        repository.saveProfile(current.copy(photoUri = photoUri))
        refreshStorageReportInternal()
    }

    // --- Routine ---
    fun saveRoutine(record: RoutineRecordEntity) = viewModelScope.launch {
        repository.saveRoutine(record)
    }

    fun deleteRoutine(record: RoutineRecordEntity) = viewModelScope.launch {
        repository.deleteRoutine(record)
    }

    // --- Diary ---
    fun saveDiary(entry: DiaryEntryEntity) = viewModelScope.launch {
        repository.saveDiary(entry)
        rescheduleNotificationsInternal()
        refreshStorageReportInternal()
    }

    fun deleteDiary(entry: DiaryEntryEntity) = viewModelScope.launch {
        repository.deleteDiary(entry)
        rescheduleNotificationsInternal()
        refreshStorageReportInternal()
    }

    fun deleteDiariesByIds(ids: List<Long>) = viewModelScope.launch {
        if (ids.isNotEmpty()) {
            repository.deleteDiariesByIds(ids)
            rescheduleNotificationsInternal()
            refreshStorageReportInternal()
        }
    }

    fun toggleDiaryFavorite(entry: DiaryEntryEntity) = viewModelScope.launch {
        repository.saveDiary(entry.copy(isFavorite = !entry.isFavorite))
    }

    fun saveDiaryAlbum(album: DiaryAlbumEntity) = viewModelScope.launch {
        repository.saveDiaryAlbum(album)
    }

    fun deleteDiaryAlbum(album: DiaryAlbumEntity) = viewModelScope.launch {
        repository.deleteDiaryAlbum(album)
    }

    fun saveDiaryMonthCover(cover: DiaryMonthCoverEntity) = viewModelScope.launch {
        repository.saveDiaryMonthCover(cover)
        refreshStorageReportInternal()
    }

    // --- Growth, Health, Milestones ---
    fun saveGrowth(record: GrowthRecordEntity) = viewModelScope.launch {
        repository.saveGrowth(record)
    }

    fun deleteGrowth(record: GrowthRecordEntity) = viewModelScope.launch {
        repository.deleteGrowth(record)
    }

    fun saveHealth(record: HealthRecordEntity) = viewModelScope.launch {
        repository.saveHealth(record)
    }

    fun deleteHealth(record: HealthRecordEntity) = viewModelScope.launch {
        repository.deleteHealth(record)
    }

    fun saveMilestone(milestone: MilestoneEntity) = viewModelScope.launch {
        repository.saveMilestone(milestone)
        refreshStorageReportInternal()
    }

    fun deleteMilestone(milestone: MilestoneEntity) = viewModelScope.launch {
        repository.deleteMilestone(milestone)
    }

    // --- Agenda ---
    fun saveAgendaEvent(event: AgendaEventEntity) = viewModelScope.launch {
        repository.saveAgendaEvent(event)
        rescheduleNotificationsInternal()
    }

    fun deleteAgendaEvent(event: AgendaEventEntity) = viewModelScope.launch {
        repository.deleteAgendaEvent(event)
        rescheduleNotificationsInternal()
    }

    // --- Vaccines ---
    fun saveVaccine(vaccine: VaccineEntity) = viewModelScope.launch {
        repository.saveVaccine(vaccine)
        rescheduleNotificationsInternal()
    }

    fun toggleVaccineApplied(vaccine: VaccineEntity) = viewModelScope.launch {
        val nowApplied = !vaccine.applied
        repository.saveVaccine(
            vaccine.copy(
                applied = nowApplied,
                appliedDateMillis = if (nowApplied) System.currentTimeMillis() else null
            )
        )
        rescheduleNotificationsInternal()
    }

    fun deleteVaccine(vaccine: VaccineEntity) = viewModelScope.launch {
        repository.deleteVaccine(vaccine)
        rescheduleNotificationsInternal()
    }

    // --- Savings ---
    fun saveSavingsTransaction(tx: SavingsTransactionEntity) = viewModelScope.launch {
        repository.saveSavingsTransaction(tx)
    }

    fun deleteSavingsTransaction(tx: SavingsTransactionEntity) = viewModelScope.launch {
        repository.deleteSavingsTransaction(tx)
    }

    // --- Medication Reminders (user-configured times only, no medical/dose suggestions) ---
    fun saveMedicationReminder(reminder: MedicationReminderEntity) = viewModelScope.launch {
        repository.saveMedicationReminder(reminder)
        rescheduleNotificationsInternal()
    }

    fun deleteMedicationReminder(reminder: MedicationReminderEntity) = viewModelScope.launch {
        repository.deleteMedicationReminder(reminder)
        rescheduleNotificationsInternal()
    }

    // --- Compras (Lista de Compras, Estoque em Casa, Histórico e Reposição) ---
    fun saveShoppingItem(item: ShoppingItemEntity) = viewModelScope.launch {
        repository.saveShoppingItem(item)
        refreshStorageReportInternal()
    }

    fun deleteShoppingItem(item: ShoppingItemEntity) = viewModelScope.launch {
        repository.deleteShoppingItem(item)
    }

    fun toggleShoppingItemUnchecked(item: ShoppingItemEntity) = viewModelScope.launch {
        repository.saveShoppingItem(item.copy(isPurchased = false))
    }

    fun completeShoppingPurchase(
        item: ShoppingItemEntity,
        amountPaidCents: Long,
        addToInventory: Boolean,
        expirationDateMillis: Long? = null,
        removeFromShoppingList: Boolean = false
    ) = viewModelScope.launch {
        repository.completeShoppingPurchase(
            item = item,
            amountPaidCents = amountPaidCents,
            addToInventory = addToInventory,
            expirationDateMillis = expirationDateMillis,
            removeFromShoppingList = removeFromShoppingList
        )
        rescheduleNotificationsInternal()
    }

    fun saveInventoryItem(item: HomeInventoryEntity) = viewModelScope.launch {
        repository.saveInventoryItem(item)
        rescheduleNotificationsInternal()
        refreshStorageReportInternal()
    }

    fun deleteInventoryItem(item: HomeInventoryEntity) = viewModelScope.launch {
        repository.deleteInventoryItem(item)
        rescheduleNotificationsInternal()
    }

    fun adjustInventoryQuantity(item: HomeInventoryEntity, delta: Double) = viewModelScope.launch {
        repository.adjustInventoryQuantity(item, delta)
        rescheduleNotificationsInternal()
    }

    fun addInventoryItemToShoppingList(
        item: HomeInventoryEntity,
        quantityToBuy: Double,
        onResult: (Boolean) -> Unit = {}
    ) = viewModelScope.launch {
        val added = repository.addInventoryItemToShoppingList(item, quantityToBuy)
        onResult(added)
    }

    fun savePurchaseHistory(entry: PurchaseHistoryEntity) = viewModelScope.launch {
        repository.savePurchaseHistory(entry)
    }

    fun deletePurchaseHistory(entry: PurchaseHistoryEntity) = viewModelScope.launch {
        repository.deletePurchaseHistory(entry)
    }

    fun sendRestockTestNotification(): Result<Unit> {
        val lowStockNames = homeInventory.value.filter { it.isLowStock }.map { it.name }
        return AthillaNotificationManager.sendRestockTestNotification(
            context = appContext,
            settings = settingsStore.current(),
            babyName = babyProfile.value.name,
            lowStockNames = lowStockNames
        )
    }

    // --- App Settings, Security & Notifications ---
    fun updateSettings(transform: (AppSettings) -> AppSettings) = viewModelScope.launch {
        val updated = settingsStore.update(transform)
        val currentProfile = babyProfile.value
        if (currentProfile.notificationsEnabled != updated.notificationsEnabled) {
            repository.saveProfile(currentProfile.copy(notificationsEnabled = updated.notificationsEnabled))
        }
        rescheduleNotificationsInternal()
    }

    fun setAppPin(pin: String) = viewModelScope.launch {
        settingsStore.setPin(pin)
    }

    fun verifyAppPin(pin: String): Boolean = settingsStore.verifyPin(pin)

    fun refreshNotifications() = viewModelScope.launch {
        rescheduleNotificationsInternal()
    }

    fun sendTestNotification(category: NotificationCategory): Result<Unit> {
        return AthillaNotificationManager.sendTestNotification(
            context = appContext,
            settings = settingsStore.current(),
            category = category,
            babyName = babyProfile.value.name
        )
    }

    val playingSound: StateFlow<NotificationSoundOption?> = AthillaNotificationManager.playingSound

    fun previewNotificationSound(option: NotificationSoundOption): com.example.notifications.SoundPreviewResult {
        return AthillaNotificationManager.previewSound(appContext, option)
    }

    fun stopNotificationSoundPreview() {
        AthillaNotificationManager.stopSoundPreview()
    }

    private suspend fun rescheduleNotificationsInternal() {
        _notificationStatus.value = AthillaNotificationManager.rescheduleAll(
            context = appContext,
            db = database,
            settingsStore = settingsStore
        )
    }

    // --- Local Storage & ZIP Backup/Restore ---
    fun refreshStorageReport() = viewModelScope.launch {
        refreshStorageReportInternal()
    }

    private suspend fun refreshStorageReportInternal() {
        _storageReport.value = LocalBackupManager.inspectStorage(appContext)
    }

    fun deleteMediaFile(file: File) = viewModelScope.launch {
        LocalBackupManager.deleteLocalMediaFile(appContext, file)
        refreshStorageReportInternal()
    }

    fun saveBackupEmail(email: String) = viewModelScope.launch {
        val trimmed = email.trim()
        settingsStore.update { it.copy(backupEmail = trimmed) }
        val currentProfile = babyProfile.value
        if (trimmed.isNotBlank() && currentProfile.caregiverEmail != trimmed) {
            repository.saveProfile(currentProfile.copy(caregiverEmail = trimmed))
        }
    }

    fun generateCompleteBackup(password: String?) = viewModelScope.launch {
        _backupState.value = BackupOperationState.Busy(
            if (!password.isNullOrBlank()) {
                "Compactando e criptografando dados, fotos e vídeos..."
            } else {
                "Compactando e verificando integridade dos dados, fotos e vídeos..."
            }
        )
        val result = LocalBackupManager.generateCompleteBackupFile(
            context = appContext,
            db = database,
            settingsStore = settingsStore,
            password = password
        )
        _backupState.value = result.fold(
            onSuccess = { generated ->
                BackupOperationState.GeneratedReady(generated)
            },
            onFailure = { err ->
                BackupOperationState.Error(
                    err.message ?: "Não foi possível gerar o backup completo."
                )
            }
        )
    }

    fun saveGeneratedBackupToUri(sourceFile: File, targetUri: Uri) = viewModelScope.launch {
        _backupState.value = BackupOperationState.Busy("Salvando arquivo ZIP no local escolhido...")
        val result = LocalBackupManager.copyBackupFileToUri(
            context = appContext,
            sourceFile = sourceFile,
            targetUri = targetUri
        )
        _backupState.value = result.fold(
            onSuccess = { bytes ->
                BackupOperationState.Success(
                    message = "Backup salvo no aparelho com sucesso (${LocalBackupManager.formatByteSize(bytes)})!",
                    restoredFromBackup = false
                )
            },
            onFailure = { err ->
                BackupOperationState.Error(
                    err.message ?: "Não foi possível salvar o arquivo de backup."
                )
            }
        )
    }

    fun inspectBackupForRestore(sourceUri: Uri) = viewModelScope.launch {
        _backupState.value = BackupOperationState.Busy("Validando estrutura e integridade SHA-256 do backup...")
        val result = LocalBackupManager.inspectBackupZip(appContext, sourceUri)
        _backupState.value = result.fold(
            onSuccess = { preview ->
                BackupOperationState.ConfirmRestore(sourceUri, preview)
            },
            onFailure = { err ->
                BackupOperationState.Error(
                    err.message ?: "Arquivo de backup inválido ou corrompido."
                )
            }
        )
    }

    fun confirmRestoreBackup(sourceUri: Uri, password: String? = null) = viewModelScope.launch {
        _backupState.value = BackupOperationState.Busy("Restaurando registros, fotos, vídeos e lembretes locais...")
        val result = LocalBackupManager.restoreBackupZip(
            context = appContext,
            db = database,
            settingsStore = settingsStore,
            sourceUri = sourceUri,
            password = password
        )
        refreshStorageReportInternal()
        rescheduleNotificationsInternal()
        _backupState.value = result.fold(
            onSuccess = { preview ->
                BackupOperationState.Success(
                    message = "Backup restaurado com sucesso! ${preview.totalRecordsCount} registros e ${preview.mediaFileCount} fotos/vídeos recuperados e lembretes recriados.",
                    restoredFromBackup = true
                )
            },
            onFailure = { err ->
                BackupOperationState.Error(
                    err.message ?: "Falha ao restaurar o arquivo de backup."
                )
            }
        )
    }

    fun clearBackupState() {
        _backupState.value = BackupOperationState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        AthillaNotificationManager.stopSoundPreview()
    }
}
