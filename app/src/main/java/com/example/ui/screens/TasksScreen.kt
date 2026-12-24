package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExtraordinaryTask
import com.example.data.HouseholdTask
import com.example.data.MemberProfile
import com.example.data.TaskCategory
import com.example.domain.BalanceCalculator
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.StatusPill
import com.example.ui.components.mapEquilibraIcon
import com.example.ui.theme.categoryColor
import com.example.util.DateUtils
import com.example.viewmodel.ActiveHouseholdData
import com.example.viewmodel.RunningTimerState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun TasksScreen(
    data: ActiveHouseholdData,
    currentUserId: String,
    initialSubTab: Int = 0,
    onConsumeInitialSubTab: () -> Unit = {},
    runningTimer: RunningTimerState?,
    onLogTask: (HouseholdTask, String, Int, String?, String) -> Unit,
    onSaveExtraordinaryTask: (String?, String, TaskCategory, Int, Double, String?, String?) -> Unit,
    onDeleteExtraordinaryTask: (String) -> Unit,
    onCompleteExtraordinaryTask: (ExtraordinaryTask, String, Int, String?, String) -> Unit,
    onStartTimer: (HouseholdTask) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: (String?) -> Unit,
    onCancelTimer: () -> Unit,
    onSaveTask: (String?, String, TaskCategory, String, Double) -> Unit,
    onArchiveTask: (String) -> Unit,
    onDeleteLog: (String) -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(initialSubTab) } // 0 = Catálogo, 1 = Pendientes, 2 = Historial
    LaunchedEffect(initialSubTab) {
        if (initialSubTab != 0) {
            selectedTab = initialSubTab
            onConsumeInitialSubTab()
        }
    }

    var selectedCategory by remember { mutableStateOf<TaskCategory?>(null) }
    var pendingCategory by remember { mutableStateOf<TaskCategory?>(null) }
    var pendingAssigneeFilter by remember { mutableStateOf("ALL") } // "ALL", "NONE", or memberUid
    var historyFilter by remember { mutableIntStateOf(0) } // 0 = Todas, 1 = Hogar, 2 = Neutras
    var taskToLog by remember { mutableStateOf<HouseholdTask?>(null) }
    var taskToEdit by remember { mutableStateOf<HouseholdTask?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showCreateExtraDialog by remember { mutableStateOf(false) }
    var extraToEdit by remember { mutableStateOf<ExtraordinaryTask?>(null) }
    var extraToComplete by remember { mutableStateOf<ExtraordinaryTask?>(null) }

    val members = remember(data.household) { data.household.profileList() }
    val activeTasks = remember(data.tasks, selectedCategory) {
        data.tasks.filter { !it.archived && (selectedCategory == null || it.categoryEnum() == selectedCategory) }
    }
    val filteredPending = remember(data.extraordinaryTasks, pendingCategory, pendingAssigneeFilter) {
        data.extraordinaryTasks.filter { extra ->
            val catOk = pendingCategory == null || extra.categoryEnum() == pendingCategory
            val assigneeOk = when (pendingAssigneeFilter) {
                "ALL" -> true
                "NONE" -> extra.assignedMemberUid.isNullOrBlank()
                else -> extra.assignedMemberUid == pendingAssigneeFilter
            }
            catOk && assigneeOk
        }
    }
    val filteredLogs = remember(data.logs, historyFilter) {
        when (historyFilter) {
            1 -> data.logs.filter { !it.neutral }
            2 -> data.logs.filter { it.neutral }
            else -> data.logs
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Tareas y actividades", style = MaterialTheme.typography.headlineMedium)
                Button(
                    onClick = {
                        if (selectedTab == 1) showCreateExtraDialog = true
                        else showCreateDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("add_custom_task_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (selectedTab == 1) "Pendiente" else "Nueva")
                }
            }
            Spacer(Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    modifier = Modifier.testTag("tasks_tab_catalog"),
                ) { Text("Catálogo", maxLines = 1) }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    modifier = Modifier.testTag("tasks_tab_pending"),
                ) {
                    val count = data.extraordinaryTasks.size
                    Text(if (count > 0) "Pendientes ($count)" else "Pendientes", maxLines = 1)
                }
                SegmentedButton(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    modifier = Modifier.testTag("tasks_tab_history"),
                ) { Text("Historial", maxLines = 1) }
            }
            if (runningTimer != null) {
                Spacer(Modifier.height(10.dp))
                RunningTimerCard(
                    timer = runningTimer,
                    onPause = onPauseTimer,
                    onResume = onResumeTimer,
                    onStop = { onStopTimer(null) },
                    onCancel = onCancelTimer,
                )
            }
        }

        if (selectedTab == 0) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("Todas") },
                    )
                }
                items(TaskCategory.entries) { cat ->
                    val dotColor = data.household.colorForKey(cat.name)
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(activeTasks, key = { it.id }) { task ->
                    val isThisActive = runningTimer?.task?.id == task.id
                    val isOtherActive = runningTimer != null && !isThisActive
                    TaskCatalogCard(
                        task = task,
                        catColor = data.household.colorForKey(task.category),
                        isTimerActiveForTask = isThisActive,
                        isTimerPaused = isThisActive && (runningTimer?.paused == true),
                        isOtherTimerActive = isOtherActive,
                        onLogClick = { taskToLog = task },
                        onTimerClick = {
                            when {
                                isThisActive && runningTimer?.paused == true -> onResumeTimer()
                                isThisActive -> onPauseTimer()
                                else -> onStartTimer(task)
                            }
                        },
                        onEditClick = { taskToEdit = task },
                    )
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        } else if (selectedTab == 1) {
            // Extraordinary Pending Tasks section
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = pendingAssigneeFilter == "ALL",
                        onClick = { pendingAssigneeFilter = "ALL" },
                        label = { Text("Todas") },
                    )
                }
                item {
                    FilterChip(
                        selected = pendingAssigneeFilter == "NONE",
                        onClick = { pendingAssigneeFilter = "NONE" },
                        label = { Text("Sin asignar") },
                    )
                }
                items(members, key = { it.uid }) { member ->
                    FilterChip(
                        selected = pendingAssigneeFilter == member.uid,
                        onClick = { pendingAssigneeFilter = if (pendingAssigneeFilter == member.uid) "ALL" else member.uid },
                        leadingIcon = {
                            MemberAvatar(member.photoInitial, member.colorHex, size = 18.dp)
                        },
                        label = { Text(member.name) },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = pendingCategory == null,
                        onClick = { pendingCategory = null },
                        label = { Text("Todas las categorías") },
                    )
                }
                items(TaskCategory.entries) { cat ->
                    val dotColor = data.household.colorForKey(cat.name)
                    FilterChip(
                        selected = pendingCategory == cat,
                        onClick = { pendingCategory = if (pendingCategory == cat) null else cat },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                        },
                        label = { Text(cat.label) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filteredPending.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.PendingActions,
                            title = if (data.extraordinaryTasks.isEmpty()) "Sin tareas extraordinarias pendientes" else "Nada con este filtro",
                            subtitle = "Apunta recados puntuales como llevar el coche al taller, pagar una factura o ir al veterinario. Al completarlas pasan al historial.",
                        )
                    }
                    if (data.extraordinaryTasks.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Button(
                                    onClick = { showCreateExtraDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Añadir tarea pendiente")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredPending, key = { it.id }) { extra ->
                        ExtraordinaryTaskCard(
                            task = extra,
                            catColor = data.household.colorForKey(extra.category),
                            assignedMember = extra.assignedMemberUid?.let { data.household.memberProfiles[it] },
                            onCompleteClick = { extraToComplete = extra },
                            onEditClick = { extraToEdit = extra },
                        )
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Todas", "Hogar", "Neutras / Salud").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = historyFilter == idx,
                        onClick = { historyFilter = idx },
                        label = { Text(label) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filteredLogs.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.History,
                            title = "Aún no hay registros",
                            subtitle = "Registra tu primera tarea o actividad neutra desde el catálogo.",
                        )
                    }
                } else {
                    items(filteredLogs, key = { it.id }) { log ->
                        val profile = data.household.memberProfiles[log.memberUid]
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 1.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MemberAvatar(
                                    initial = profile?.photoInitial ?: "M",
                                    colorHex = profile?.colorHex ?: "#2B6B62",
                                    size = 38.dp,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(log.taskName, style = MaterialTheme.typography.titleMedium)
                                        if (log.taskId.startsWith("extra_")) {
                                            StatusPill(
                                                text = "Extraordinaria",
                                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${data.household.memberName(log.memberUid)} · ${DateUtils.displayShortDate(log.dateKey)} · ${DateUtils.formatMinutes(log.minutes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    log.note?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                val catColor = data.household.colorForKey(log.category)
                                if (log.neutral) {
                                    StatusPill(
                                        text = "Neutra",
                                        containerColor = catColor.copy(alpha = 0.16f),
                                        contentColor = catColor,
                                    )
                                } else {
                                    StatusPill(
                                        text = "+${DateUtils.formatPoints(log.pointsAwarded)} pt",
                                        containerColor = catColor.copy(alpha = 0.16f),
                                        contentColor = catColor,
                                    )
                                }
                                if (log.memberUid == currentUserId || currentUserId == data.household.ownerUid) {
                                    IconButton(onClick = { onDeleteLog(log.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Eliminar registro",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    taskToLog?.let { task ->
        LogTaskSheet(
            task = task,
            categoryColors = data.household.categoryColors,
            members = members,
            initialMemberUid = currentUserId,
            runningTimer = runningTimer,
            onDismiss = { taskToLog = null },
            onConfirm = { dateKey, minutes, note, memberUid ->
                onLogTask(task, dateKey, minutes, note, memberUid)
                taskToLog = null
            },
            onStartTimer = {
                onStartTimer(task)
            },
            onPauseTimer = onPauseTimer,
            onResumeTimer = onResumeTimer,
            onStopTimer = { note ->
                onStopTimer(note)
                taskToLog = null
            },
            onCancelTimer = onCancelTimer,
        )
    }

    extraToComplete?.let { extra ->
        LogTaskSheet(
            task = extra.toHouseholdTask(),
            categoryColors = data.household.categoryColors,
            members = members,
            initialMemberUid = extra.assignedMemberUid ?: currentUserId,
            initialMinutes = extra.estimatedMinutes,
            initialNote = extra.note.orEmpty(),
            showTimerControls = false,
            confirmLabel = "Completar y guardar",
            runningTimer = null,
            onDismiss = { extraToComplete = null },
            onConfirm = { dateKey, minutes, note, memberUid ->
                onCompleteExtraordinaryTask(extra, dateKey, minutes, note, memberUid)
                extraToComplete = null
            },
            onStartTimer = {},
            onPauseTimer = {},
            onResumeTimer = {},
            onStopTimer = {},
            onCancelTimer = {},
        )
    }

    if (showCreateDialog) {
        EditTaskDialog(
            existing = null,
            categoryColors = data.household.categoryColors,
            onDismiss = { showCreateDialog = false },
            onSave = { name, cat, icon, pts ->
                onSaveTask(null, name, cat, icon, pts)
                showCreateDialog = false
            },
        )
    }

    taskToEdit?.let { task ->
        EditTaskDialog(
            existing = task,
            categoryColors = data.household.categoryColors,
            onDismiss = { taskToEdit = null },
            onSave = { name, cat, icon, pts ->
                onSaveTask(task.id, name, cat, icon, pts)
                taskToEdit = null
            },
            onArchive = {
                onArchiveTask(task.id)
                taskToEdit = null
            },
        )
    }

    if (showCreateExtraDialog) {
        EditExtraordinaryTaskDialog(
            existing = null,
            members = members,
            categoryColors = data.household.categoryColors,
            onDismiss = { showCreateExtraDialog = false },
            onSave = { title, cat, mins, pts, assignedUid, note ->
                onSaveExtraordinaryTask(null, title, cat, mins, pts, assignedUid, note)
                showCreateExtraDialog = false
            },
        )
    }

    extraToEdit?.let { extra ->
        EditExtraordinaryTaskDialog(
            existing = extra,
            members = members,
            categoryColors = data.household.categoryColors,
            onDismiss = { extraToEdit = null },
            onSave = { title, cat, mins, pts, assignedUid, note ->
                onSaveExtraordinaryTask(extra.id, title, cat, mins, pts, assignedUid, note)
                extraToEdit = null
            },
            onDelete = {
                onDeleteExtraordinaryTask(extra.id)
                extraToEdit = null
            },
        )
    }
}

@Composable
private fun TaskCatalogCard(
    task: HouseholdTask,
    catColor: Color,
    isTimerActiveForTask: Boolean,
    isTimerPaused: Boolean,
    isOtherTimerActive: Boolean,
    onLogClick: () -> Unit,
    onTimerClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onLogClick),
        shape = MaterialTheme.shapes.large,
        color = if (isTimerActiveForTask) {
            catColor.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        tonalElevation = if (isTimerActiveForTask) 2.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(catColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = mapEquilibraIcon(task.iconName),
                    contentDescription = null,
                    tint = catColor,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(task.name, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = task.categoryEnum().label,
                        style = MaterialTheme.typography.bodySmall,
                        color = catColor,
                        fontWeight = FontWeight.Medium,
                    )
                    if (isTimerActiveForTask) {
                        StatusPill(
                            text = if (isTimerPaused) "En pausa" else "En curso",
                            containerColor = if (isTimerPaused) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary,
                            contentColor = if (isTimerPaused) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
                        )
                    } else if (task.neutral) {
                        StatusPill("0 pts · Neutra", catColor.copy(alpha = 0.14f), catColor)
                    } else {
                        StatusPill(
                            "${DateUtils.formatPoints(task.pointsPerHour)} pts/h",
                            catColor.copy(alpha = 0.14f),
                            catColor,
                        )
                    }
                }
            }
            IconButton(
                onClick = onTimerClick,
                enabled = !isOtherTimerActive,
                modifier = Modifier.testTag("task_timer_button_${task.id}"),
            ) {
                Icon(
                    imageVector = when {
                        isTimerActiveForTask && !isTimerPaused -> Icons.Outlined.Pause
                        else -> Icons.Outlined.PlayArrow
                    },
                    contentDescription = when {
                        isTimerActiveForTask && !isTimerPaused -> "Pausar cronómetro"
                        isTimerActiveForTask && isTimerPaused -> "Reanudar cronómetro"
                        isOtherTimerActive -> "Ya hay otro cronómetro activo"
                        else -> "Iniciar cronómetro"
                    },
                    tint = if (isOtherTimerActive) {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
            IconButton(onClick = onEditClick) {
                Icon(
                    Icons.Outlined.Edit,
                    contentDescription = "Editar tarea",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogTaskSheet(
    task: HouseholdTask,
    categoryColors: Map<String, String> = emptyMap(),
    members: List<MemberProfile> = emptyList(),
    initialMemberUid: String = "",
    initialMinutes: Int = 30,
    initialNote: String = "",
    showTimerControls: Boolean = true,
    confirmLabel: String = "Guardar",
    runningTimer: RunningTimerState?,
    onDismiss: () -> Unit,
    onConfirm: (dateKey: String, minutes: Int, note: String?, memberUid: String) -> Unit,
    onStartTimer: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: (String?) -> Unit,
    onCancelTimer: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var minutesText by remember(task.id, initialMinutes) { mutableStateOf(initialMinutes.coerceIn(1, 1440).toString()) }
    var selectedDateKey by remember { mutableStateOf(DateUtils.todayKey()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var note by remember(task.id, initialNote) { mutableStateOf(initialNote) }
    var selectedMemberUid by remember(task.id, initialMemberUid, members) {
        mutableStateOf(
            initialMemberUid.takeIf { it.isNotBlank() }
                ?: members.firstOrNull()?.uid.orEmpty()
        )
    }
    val minutes = minutesText.toIntOrNull()?.coerceIn(1, 1440) ?: initialMinutes.coerceIn(1, 1440)
    val previewPoints = if (task.neutral) 0.0 else BalanceCalculator.calculatePoints(task.pointsPerHour, minutes)
    val today = DateUtils.todayKey()
    val yesterday = DateUtils.shiftDays(today, -1)
    val isCustomDate = selectedDateKey != today && selectedDateKey != yesterday
    val catColor = categoryColor(task.category, categoryColors)

    if (showDatePicker) {
        val initialMillis = remember(selectedDateKey) {
            val cal = DateUtils.parseDateKey(selectedDateKey)
            cal?.let {
                val utc = java.util.Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    clear()
                    set(it.get(java.util.Calendar.YEAR), it.get(java.util.Calendar.MONTH), it.get(java.util.Calendar.DAY_OF_MONTH))
                }
                utc.timeInMillis
            }
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            selectedDateKey = sdf.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) { Text("Elegir") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(catColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        mapEquilibraIcon(task.iconName),
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(task.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (task.neutral) "${task.categoryEnum().label} · Neutra (0 pts)"
                        else "${task.categoryEnum().label} · ${DateUtils.formatPoints(task.pointsPerHour)} pts/h",
                        style = MaterialTheme.typography.bodySmall,
                        color = catColor,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            // Quick duration chips
            Text("Tiempo invertido", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf(15, 30, 45, 60, 90, 120)) { preset ->
                    FilterChip(
                        selected = minutes == preset,
                        onClick = { minutesText = preset.toString() },
                        label = { Text(DateUtils.formatMinutes(preset)) },
                    )
                }
            }

            OutlinedTextField(
                value = minutesText,
                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) minutesText = it },
                label = { Text("Minutos exactos") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("log_minutes_input"),
                shape = RoundedCornerShape(14.dp),
            )

            // Live proportional calculation banner
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = catColor.copy(alpha = 0.14f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (task.neutral) "No suma al ranking de carga"
                        else "${DateUtils.formatPoints(task.pointsPerHour)} × ${minutes}min / 60",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = if (task.neutral) "0 pts" else "+${DateUtils.formatPoints(previewPoints)} pts",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = catColor,
                    )
                }
            }

            // Date selector: Hoy, Ayer, Otro día (full calendar past & future)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedDateKey == today,
                    onClick = { selectedDateKey = today },
                    label = { Text("Hoy") },
                )
                FilterChip(
                    selected = selectedDateKey == yesterday,
                    onClick = { selectedDateKey = yesterday },
                    label = { Text("Ayer") },
                )
                FilterChip(
                    selected = isCustomDate,
                    onClick = { showDatePicker = true },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = {
                        Text(if (isCustomDate) DateUtils.displayShortDate(selectedDateKey) else "Otro día")
                    },
                    modifier = Modifier.testTag("log_pick_other_date_chip"),
                )
            }

            if (members.isNotEmpty()) {
                Text("¿Quién la ha hecho?", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(members, key = { it.uid }) { member ->
                        FilterChip(
                            selected = selectedMemberUid == member.uid,
                            onClick = { selectedMemberUid = member.uid },
                            leadingIcon = {
                                MemberAvatar(
                                    initial = member.photoInitial,
                                    colorHex = member.colorHex,
                                    size = 20.dp,
                                )
                            },
                            label = { Text(member.name) },
                            modifier = Modifier.testTag("log_member_${member.uid}"),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Nota opcional") },
                placeholder = { Text("Ej. también limpié el horno") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            val isThisTimerActive = showTimerControls && runningTimer?.task?.id == task.id
            val isOtherTimerActive = showTimerControls && runningTimer != null && !isThisTimerActive

            if (isThisTimerActive && runningTimer != null) {
                RunningTimerCard(
                    timer = runningTimer,
                    onPause = onPauseTimer,
                    onResume = onResumeTimer,
                    onStop = { onStopTimer(note.takeIf { it.isNotBlank() }) },
                    onCancel = onCancelTimer,
                )
                Text(
                    text = "Puedes pausar, reanudar o guardar el tiempo desde aquí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (isOtherTimerActive && runningTimer != null) {
                    Text(
                        text = "Ya hay un cronómetro activo para «${runningTimer.task.name}». Páusalo o guárdalo para iniciar otro.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (showTimerControls) {
                        OutlinedButton(
                            onClick = onStartTimer,
                            enabled = !isOtherTimerActive,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("sheet_start_timer_button"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cronómetro")
                        }
                    }
                    Button(
                        onClick = {
                            onConfirm(
                                selectedDateKey,
                                minutes,
                                note.takeIf { it.isNotBlank() },
                                selectedMemberUid.ifBlank { initialMemberUid },
                            )
                        },
                        modifier = Modifier
                            .weight(if (showTimerControls) 1.3f else 1f)
                            .height(50.dp)
                            .testTag("confirm_log_task_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Outlined.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(confirmLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun EditTaskDialog(
    existing: HouseholdTask?,
    categoryColors: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (String, TaskCategory, String, Double) -> Unit,
    onArchive: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.categoryEnum() ?: TaskCategory.LIMPIEZA) }
    var pointsText by remember { mutableStateOf(if (existing != null) existing.pointsPerHour.toString() else "1.5") }

    val defaultIconForCategory = remember(category) {
        when (category) {
            TaskCategory.COCINA -> "restaurant"
            TaskCategory.LIMPIEZA -> "cleaning"
            TaskCategory.ROPA -> "local_laundry"
            TaskCategory.COMPRAS_GESTION -> "shopping_cart"
            TaskCategory.CARGA_MENTAL -> "psychology"
            TaskCategory.CUIDADO_FAMILIAR -> "family"
            TaskCategory.HOGAR_MASCOTAS -> "home"
            TaskCategory.NEUTRA_AUTOCUIDADO -> "self_improvement"
        }
    }

    val neutralColor = categoryColor(TaskCategory.NEUTRA_AUTOCUIDADO.name, categoryColors)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nueva tarea o actividad" else "Editar actividad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Nombre") },
                    placeholder = { Text("Ej. Limpiar terraza o Yoga") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Categoría", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskCategory.entries) { cat ->
                        val dotColor = categoryColor(cat.name, categoryColors)
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (cat.neutralCategory) pointsText = "0"
                                else if (pointsText == "0" || pointsText == "0.0") pointsText = "1.5"
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                            },
                            label = { Text(cat.label) },
                        )
                    }
                }
                if (category.neutralCategory) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = neutralColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "Las actividades neutras (deporte, fisio, psicólogo, médico…) valen 0 pts y no alteran el ranking de carga.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neutralColor,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = pointsText,
                        onValueChange = { pointsText = it.replace(',', '.') },
                        label = { Text("Puntos por hora (ej. 2.0)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pts = if (category.neutralCategory) 0.0 else (pointsText.toDoubleOrNull() ?: 1.0).coerceIn(0.0, 20.0)
                    onSave(name, category, existing?.iconName ?: defaultIconForCategory, pts)
                },
                enabled = name.isNotBlank(),
            ) { Text("Guardar") }
        },
        dismissButton = {
            Row {
                if (onArchive != null) {
                    TextButton(onClick = onArchive) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}
