package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.HouseholdTask
import com.example.data.RedemptionStatus
import com.example.data.SuggestionStatus
import com.example.domain.AlertSeverity
import com.example.domain.PeriodBalanceSnapshot
import com.example.ui.components.BalanceSplitBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.mapEquilibraIcon
import com.example.ui.theme.BalanceGood
import com.example.ui.theme.BalanceWarning
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.WORK_COLOR_KEY
import com.example.util.DateUtils
import com.example.viewmodel.ActiveHouseholdData
import com.example.viewmodel.RunningTimerState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun HomeScreen(
    data: ActiveHouseholdData,
    currentUserId: String,
    weekSnapshot: PeriodBalanceSnapshot?,
    showVacationPrompt: Boolean,
    runningTimer: RunningTimerState?,
    themeMode: ThemeMode,
    isDarkActive: Boolean,
    onToggleThemeQuick: () -> Unit,
    onDismissVacationPrompt: () -> Unit,
    onOpenVacationEditor: () -> Unit,
    onQuickLogTask: (HouseholdTask) -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onStopTimer: () -> Unit,
    onCancelTimer: () -> Unit,
    onOpenFavors: () -> Unit,
    onOpenRanking: () -> Unit,
    onOpenPendingTasks: () -> Unit = {},
    onRespondSuggestion: (String, SuggestionStatus) -> Unit,
    onUpdateRedemption: (String, RedemptionStatus) -> Unit,
) {
    val mySummary = weekSnapshot?.summaries?.firstOrNull { it.member.uid == currentUserId }
    val pendingSuggestions = data.suggestions.filter {
        it.statusEnum() == SuggestionStatus.PENDIENTE && it.toUid == currentUserId
    }
    val pendingFavors = data.favorRedemptions.filter {
        it.statusEnum() == RedemptionStatus.PENDIENTE && it.providerUid == currentUserId
    }
    val recentDistinctTasks = remember(data.logs, data.tasks) {
        val byId = data.tasks.filter { !it.archived }.associateBy { it.id }
        data.logs.mapNotNull { byId[it.taskId] }.distinctBy { it.id }.take(6)
    }
    val quickTasks = if (recentDistinctTasks.isNotEmpty()) recentDistinctTasks else data.tasks.filter { !it.archived }.take(6)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header greeting
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = data.household.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Hola, ${data.household.memberName(currentUserId)}",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = DateUtils.displayFullDate(DateUtils.todayKey()),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onToggleThemeQuick,
                    modifier = Modifier.testTag("quick_theme_toggle"),
                ) {
                    Icon(
                        imageVector = if (isDarkActive) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                        contentDescription = if (isDarkActive) "Cambiar a modo día" else "Cambiar a modo noche",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Active stopwatch banner
        if (runningTimer != null) {
            item {
                RunningTimerCard(
                    timer = runningTimer,
                    onPause = onPauseTimer,
                    onResume = onResumeTimer,
                    onStop = onStopTimer,
                    onCancel = onCancelTimer,
                )
            }
        }

        // Weekly Vacation & Holiday Check-in Prompt
        if (showVacationPrompt) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weekly_vacation_prompt"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.BeachAccess,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "¿Hay vacaciones o festivos esta semana u otra?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Añade o quita días de cualquier semana para que el cálculo de horas laborales sea exacto.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenVacationEditor,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("open_vacation_editor_button"),
                            ) {
                                Text("Añadir / quitar días")
                            }
                            TextButton(
                                onClick = onDismissVacationPrompt,
                                modifier = Modifier.testTag("dismiss_vacation_prompt_button"),
                            ) {
                                Text("Sin cambios")
                            }
                        }
                    }
                }
            }
        }

        // Hero Balance Card + Family Points Balance
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenRanking),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Equilibrio semanal",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        val balanced = weekSnapshot?.fairnessBalanced ?: true
                        StatusPill(
                            text = weekSnapshot?.fairnessLabel ?: "Cargando",
                            containerColor = if (balanced) BalanceGood.copy(alpha = 0.14f) else BalanceWarning.copy(alpha = 0.16f),
                            contentColor = if (balanced) BalanceGood else BalanceWarning,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    BalanceSplitBar(summaries = weekSnapshot?.summaries.orEmpty())
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MiniStatTile(
                            modifier = Modifier.weight(1f),
                            label = "Tu hogar (sem)",
                            value = "${DateUtils.formatHours(mySummary?.householdHours ?: 0.0)} · ${DateUtils.formatPoints(mySummary?.householdPoints ?: 0.0)}p",
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        val workColor = data.household.colorForKey(WORK_COLOR_KEY)
                        MiniStatTile(
                            modifier = Modifier.weight(1f),
                            label = "Tu trabajo (sem)",
                            value = DateUtils.formatHours(mySummary?.workHours ?: 0.0),
                            color = workColor.copy(alpha = 0.16f),
                            contentColor = workColor,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MiniStatTile(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenFavors),
                            label = "Tus Family Points",
                            value = "${DateUtils.formatPoints(mySummary?.familyPointsAvailable ?: 0.0)} pts",
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            icon = Icons.Outlined.CardGiftcard,
                        )
                        val selfCareColor = data.household.colorForKey("NEUTRA_AUTOCUIDADO")
                        MiniStatTile(
                            modifier = Modifier.weight(1f),
                            label = "Autocuidado (neutra)",
                            value = DateUtils.formatHours(mySummary?.neutralHours ?: 0.0),
                            color = selfCareColor.copy(alpha = 0.16f),
                            contentColor = selfCareColor,
                            icon = Icons.Outlined.SelfImprovement,
                        )
                    }
                }
            }
        }

        // Pending Extraordinary Tasks summary card
        if (data.extraordinaryTasks.isNotEmpty()) {
            item {
                val pending = data.extraordinaryTasks
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenPendingTasks)
                        .testTag("home_pending_extra_card"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.PendingActions,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Tareas extraordinarias pendientes (${pending.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            Text(
                                text = "Ver",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        pending.take(2).forEach { extra ->
                            val dotColor = data.household.colorForKey(extra.category)
                            val assignee = extra.assignedMemberUid?.let { data.household.memberName(it) } ?: "Sin asignar"
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                )
                                Text(
                                    text = "${extra.title} · $assignee · Prev. ${DateUtils.formatMinutes(extra.estimatedMinutes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pending Favor Vouchers addressed to me
        items(pendingFavors, key = { "fav_${it.id}" }) { voucher ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Vale de favor pendiente",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${data.household.memberName(voucher.requesterUid)} pidió: ${voucher.rewardName}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    voucher.note?.takeIf { it.isNotBlank() }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateRedemption(voucher.id, RedemptionStatus.ACEPTADO) },
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("Aceptar") }
                        OutlinedButton(
                            onClick = { onUpdateRedemption(voucher.id, RedemptionStatus.CANCELADO) },
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("Cancelar") }
                    }
                }
            }
        }

        // Pending Delegation Suggestions addressed to me
        items(pendingSuggestions, key = { "sug_${it.id}" }) { sug ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Propuesta amistosa de relevo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${data.household.memberName(sug.fromUid)} sugiere: ${sug.taskName}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = sug.reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onRespondSuggestion(sug.id, SuggestionStatus.ACEPTADA) },
                            shape = RoundedCornerShape(10.dp),
                        ) { Text("¡Me encargo!") }
                        TextButton(
                            onClick = { onRespondSuggestion(sug.id, SuggestionStatus.DESCARTADA) },
                        ) { Text("Ahora no") }
                    }
                }
            }
        }

        // Quick repeat / log carousel
        if (quickTasks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (recentDistinctTasks.isNotEmpty()) "Repetir rápido" else "Acceso rápido",
                    trailing = {
                        Icon(
                            Icons.Outlined.Replay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(quickTasks, key = { it.id }) { task ->
                        val catColor = data.household.colorForKey(task.category)
                        Surface(
                            modifier = Modifier
                                .width(142.dp)
                                .clickable { onQuickLogTask(task) },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 1.dp,
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(catColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = mapEquilibraIcon(task.iconName),
                                        contentDescription = null,
                                        tint = catColor,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = task.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (task.neutral) "Neutra · 0 pts"
                                    else "${DateUtils.formatPoints(task.pointsPerHour)} pts/h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = catColor,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top automatic insight
        weekSnapshot?.alerts?.firstOrNull()?.let { alert ->
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenRanking),
                    shape = MaterialTheme.shapes.large,
                    color = when (alert.severity) {
                        AlertSeverity.BALANCED -> BalanceGood.copy(alpha = 0.12f)
                        AlertSeverity.WARNING -> BalanceWarning.copy(alpha = 0.14f)
                        AlertSeverity.INFO -> MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = if (alert.severity == AlertSeverity.BALANCED) Icons.Outlined.CheckCircle else Icons.Outlined.TipsAndUpdates,
                            contentDescription = null,
                            tint = when (alert.severity) {
                                AlertSeverity.BALANCED -> BalanceGood
                                AlertSeverity.WARNING -> BalanceWarning
                                AlertSeverity.INFO -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(2.dp))
                            Text(alert.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    color: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.65f),
        contentColor = contentColor,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun RunningTimerCard(
    timer: RunningTimerState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var elapsedSec by remember(timer.task.id, timer.accumulatedMillis, timer.lastStartedAtMillis) {
        mutableLongStateOf((timer.elapsedMillis() / 1000L).coerceAtLeast(0L))
    }
    LaunchedEffect(timer.task.id, timer.accumulatedMillis, timer.lastStartedAtMillis) {
        if (!timer.paused) {
            while (true) {
                elapsedSec = (timer.elapsedMillis() / 1000L).coerceAtLeast(0L)
                delay(500L)
            }
        } else {
            elapsedSec = (timer.elapsedMillis() / 1000L).coerceAtLeast(0L)
        }
    }
    val mm = elapsedSec / 60L
    val ss = elapsedSec % 60L

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("running_timer_card"),
        shape = RoundedCornerShape(20.dp),
        color = if (timer.paused) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primary,
        contentColor = if (timer.paused) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (timer.paused) Modifier
                    else Modifier.background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            )
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (timer.paused) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(timer.task.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = String.format(
                            Locale.getDefault(),
                            "%02d:%02d · %s",
                            mm,
                            ss,
                            if (timer.paused) "En pausa" else "En curso",
                        ),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                IconButton(onClick = onCancel, modifier = Modifier.testTag("timer_cancel_button")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Cancelar cronómetro")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val outlineTint = if (timer.paused) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onPrimary
                OutlinedButton(
                    onClick = if (timer.paused) onResume else onPause,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("timer_pause_resume_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, outlineTint.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = outlineTint,
                    ),
                ) {
                    Icon(
                        imageVector = if (timer.paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (timer.paused) "Reanudar" else "Pausar")
                }
                Button(
                    onClick = onStop,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("timer_save_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timer.paused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (timer.paused) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Guardar")
                }
            }
        }
    }
}
