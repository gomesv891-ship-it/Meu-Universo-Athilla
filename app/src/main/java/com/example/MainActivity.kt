package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.RoutineRecordEntity
import com.example.ui.components.AthillaBottomNavigationBar
import com.example.ui.components.BottomNavTab
import com.example.ui.components.NotificationsSummaryDialog
import com.example.ui.components.RoutineEntryDialog
import com.example.ui.components.StarryNightBackground
import com.example.ui.screens.AgendaScreen
import com.example.ui.screens.DiscoveriesScreen
import com.example.ui.screens.diary.DiaryModuleScreen
import com.example.ui.screens.GrowthScreen
import com.example.ui.screens.HealthScreen
import com.example.ui.screens.HomeDestination
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuickRegisterFloatingPanel
import com.example.ui.screens.RoutineScreen
import com.example.ui.screens.SavingsScreen
import com.example.ui.screens.VaccinesScreen
import com.example.ui.screens.settings.AppLockScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.AthillaTheme
import com.example.ui.theme.NightDeep
import com.example.ui.viewmodel.AthillaViewModel

private sealed interface AthillaScreen {
    data object Home : AthillaScreen
    data object Vaccines : AthillaScreen
    data object Savings : AthillaScreen
    data object Profile : AthillaScreen
    data object Settings : AthillaScreen
    data object Diary : AthillaScreen
    data object Growth : AthillaScreen
    data object Health : AthillaScreen
    data object Routine : AthillaScreen
    data object Discoveries : AthillaScreen
    data object Agenda : AthillaScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            AthillaTheme {
                AthillaUniverseApp()
            }
        }
    }
}

