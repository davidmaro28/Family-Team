package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutUser
import com.example.data.HouseholdRepository
import com.example.data.HouseholdTask
import com.example.data.configureAppCheck
import com.example.ui.components.mapEquilibraIcon
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HouseholdScreen
import com.example.ui.screens.KidsScreen
import com.example.ui.screens.LogTaskSheet
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.RankingAndFavorsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.EquilibraTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.loadThemeMode
import com.example.ui.theme.saveThemeMode
import com.example.viewmodel.AiCoachViewModel
import com.example.viewmodel.HouseholdViewModel
import com.example.viewmodel.HouseholdsUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class EquilibraTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Inicio", Icons.Filled.Home, Icons.Outlined.Home),
    TASKS("Tareas", Icons.Filled.TaskAlt, Icons.Outlined.TaskAlt),
    RANKING("Ranking", Icons.Filled.Balance, Icons.Outlined.Balance),
    KIDS("Peques", Icons.Filled.ChildCare, Icons.Outlined.ChildCare),
    HOUSEHOLD("Hogar", Icons.Filled.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {
    private val deepLinkInviteCode = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must execute before setContent, ViewModels, or any Firebase call.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        deepLinkInviteCode.value = extractInviteFromIntent(intent)

        setContent {
            var themeMode by remember { mutableStateOf(loadThemeMode(this)) }
            val useDark = when (themeMode) {
                ThemeMode.DAY -> false
                ThemeMode.NIGHT -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            EquilibraTheme(darkTheme = useDark) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    EquilibraRoot(
                        pendingInviteFromIntent = deepLinkInviteCode.value,
                        onClearPendingIntent = { deepLinkInviteCode.value = null },
                        themeMode = themeMode,
                        isDarkActive = useDark,
                        onChangeThemeMode = { newMode ->
                            themeMode = newMode
                            saveThemeMode(this, newMode)
                        },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractInviteFromIntent(intent)?.let { code ->
            deepLinkInviteCode.value = code
        }
    }

    private fun extractInviteFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val codeParam = data.getQueryParameter("code")
        return codeParam?.takeIf { it.isNotBlank() }
    }
}

@Composable
private fun EquilibraRoot(
    pendingInviteFromIntent: String?,
    onClearPendingIntent: () -> Unit,
    themeMode: ThemeMode,
    isDarkActive: Boolean,
    onChangeThemeMode: (ThemeMode) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            // Let the first frame finish syncing with SurfaceSyncGroup before starting Credential Manager IPC.
            androidx.compose.runtime.withFrameNanos { }
            kotlinx.coroutines.delay(500)
            if (Firebase.auth.currentUser == null) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = CredentialManager.create(context),
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onUnauthenticated = {},
                    scope = scope,
                )
            }
        }
    }

    if (currentUser == null) {
        AuthScreen(
            pendingInviteCode = pendingInviteFromIntent,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedEquilibraApp(
                currentUserId = uid,
                pendingInviteFromIntent = pendingInviteFromIntent,
                onClearPendingIntent = onClearPendingIntent,
                themeMode = themeMode,
                isDarkActive = isDarkActive,
                onChangeThemeMode = onChangeThemeMode,
                onSignOut = {
                    signOutUser(CredentialManager.create(context), scope) {
                        currentUser = null
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedEquilibraApp(
    currentUserId: String,
    pendingInviteFromIntent: String?,
    onClearPendingIntent: () -> Unit,
    themeMode: ThemeMode,
    isDarkActive: Boolean,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val databaseId = remember(appContext) { appContext.getString(R.string.firestore_database_id) }

    val householdViewModel: HouseholdViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val db = FirebaseFirestore.getInstance(databaseId)
                HouseholdViewModel(HouseholdRepository(db), currentUserId)
            }
        },
    )
    val aiCoachViewModel: AiCoachViewModel = viewModel(key = "ai_$currentUserId")

    val householdsState by householdViewModel.householdsState.collectAsStateWithLifecycle()
    val activeData by householdViewModel.activeData.collectAsStateWithLifecycle()
    val balanceSnapshot by householdViewModel.balanceSnapshot.collectAsStateWithLifecycle()
    val currentWeekSnapshot by householdViewModel.currentWeekSnapshot.collectAsStateWithLifecycle()
    val rankingPeriod by householdViewModel.rankingPeriod.collectAsStateWithLifecycle()
    val anchorDateKey by householdViewModel.anchorDateKey.collectAsStateWithLifecycle()
    val runningTimer by householdViewModel.runningTimer.collectAsStateWithLifecycle()
    val feedback by householdViewModel.feedback.collectAsStateWithLifecycle()
    val isBusy by householdViewModel.isBusy.collectAsStateWithLifecycle()
    val pendingInviteCode by householdViewModel.pendingInviteCode.collectAsStateWithLifecycle()
    val aiState by aiCoachViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(pendingInviteFromIntent) {
        if (!pendingInviteFromIntent.isNullOrBlank()) {
            householdViewModel.setPendingInviteCode(pendingInviteFromIntent)
            onClearPendingIntent()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback?.nonce) {
        feedback?.let {
            snackbarHostState.showSnackbar(it.message)
            householdViewModel.clearFeedback()
        }
    }

    var currentTab by remember { mutableStateOf(EquilibraTab.HOME) }
    var tasksInitialSubTab by remember { mutableIntStateOf(0) }
    var rankingInitialSubTab by remember { mutableIntStateOf(0) }
    var openVacationDialogOnHousehold by remember { mutableStateOf(false) }
    var showQuickPicker by remember { mutableStateOf(false) }
    var quickLogTask by remember { mutableStateOf<HouseholdTask?>(null) }

    when (val state = householdsState) {
        HouseholdsUiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is HouseholdsUiState.Error -> {
            OnboardingScreen(
                pendingInviteCode = pendingInviteCode,
                isBusy = isBusy,
                errorMessage = state.message,
                onCreateHousehold = householdViewModel::createHousehold,
                onJoinHousehold = householdViewModel::joinHousehold,
                onSignOut = onSignOut,
            )
        }
        is HouseholdsUiState.Success -> {
            val data = activeData
            if (state.households.isEmpty() || data == null) {
                OnboardingScreen(
                    pendingInviteCode = pendingInviteCode,
                    isBusy = isBusy,
                    errorMessage = if (feedback?.isError == true) feedback?.message else null,
                    onCreateHousehold = householdViewModel::createHousehold,
                    onJoinHousehold = householdViewModel::joinHousehold,
                    onSignOut = onSignOut,
                )
            } else {
                if (currentTab != EquilibraTab.HOME) {
                    BackHandler { currentTab = EquilibraTab.HOME }
                }

                val scopeForSnackbar = rememberCoroutineScope()

                androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isWide = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!isWide) {
                            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                                EquilibraTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        if (currentTab == EquilibraTab.HOME || currentTab == EquilibraTab.TASKS) {
                            FloatingActionButton(
                                onClick = { showQuickPicker = true },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.testTag("quick_log_fab"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Registrar tarea")
                            }
                        }
                    },
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                    ) {
                        if (isWide) {
                            NavigationRail {
                                EquilibraTab.entries.forEach { tab ->
                                    NavigationRailItem(
                                        selected = currentTab == tab,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label) },
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.weight(1f).fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 720.dp),
                            ) {
                            when (currentTab) {
                                EquilibraTab.HOME -> HomeScreen(
                                    data = data,
                                    currentUserId = currentUserId,
                                    weekSnapshot = currentWeekSnapshot,
                                    showVacationPrompt = householdViewModel.shouldShowWeeklyVacationPrompt(data),
                                    runningTimer = runningTimer,
                                    themeMode = themeMode,
                                    isDarkActive = isDarkActive,
                                    onToggleThemeQuick = {
                                        onChangeThemeMode(if (isDarkActive) ThemeMode.DAY else ThemeMode.NIGHT)
                                    },
                                    onDismissVacationPrompt = { householdViewModel.dismissWeeklyVacationPrompt(data.household.id) },
                                    onOpenVacationEditor = {
                                        openVacationDialogOnHousehold = true
                                        currentTab = EquilibraTab.HOUSEHOLD
                                    },
                                    onQuickLogTask = { quickLogTask = it },
                                    onPauseTimer = householdViewModel::pauseTimer,
                                    onResumeTimer = householdViewModel::resumeTimer,
                                    onStopTimer = { householdViewModel.stopAndLogTimer(data.household.id) },
                                    onCancelTimer = householdViewModel::cancelTimer,
                                    onOpenFavors = {
                                        rankingInitialSubTab = 1
                                        currentTab = EquilibraTab.RANKING
                                    },
                                    onOpenRanking = {
                                        rankingInitialSubTab = 0
                                        currentTab = EquilibraTab.RANKING
                                    },
                                    onOpenPendingTasks = {
                                        tasksInitialSubTab = 1
                                        currentTab = EquilibraTab.TASKS
                                    },
                                    onRespondSuggestion = { id, status ->
                                        householdViewModel.updateSuggestionStatus(data.household.id, id, status)
                                    },
                                    onUpdateRedemption = { id, status ->
                                        householdViewModel.updateRedemptionStatus(data.household.id, id, status)
                                    },
                                )

                                EquilibraTab.TASKS -> TasksScreen(
                                    data = data,
                                    currentUserId = currentUserId,
                                    initialSubTab = tasksInitialSubTab,
                                    onConsumeInitialSubTab = { tasksInitialSubTab = 0 },
                                    runningTimer = runningTimer,
                                    onLogTask = { task, dateKey, mins, note, memberUid ->
                                        householdViewModel.logTask(data.household.id, task, dateKey, mins, note, memberUid)
                                    },
                                    onSaveExtraordinaryTask = { existingId, title, cat, mins, pts, assignedUid, note ->
                                        householdViewModel.saveExtraordinaryTask(
                                            data.household.id, existingId, title, cat, mins, pts, assignedUid, note
                                        )
                                    },
                                    onDeleteExtraordinaryTask = { extraId ->
                                        householdViewModel.deleteExtraordinaryTask(data.household.id, extraId)
                                    },
                                    onCompleteExtraordinaryTask = { extra, dateKey, mins, note, memberUid ->
                                        householdViewModel.completeExtraordinaryTask(
                                            data.household.id, extra, dateKey, mins, note, memberUid
                                        )
                                    },
                                    onStartTimer = householdViewModel::startTimer,
                                    onPauseTimer = householdViewModel::pauseTimer,
                                    onResumeTimer = householdViewModel::resumeTimer,
                                    onStopTimer = { note -> householdViewModel.stopAndLogTimer(data.household.id, note) },
                                    onCancelTimer = householdViewModel::cancelTimer,
                                    onSaveTask = { existingId, name, cat, icon, pts ->
                                        householdViewModel.saveTask(data.household.id, existingId, name, cat, icon, pts)
                                    },
                                    onArchiveTask = { taskId ->
                                        householdViewModel.archiveTask(data.household.id, taskId)
                                    },
                                    onDeleteLog = { logId ->
                                        householdViewModel.deleteTaskLog(data.household.id, logId)
                                    },
                                )

                                EquilibraTab.RANKING -> RankingAndFavorsScreen(
                                    data = data,
                                    currentUserId = currentUserId,
                                    initialSubTab = rankingInitialSubTab,
                                    onConsumeInitialSubTab = { rankingInitialSubTab = 0 },
                                    period = rankingPeriod,
                                    anchorDateKey = anchorDateKey,
                                    snapshot = balanceSnapshot,
                                    aiState = aiState,
                                    onSelectPeriod = householdViewModel::setRankingPeriod,
                                    onShiftPeriod = householdViewModel::shiftAnchorPeriod,
                                    onRequestAiAnalysis = {
                                        val snap = balanceSnapshot ?: return@RankingAndFavorsScreen
                                        val topSummary = data.logs
                                            .filter { !it.neutral && it.dateKey in snap.dateKeys }
                                            .groupBy { it.taskName }
                                            .entries
                                            .sortedByDescending { it.value.size }
                                            .take(4)
                                            .joinToString(", ") { "${it.key} (${it.value.size})" }
                                        aiCoachViewModel.analyzePeriod(data.household.name, snap, topSummary)
                                    },
                                    onSendSuggestion = { taskName, toUid, reason ->
                                        householdViewModel.sendDelegationSuggestion(data.household.id, taskName, toUid, reason)
                                    },
                                    onSaveFavor = { id, name, cat, cost, icon ->
                                        householdViewModel.saveFavorReward(data.household.id, id, name, cat, cost, icon)
                                    },
                                    onRedeemFavor = { reward, providerUid, note ->
                                        householdViewModel.redeemFavor(data.household.id, reward, providerUid, null, note)
                                    },
                                    onUpdateRedemption = { id, status ->
                                        householdViewModel.updateRedemptionStatus(data.household.id, id, status)
                                    },
                                )

                                EquilibraTab.KIDS -> KidsScreen(
                                    data = data,
                                    onAddKid = { name, pronoun, color, icon ->
                                        householdViewModel.addKid(data.household.id, name, pronoun, color, icon)
                                    },
                                    onAddKidTask = { name, stars, icon ->
                                        householdViewModel.addKidTask(data.household.id, name, stars, icon)
                                    },
                                    onLogKidTask = { kidId, kidName, task ->
                                        householdViewModel.logKidTask(data.household.id, kidId, kidName, task)
                                    },
                                    onAddKidGoal = { kidId, title, req ->
                                        householdViewModel.addKidGoal(data.household.id, kidId, title, req)
                                    },
                                    onRedeemKidGoal = { goal ->
                                        householdViewModel.redeemKidGoal(data.household.id, goal)
                                    },
                                )

                                EquilibraTab.HOUSEHOLD -> HouseholdScreen(
                                    data = data,
                                    currentUserId = currentUserId,
                                    themeMode = themeMode,
                                    onChangeThemeMode = onChangeThemeMode,
                                    openVacationDialogImmediately = openVacationDialogOnHousehold,
                                    onConsumeVacationDialogFlag = { openVacationDialogOnHousehold = false },
                                    onRegenerateInvite = { householdViewModel.regenerateInviteCode(data.household) },
                                    onUpdateHouseholdName = { householdViewModel.updateHouseholdName(data.household.id, it) },
                                    onUpdateMyProfile = { householdViewModel.updateMyProfile(data.household.id, it) },
                                    onUpdateCategoryColor = { key, hex ->
                                        householdViewModel.updateCategoryColor(data.household, key, hex)
                                    },
                                    onResetCategoryColors = {
                                        householdViewModel.resetCategoryColors(data.household.id)
                                    },
                                    onSaveWorkSchedule = { householdViewModel.saveWorkSchedule(data.household.id, it) },
                                    onAddVacationRange = { startKey, endKey, type, hours, label ->
                                        householdViewModel.addVacationRange(data.household.id, startKey, endKey, type, hours, label)
                                    },
                                    onDeleteVacationDay = { dayId ->
                                        householdViewModel.deleteVacationDay(data.household.id, dayId)
                                    },
                                    onLeaveHousehold = { householdViewModel.leaveHousehold(data.household) },
                                    onDeleteAccount = {
                                        householdViewModel.deleteMyAccountAndData(state.households, onSignOut)
                                    },
                                    onSignOut = onSignOut,
                                    onNotify = { msg ->
                                        scopeForSnackbar.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            }
                            }
                        }
                    }
                }
                }

                if (showQuickPicker) {
                    ModalBottomSheet(onDismissRequest = { showQuickPicker = false }) {
                        Text(
                            text = "¿Qué tarea o actividad quieres registrar?",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                        LazyColumn(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                            items(data.tasks.filter { !it.archived }, key = { it.id }) { task ->
                                ListItem(
                                    headlineContent = { Text(task.name) },
                                    supportingContent = {
                                        Text(
                                            if (task.neutral) "${task.categoryEnum().label} · Neutra (0 pts)"
                                            else "${task.categoryEnum().label} · ${task.pointsPerHour} pts/h"
                                        )
                                    },
                                    leadingContent = {
                                        Icon(mapEquilibraIcon(task.iconName), contentDescription = null)
                                    },
                                    modifier = Modifier
                                        .testTag("quick_pick_${task.id}")
                                        .padding(horizontal = 6.dp),
                                    trailingContent = {
                                        androidx.compose.material3.TextButton(
                                            onClick = {
                                                showQuickPicker = false
                                                quickLogTask = task
                                            }
                                        ) { Text("Elegir") }
                                    },
                                )
                            }
                        }
                    }
                }

                quickLogTask?.let { task ->
                    LogTaskSheet(
                        task = task,
                        categoryColors = data.household.categoryColors,
                        members = data.household.profileList(),
                        initialMemberUid = currentUserId,
                        runningTimer = runningTimer,
                        onDismiss = { quickLogTask = null },
                        onConfirm = { dateKey, mins, note, memberUid ->
                            householdViewModel.logTask(data.household.id, task, dateKey, mins, note, memberUid)
                            quickLogTask = null
                        },
                        onStartTimer = {
                            householdViewModel.startTimer(task)
                        },
                        onPauseTimer = householdViewModel::pauseTimer,
                        onResumeTimer = householdViewModel::resumeTimer,
                        onStopTimer = { note ->
                            householdViewModel.stopAndLogTimer(data.household.id, note)
                            quickLogTask = null
                        },
                        onCancelTimer = householdViewModel::cancelTimer,
                    )
                }
            }
        }
    }
}