@Composable
fun AthillaUniverseApp(
    viewModel: AthillaViewModel = viewModel()
) {
    val profile by viewModel.babyProfile.collectAsStateWithLifecycle()
    val routineRecords by viewModel.routineRecords.collectAsStateWithLifecycle()
    val todaySummary by viewModel.todayRoutineSummary.collectAsStateWithLifecycle()
    val diaryEntries by viewModel.diaryEntries.collectAsStateWithLifecycle()
    val diaryAlbums by viewModel.diaryAlbums.collectAsStateWithLifecycle()
    val diaryMonthCovers by viewModel.diaryMonthCovers.collectAsStateWithLifecycle()
    val diaryStats by viewModel.diarySummaryStats.collectAsStateWithLifecycle()
    val growthRecords by viewModel.growthRecords.collectAsStateWithLifecycle()
    val healthRecords by viewModel.healthRecords.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    val agendaEvents by viewModel.agendaEvents.collectAsStateWithLifecycle()
    val vaccines by viewModel.vaccines.collectAsStateWithLifecycle()
    val savingsTransactions by viewModel.savingsTransactions.collectAsStateWithLifecycle()
    val medicationReminders by viewModel.medicationReminders.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val storageReport by viewModel.storageReport.collectAsStateWithLifecycle()
    val notificationStatus by viewModel.notificationStatus.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val quickRegisterOnHome by viewModel.quickRegisterExpanded.collectAsStateWithLifecycle()

    var currentScreen by remember { mutableStateOf<AthillaScreen>(AthillaScreen.Home) }
    var isAppUnlocked by remember { mutableStateOf(!appSettings.appLockEnabled) }
    var showOverlayQuickRegister by remember { mutableStateOf(false) }
    var activeRoutineDialogType by remember { mutableStateOf<String?>(null) }
    var editingRoutineRecord by remember { mutableStateOf<RoutineRecordEntity?>(null) }
    var showNotificationsDialog by remember { mutableStateOf(false) }

    if (appSettings.appLockEnabled && !isAppUnlocked) {
        AppLockScreen(
            babyName = profile.name,
            useBiometric = appSettings.useBiometric,
            hasPinConfigured = appSettings.hasPinConfigured,
            onVerifyPin = viewModel::verifyAppPin,
            onUnlocked = { isAppUnlocked = true }
        )
        return
    }

    val selectedBottomTab: BottomNavTab? = when (currentScreen) {
        AthillaScreen.Home -> BottomNavTab.HOME
        AthillaScreen.Vaccines -> BottomNavTab.VACCINES
        AthillaScreen.Savings -> BottomNavTab.SAVINGS
        AthillaScreen.Profile, AthillaScreen.Settings -> BottomNavTab.PROFILE
        else -> null
    }

    val pendingVaccines = remember(vaccines) { vaccines.filter { !it.applied } }
    val upcomingAgenda = remember(agendaEvents) { agendaEvents.filter { !it.completed } }
    val hasPendingReminders = appSettings.notificationsEnabled && (pendingVaccines.isNotEmpty() || upcomingAgenda.isNotEmpty())

    StarryNightBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                AthillaBottomNavigationBar(
                    selectedTab = selectedBottomTab,
                    onSelectTab = { tab ->
                        showOverlayQuickRegister = false
                        currentScreen = when (tab) {
                            BottomNavTab.HOME -> AthillaScreen.Home
                            BottomNavTab.VACCINES -> AthillaScreen.Vaccines
                            BottomNavTab.SAVINGS -> AthillaScreen.Savings
                            BottomNavTab.PROFILE -> AthillaScreen.Profile
                        }
                    },
                    onCenterPlusClick = {
                        if (currentScreen == AthillaScreen.Home) {
                            viewModel.toggleQuickRegister()
                        } else {
                            showOverlayQuickRegister = !showOverlayQuickRegister
                        }
                    }
                )
            }
        ) { innerPadding ->
            val bottomOnly = PaddingValues(bottom = innerPadding.calculateBottomPadding())

            Box(modifier = Modifier.fillMaxSize()) {
                when (currentScreen) {
                    AthillaScreen.Home -> HomeScreen(
                        profile = profile,
                        todaySummary = todaySummary,
                        hasPendingReminders = hasPendingReminders,
                        quickRegisterExpanded = quickRegisterOnHome,
                        onCloseQuickRegister = { viewModel.setQuickRegisterExpanded(false) },
                        onQuickRegisterSelect = { type ->
                            editingRoutineRecord = null
                            activeRoutineDialogType = type
                        },
                        onMenuClick = { dest ->
                            currentScreen = when (dest) {
                                HomeDestination.DIARY -> AthillaScreen.Diary
                                HomeDestination.GROWTH -> AthillaScreen.Growth
                                HomeDestination.HEALTH -> AthillaScreen.Health
                                HomeDestination.ROUTINE -> AthillaScreen.Routine
                                HomeDestination.DISCOVERIES -> AthillaScreen.Discoveries
                                HomeDestination.AGENDA -> AthillaScreen.Agenda
                            }
                        },
                        onProfileCardClick = { currentScreen = AthillaScreen.Profile },
                        onRoutineSummaryClick = { currentScreen = AthillaScreen.Routine },
                        onNotificationsClick = { showNotificationsDialog = true },
                        bottomContentPadding = bottomOnly
                    )

                    AthillaScreen.Diary -> DiaryModuleScreen(
                        profile = profile,
                        entries = diaryEntries,
                        albums = diaryAlbums,
                        monthCovers = diaryMonthCovers,
                        stats = diaryStats,
                        onBackToHome = { currentScreen = AthillaScreen.Home },
                        onUpdateBabyPhoto = viewModel::updateBabyPhotoUri,
                        onSaveEntry = viewModel::saveDiary,
                        onDeleteEntry = viewModel::deleteDiary,
                        onDeleteEntriesByIds = viewModel::deleteDiariesByIds,
                        onToggleFavorite = viewModel::toggleDiaryFavorite,
                        onSaveAlbum = viewModel::saveDiaryAlbum,
                        onDeleteAlbum = viewModel::deleteDiaryAlbum,
                        onSaveMonthCover = viewModel::saveDiaryMonthCover,
                        bottomPadding = bottomOnly
                    )

                    AthillaScreen.Growth -> GrowthScreen(
                        records = growthRecords,
                        onBack = { currentScreen = AthillaScreen.Home },
                        onSave = viewModel::saveGrowth,
                        onDelete = viewModel::deleteGrowth,
                        bottomPadding = bottomOnly
                    )

                    AthillaScreen.Health -> HealthScreen(
                        profile = profile,
                        records = healthRecords,
                        onBack = { currentScreen = AthillaScreen.Home },
                        onSave = viewModel::saveHealth,
                        onDelete = viewModel::deleteHealth,
                        bottomPadding = bottomOnly
                    )

                    AthillaScreen.Routine -> RoutineScreen(
                        records = routineRecords,
                        todaySummary = todaySummary,
                        onBack = { currentScreen = AthillaScreen.Home },
                        onQuickAdd = { type ->
                            editingRoutineRecord = null
                            activeRoutineDialogType = type
                        },
                        onEdit = { record ->
                            editingRoutineRecord = record
                            activeRoutineDialogType = record.type
                        },
                        onDelete = viewModel::deleteRoutine,
                        bottomPadding = bottomOnly
                    )

                    AthillaScreen.Discoveries -> DiscoveriesScreen(
                        milestones = milestones,
                        onBack = { currentScreen = AthillaScreen.Home },
                        onSave = viewModel::saveMilestone,
                        onDelete = viewModel::deleteMilestone,
                        bottomPadding = bottomOnly
                    )

                    AthillaScreen.Agenda -> AgendaScreen(
                        events = agendaEvents,
                        onBack = { currentScreen = AthillaScreen.Home },
                        onSave = viewModel::saveAgendaEvent,
                        onDelete = viewModel::deleteAgendaEvent,
                        bottomPadding = bottomOnly
                    )

                    AthillaScreen.Vaccines -> VaccinesScreen(
                        vaccines = vaccines,
                        onToggleApplied = viewModel::toggleVaccineApplied,
                        onSave = viewModel::saveVaccine,
                        onDelete = viewModel::deleteVaccine,
                        bottomPadding = bottomOnly
                    )

                    AthillaScreen.Savings -> SavingsScreen(
                        profile = profile,
                        transactions = savingsTransactions,
                        onSaveTransaction = viewModel::saveSavingsTransaction,
                        onDeleteTransaction = viewModel::deleteSavingsTransaction,
                        onUpdateGoalCents = { newGoal ->
                            viewModel.saveProfile(profile.copy(savingsGoalCents = newGoal))
                        },
                        bottomPadding = bottomOnly
                    )

                    AthillaScreen.Profile -> ProfileScreen(
                        profile = profile,
                        onSaveProfile = viewModel::saveProfile,
                        onOpenSettings = {
                            viewModel.refreshStorageReport()
                            viewModel.refreshNotifications()
                            currentScreen = AthillaScreen.Settings
                        },
                        bottomPadding = bottomOnly
                    )

                    AthillaScreen.Settings -> SettingsScreen(
                        profile = profile,
                        settings = appSettings,
                        notificationStatus = notificationStatus,
                        storageReport = storageReport,
                        backupState = backupState,
                        medicationReminders = medicationReminders,
                        onBack = { currentScreen = AthillaScreen.Profile },
                        onSaveProfile = viewModel::saveProfile,
                        onUpdateSettings = viewModel::updateSettings,
                        onSetAppPin = viewModel::setAppPin,
                        onRefreshNotifications = viewModel::refreshNotifications,
                        onSendTestNotification = viewModel::sendTestNotification,
                        onPreviewSound = viewModel::previewNotificationSound,
                        onStopSoundPreview = viewModel::stopNotificationSoundPreview,
                        onSaveMedicationReminder = viewModel::saveMedicationReminder,
                        onDeleteMedicationReminder = viewModel::deleteMedicationReminder,
                        onRefreshStorage = viewModel::refreshStorageReport,
                        onDeleteMediaFile = viewModel::deleteMediaFile,
                        onSaveBackupEmail = viewModel::saveBackupEmail,
                        onGenerateCompleteBackup = viewModel::generateCompleteBackup,
                        onSaveGeneratedBackupToUri = viewModel::saveGeneratedBackupToUri,
                        onInspectBackupForRestore = viewModel::inspectBackupForRestore,
                        onConfirmRestoreBackup = viewModel::confirmRestoreBackup,
                        onClearBackupState = viewModel::clearBackupState,
                        bottomPadding = bottomOnly
                    )
                }

                // Floating "Registrar agora" overlay when central + is tapped on non-Home tabs
                AnimatedVisibility(
                    visible = showOverlayQuickRegister && currentScreen != AthillaScreen.Home,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(NightDeep.copy(alpha = 0.55f))
                            .clickable(
                                indication = null,
                                interactionSource = remember { MutableInteractionSource() },
                                onClick = { showOverlayQuickRegister = false }
                            )
                    )
                }

                AnimatedVisibility(
                    visible = showOverlayQuickRegister && currentScreen != AthillaScreen.Home,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 600.dp)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = innerPadding.calculateBottomPadding() + 6.dp
                        )
                ) {
                    QuickRegisterFloatingPanel(
                        onSelectType = { type ->
                            showOverlayQuickRegister = false
                            editingRoutineRecord = null
                            activeRoutineDialogType = type
                        },
                        onClose = { showOverlayQuickRegister = false }
                    )
                }
            }
        }
    }

    // Specific Form Dialog for any of the 5 Registrar Agora actions
    val dialogType = activeRoutineDialogType
    if (dialogType != null) {
        RoutineEntryDialog(
            initialType = dialogType,
            existingRecord = editingRoutineRecord,
            onDismiss = {
                activeRoutineDialogType = null
                editingRoutineRecord = null
            },
            onSave = { record ->
                viewModel.saveRoutine(record)
                activeRoutineDialogType = null
                editingRoutineRecord = null
            }
        )
    }

    if (showNotificationsDialog) {
        NotificationsSummaryDialog(
            pendingVaccines = pendingVaccines,
            upcomingAgenda = upcomingAgenda,
            onDismiss = { showNotificationsDialog = false },
            onOpenVaccines = { currentScreen = AthillaScreen.Vaccines },
            onOpenAgenda = { currentScreen = AthillaScreen.Agenda }
        )
    }
}
