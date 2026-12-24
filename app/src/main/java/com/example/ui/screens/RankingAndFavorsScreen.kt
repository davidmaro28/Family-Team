package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FavorCategory
import com.example.data.FavorRedemption
import com.example.data.FavorReward
import com.example.data.RedemptionStatus
import com.example.data.TaskCategory
import com.example.domain.AlertSeverity
import com.example.domain.BalanceCalculator
import com.example.domain.MemberLoadSummary
import com.example.domain.PeriodBalanceSnapshot
import com.example.domain.RankingPeriod
import com.example.ui.theme.categoryColor
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.BalanceSplitBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.mapEquilibraIcon
import com.example.ui.theme.BalanceGood
import com.example.ui.theme.BalanceWarning
import com.example.ui.theme.WORK_COLOR_KEY
import com.example.ui.theme.parseHexColor
import com.example.util.DateUtils
import com.example.viewmodel.ActiveHouseholdData
import com.example.viewmodel.AiCoachUiState
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToLong

@Composable
fun RankingAndFavorsScreen(
    data: ActiveHouseholdData,
    currentUserId: String,
    initialSubTab: Int,
    onConsumeInitialSubTab: () -> Unit,
    period: RankingPeriod,
    anchorDateKey: String,
    snapshot: PeriodBalanceSnapshot?,
    aiState: AiCoachUiState,
    onSelectPeriod: (RankingPeriod) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onRequestAiAnalysis: () -> Unit,
    onSendSuggestion: (String, String, String) -> Unit,
    onSaveFavor: (String?, String, FavorCategory, Double, String) -> Unit,
    onRedeemFavor: (FavorReward, String, String?) -> Unit,
    onUpdateRedemption: (String, RedemptionStatus) -> Unit,
) {
    var subTab by remember { mutableIntStateOf(initialSubTab) }
    LaunchedEffect(initialSubTab) {
        if (initialSubTab != 0) {
            subTab = initialSubTab
            onConsumeInitialSubTab()
        }
    }

    var householdOnly by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<TaskCategory?>(null) }
    var favorToEdit by remember { mutableStateOf<FavorReward?>(null) }
    var showCreateFavor by remember { mutableStateOf(false) }
    var favorToRedeem by remember { mutableStateOf<FavorReward?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text("Ranking y favores", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(10.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = subTab == 0,
                    onClick = { subTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                    modifier = Modifier.testTag("ranking_tab_balance"),
                ) { Text("Balance y ranking") }
                SegmentedButton(
                    selected = subTab == 1,
                    onClick = { subTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                    modifier = Modifier.testTag("ranking_tab_favors"),
                ) { Text("Favores (FP)") }
            }
        }

        if (subTab == 0) {
            BalanceTabContent(
                data = data,
                currentUserId = currentUserId,
                period = period,
                anchorDateKey = anchorDateKey,
                snapshot = snapshot,
                householdOnly = householdOnly,
                selectedCategory = selectedCategory,
                aiState = aiState,
                onSelectPeriod = onSelectPeriod,
                onShiftPeriod = onShiftPeriod,
                onToggleHouseholdOnly = { only ->
                    householdOnly = only
                    if (!only) selectedCategory = null
                },
                onSelectCategory = { cat -> selectedCategory = cat },
                onRequestAiAnalysis = onRequestAiAnalysis,
                onSendSuggestion = onSendSuggestion,
            )
        } else {
            FavorsTabContent(
                data = data,
                currentUserId = currentUserId,
                snapshot = snapshot,
                onCreateFavor = { showCreateFavor = true },
                onEditFavor = { favorToEdit = it },
                onRedeemFavor = { favorToRedeem = it },
                onUpdateRedemption = onUpdateRedemption,
            )
        }
    }

    if (showCreateFavor) {
        EditFavorDialog(
            existing = null,
            onDismiss = { showCreateFavor = false },
            onSave = { name, cat, cost, icon ->
                onSaveFavor(null, name, cat, cost, icon)
                showCreateFavor = false
            },
        )
    }

    favorToEdit?.let { f ->
        EditFavorDialog(
            existing = f,
            onDismiss = { favorToEdit = null },
            onSave = { name, cat, cost, icon ->
                onSaveFavor(f.id, name, cat, cost, icon)
                favorToEdit = null
            },
        )
    }

    favorToRedeem?.let { reward ->
        val otherAdults = data.household.profileList().filter { it.uid != currentUserId }
        val defaultProvider = otherAdults.firstOrNull()?.uid ?: currentUserId
        RedeemFavorDialog(
            reward = reward,
            providerName = data.household.memberName(defaultProvider),
            availablePoints = snapshot?.summaries?.firstOrNull { it.member.uid == currentUserId }?.familyPointsAvailable ?: 0.0,
            onDismiss = { favorToRedeem = null },
            onConfirm = { note ->
                onRedeemFavor(reward, defaultProvider, note)
                favorToRedeem = null
            },
        )
    }
}

@Composable
private fun BalanceTabContent(
    data: ActiveHouseholdData,
    currentUserId: String,
    period: RankingPeriod,
    anchorDateKey: String,
    snapshot: PeriodBalanceSnapshot?,
    householdOnly: Boolean,
    selectedCategory: TaskCategory?,
    aiState: AiCoachUiState,
    onSelectPeriod: (RankingPeriod) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onToggleHouseholdOnly: (Boolean) -> Unit,
    onSelectCategory: (TaskCategory?) -> Unit,
    onRequestAiAnalysis: () -> Unit,
    onSendSuggestion: (String, String, String) -> Unit,
) {
    val workColor = data.household.colorForKey(WORK_COLOR_KEY)
    val neutralColor = data.household.colorForKey(TaskCategory.NEUTRA_AUTOCUIDADO.name)
    val choreCategories = remember { TaskCategory.entries.filter { !it.neutralCategory } }

    val periodRangeLabel = remember(period, anchorDateKey, snapshot) {
        when (period) {
            RankingPeriod.DIARIO -> DateUtils.displayFullDate(anchorDateKey)
            RankingPeriod.SEMANAL -> {
                val keys = snapshot?.dateKeys.orEmpty()
                if (keys.size >= 7) "${DateUtils.displayShortDate(keys.first())} – ${DateUtils.displayShortDate(keys.last())}"
                else "Esta semana"
            }
            RankingPeriod.MENSUAL -> DateUtils.displayMonthTitle(anchorDateKey)
        }
    }

    val dateKeySet = remember(snapshot?.dateKeys) { snapshot?.dateKeys.orEmpty().toSet() }
    val periodChoreLogs = remember(data.logs, dateKeySet) {
        data.logs.filter { !it.neutral && it.dateKey in dateKeySet }
    }

    val filteredBundle = remember(snapshot, householdOnly, selectedCategory, periodChoreLogs) {
        val baseSummaries = snapshot?.summaries.orEmpty()
        if (!householdOnly) {
            Triple(baseSummaries, snapshot?.maxDayHoursOverall ?: 1.0, (snapshot?.fairnessLabel ?: "—") to (snapshot?.fairnessBalanced ?: true))
        } else {
            val matchingLogs = if (selectedCategory == null) periodChoreLogs
            else periodChoreLogs.filter { it.categoryEnum() == selectedCategory }

            val rawList = baseSummaries.map { base ->
                val memberLogs = matchingLogs.filter { it.memberUid == base.member.uid }
                val hours = memberLogs.sumOf { it.minutes } / 60.0
                val pts = memberLogs.sumOf { it.pointsAwarded }
                val dayTotals = mutableMapOf<Int, Double>()
                for (d in 1..7) dayTotals[d] = 0.0
                for (log in memberLogs) {
                    val iso = log.dayOfWeek.coerceIn(1, 7)
                    dayTotals[iso] = (dayTotals[iso] ?: 0.0) + (log.minutes / 60.0)
                }
                val peak = dayTotals.entries.maxByOrNull { it.value }
                base.copy(
                    householdHours = hours,
                    householdPoints = pts,
                    dayOfWeekTotals = dayTotals,
                    peakDayOfWeek = peak?.takeIf { it.value > 0.0 }?.key,
                    peakDayHours = peak?.value ?: 0.0,
                )
            }
            val totalHome = rawList.sumOf { it.householdHours }
            val count = max(1, rawList.size)
            val computed = rawList.map { s ->
                val share = if (totalHome > 0.0) (s.householdHours / totalHome) * 100.0 else (100.0 / count)
                s.copy(householdSharePercent = share)
            }.sortedByDescending { it.householdHours }

            val maxDay = computed.flatMap { it.dayOfWeekTotals.values }.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
            val fairness = when {
                computed.size < 2 -> "Solo 1 adulto en el hogar" to true
                totalHome <= 0.0 -> "Sin registros aún" to true
                else -> {
                    val gap = abs(computed.first().householdSharePercent - computed.last().householdSharePercent)
                    when {
                        gap <= 10.0 -> "Equilibrado (${computed.first().householdSharePercent.roundToLong()}% / ${computed.last().householdSharePercent.roundToLong()}%)" to true
                        gap <= 20.0 -> "Desequilibrio leve (+${gap.roundToLong()}%)" to false
                        else -> "Sobrecarga detectada (+${gap.roundToLong()}%)" to false
                    }
                }
            }
            Triple(computed, maxDay, fairness)
        }
    }
    val displayedSummaries = filteredBundle.first
    val displayedMaxDayHours = filteredBundle.second
    val displayedFairnessLabel = filteredBundle.third.first
    val displayedFairnessBalanced = filteredBundle.third.second

    val dateKeys = snapshot?.dateKeys.orEmpty()
    val schedulesByUid = remember(data.schedules) { data.schedules.associateBy { it.memberUid } }

    // Per-member, per-day stacked segments (Trabajo + active task categories)
    val chartBreakdown = remember(
        displayedSummaries,
        householdOnly,
        selectedCategory,
        periodChoreLogs,
        dateKeys,
        schedulesByUid,
        data.vacationDays,
    ) {
        val visibleCategories = if (householdOnly && selectedCategory != null) {
            listOf(selectedCategory)
        } else {
            choreCategories
        }
        val activeKeys = linkedMapOf<String, String>()
        val byMemberDay = mutableMapOf<String, Map<Int, List<ChartSegment>>>()
        val byMemberTotal = mutableMapOf<String, List<ChartSegment>>()

        for (summary in displayedSummaries) {
            val uid = summary.member.uid
            val memberLogs = periodChoreLogs.filter { it.memberUid == uid }
            val dayMap = mutableMapOf<Int, List<ChartSegment>>()
            val totalMap = linkedMapOf<String, Pair<String, Double>>()

            for (day in 1..7) {
                val segments = mutableListOf<ChartSegment>()
                if (!householdOnly) {
                    val workHours = dateKeys
                        .filter { DateUtils.isoDayOfWeek(it) == day }
                        .sumOf { dk ->
                            BalanceCalculator.expectedWorkHoursForDate(uid, dk, schedulesByUid, data.vacationDays)
                        }
                    if (workHours > 0.0) {
                        segments.add(ChartSegment(WORK_COLOR_KEY, "Trabajo", workHours))
                        activeKeys[WORK_COLOR_KEY] = "Trabajo"
                        totalMap[WORK_COLOR_KEY] = "Trabajo" to ((totalMap[WORK_COLOR_KEY]?.second ?: 0.0) + workHours)
                    }
                }
                for (cat in visibleCategories) {
                    val catHours = memberLogs
                        .filter { it.dayOfWeek.coerceIn(1, 7) == day && it.categoryEnum() == cat }
                        .sumOf { it.minutes } / 60.0
                    if (catHours > 0.0) {
                        segments.add(ChartSegment(cat.name, cat.label, catHours))
                        activeKeys[cat.name] = cat.label
                        totalMap[cat.name] = cat.label to ((totalMap[cat.name]?.second ?: 0.0) + catHours)
                    }
                }
                dayMap[day] = segments
            }
            byMemberDay[uid] = dayMap
            byMemberTotal[uid] = totalMap.entries.map { (k, pair) -> ChartSegment(k, pair.first, pair.second) }
        }

        val orderedLegend = mutableListOf<Pair<String, String>>()
        if (!householdOnly && activeKeys.containsKey(WORK_COLOR_KEY)) {
            orderedLegend.add(WORK_COLOR_KEY to "Trabajo")
        }
        visibleCategories.forEach { cat ->
            if (activeKeys.containsKey(cat.name)) {
                orderedLegend.add(cat.name to cat.label)
            }
        }
        Triple(byMemberDay, byMemberTotal, orderedLegend)
    }
    val segmentsByMemberDay = chartBreakdown.first
    val segmentsByMemberTotal = chartBreakdown.second
    val chartLegendItems = chartBreakdown.third

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Period switcher + date nav
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    RankingPeriod.entries.forEachIndexed { idx, p ->
                        SegmentedButton(
                            selected = period == p,
                            onClick = { onSelectPeriod(p) },
                            shape = SegmentedButtonDefaults.itemShape(idx, RankingPeriod.entries.size),
                        ) { Text(p.label) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { onShiftPeriod(-1) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Anterior")
                    }
                    Text(periodRangeLabel, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { onShiftPeriod(1) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Siguiente")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !householdOnly,
                        onClick = { onToggleHouseholdOnly(false) },
                        label = { Text("Carga total (Trabajo + Hogar)") },
                        modifier = Modifier.testTag("ranking_mode_total"),
                    )
                    FilterChip(
                        selected = householdOnly,
                        onClick = { onToggleHouseholdOnly(true) },
                        label = { Text("Solo hogar") },
                        modifier = Modifier.testTag("ranking_mode_home"),
                    )
                }
                if (householdOnly) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { onSelectCategory(null) },
                                label = { Text("Todas") },
                                modifier = Modifier.testTag("ranking_cat_all"),
                            )
                        }
                        items(choreCategories, key = { it.name }) { cat ->
                            val catColor = data.household.colorForKey(cat.name)
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = {
                                    onSelectCategory(if (selectedCategory == cat) null else cat)
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(catColor)
                                    )
                                },
                                label = { Text(cat.label) },
                                modifier = Modifier.testTag("ranking_cat_${cat.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        }

        // Main Split + Member Cards
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (householdOnly && selectedCategory != null) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(data.household.colorForKey(selectedCategory.name))
                                )
                            }
                            Text(
                                text = when {
                                    !householdOnly -> "Equilibrio global"
                                    selectedCategory == null -> "Reparto de tareas"
                                    else -> "Reparto · ${selectedCategory.label}"
                                },
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = displayedFairnessLabel,
                            containerColor = if (displayedFairnessBalanced) BalanceGood.copy(alpha = 0.14f) else BalanceWarning.copy(alpha = 0.16f),
                            contentColor = if (displayedFairnessBalanced) BalanceGood else BalanceWarning,
                        )
                    }
                    if (!householdOnly) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(workColor)
                            )
                            Text(
                                text = "Trabajo remunerado",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    BalanceSplitBar(
                        summaries = displayedSummaries,
                        useHouseholdOnly = householdOnly,
                    )
                    Spacer(Modifier.height(14.dp))
                    displayedSummaries.forEachIndexed { index, s ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = parseHexColor(s.member.colorHex),
                                )
                                Spacer(Modifier.width(10.dp))
                                MemberAvatar(s.member.photoInitial, s.member.colorHex, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.member.name, style = MaterialTheme.typography.titleMedium)
                                    if (householdOnly) {
                                        Text(
                                            text = "${DateUtils.formatHours(s.householdHours)} (${DateUtils.formatPoints(s.householdPoints)} pts) · ${s.householdSharePercent.roundToLong()}% del total",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        Text(
                                            text = buildAnnotatedString {
                                                append("Hogar: ${DateUtils.formatHours(s.householdHours)} (${DateUtils.formatPoints(s.householdPoints)} pts) · ")
                                                withStyle(SpanStyle(color = workColor, fontWeight = FontWeight.SemiBold)) {
                                                    append("Trabajo: ${DateUtils.formatHours(s.workHours)}")
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    s.peakDayOfWeek?.let { day ->
                                        Text(
                                            text = "Día pico: ${DateUtils.dayFullLabel(day)} (${DateUtils.formatHours(s.peakDayHours)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (householdOnly && selectedCategory != null) {
                                                data.household.colorForKey(selectedCategory.name)
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                        )
                                    }
                                    val memberSegments = segmentsByMemberTotal[s.member.uid].orEmpty()
                                    if (memberSegments.isNotEmpty()) {
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
                                            memberSegments.forEach { seg ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(seg.hours.toFloat())
                                                        .fillMaxHeight()
                                                        .background(categoryColor(seg.key, data.household.categoryColors))
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = DateUtils.formatHours(if (householdOnly) s.householdHours else s.totalLoadHours),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Breakdown Card (only in Solo hogar mode)
        if (householdOnly) {
            item {
                CategoryBreakdownCard(
                    data = data,
                    members = snapshot?.summaries.orEmpty(),
                    periodChoreLogs = periodChoreLogs,
                    categories = choreCategories,
                    selectedCategory = selectedCategory,
                    onSelectCategory = onSelectCategory,
                )
            }
        }

        // Day-of-week stacked bar chart (Mon–Sun)
        item {
            DayOfWeekChartCard(
                summaries = displayedSummaries,
                maxHours = displayedMaxDayHours,
                categoryColors = data.household.categoryColors,
                segmentsByMemberDay = segmentsByMemberDay,
                legendItems = chartLegendItems,
                subtitle = when {
                    !householdOnly -> "Trabajo y tareas del hogar por color (Lunes a Domingo)"
                    selectedCategory == null -> "Tareas del hogar diferenciadas por tipo (Lunes a Domingo)"
                    else -> "${selectedCategory.label} (Lunes a Domingo)"
                },
                accentColor = if (householdOnly && selectedCategory != null) {
                    data.household.colorForKey(selectedCategory.name)
                } else null,
            )
        }

        // Separate Neutral / Self-Care visibility card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = neutralColor.copy(alpha = 0.14f),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.SelfImprovement, contentDescription = null, tint = neutralColor)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Tiempo personal y salud (Neutras)",
                            style = MaterialTheme.typography.titleMedium,
                            color = neutralColor,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Deporte, fisio, psicólogo, médico… No suman puntos ni alteran la carga, pero muestran si ambos tenéis espacio para cuidaros.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        snapshot?.summaries?.forEach { s ->
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(s.member.name, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        DateUtils.formatHours(s.neutralHours),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = neutralColor,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Local automatic alerts
        item {
            SectionHeader("Sugerencias automáticas")
        }
        items(snapshot?.alerts.orEmpty(), key = { it.id }) { alert ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = when (alert.severity) {
                    AlertSeverity.BALANCED -> BalanceGood.copy(alpha = 0.12f)
                    AlertSeverity.WARNING -> BalanceWarning.copy(alpha = 0.14f)
                    AlertSeverity.INFO -> MaterialTheme.colorScheme.surfaceContainerLow
                },
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (alert.severity == AlertSeverity.BALANCED) Icons.Outlined.CheckCircle else Icons.Outlined.TipsAndUpdates,
                            contentDescription = null,
                            tint = when (alert.severity) {
                                AlertSeverity.BALANCED -> BalanceGood
                                AlertSeverity.WARNING -> BalanceWarning
                                AlertSeverity.INFO -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(alert.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(alert.message, style = MaterialTheme.typography.bodySmall)
                    if (alert.suggestedTaskName != null && alert.toUid != null && alert.toUid != currentUserId) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onSendSuggestion(alert.suggestedTaskName, alert.toUid, alert.message) },
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Enviar propuesta a ${data.household.memberName(alert.toUid)}")
                        }
                    }
                }
            }
        }

        // AI Weekly Coach card (Firebase AI Logic)
        item {
            AiCoachCard(
                aiState = aiState,
                neutralColor = neutralColor,
                onAnalyze = onRequestAiAnalysis,
            )
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun CategoryBreakdownCard(
    data: ActiveHouseholdData,
    members: List<MemberLoadSummary>,
    periodChoreLogs: List<com.example.data.TaskLog>,
    categories: List<TaskCategory>,
    selectedCategory: TaskCategory?,
    onSelectCategory: (TaskCategory?) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Desglose por tipo de tarea", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Toca una categoría para filtrar el ranking y el gráfico diario.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(2.dp))
            categories.forEach { cat ->
                val catColor = data.household.colorForKey(cat.name)
                val catLogs = periodChoreLogs.filter { it.categoryEnum() == cat }
                val totalMinutes = catLogs.sumOf { it.minutes }
                val totalHours = totalMinutes / 60.0
                val isSelected = selectedCategory == cat

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .then(
                            if (isSelected) Modifier.border(1.5.dp, catColor, MaterialTheme.shapes.medium)
                            else Modifier
                        )
                        .clickable { onSelectCategory(if (isSelected) null else cat) }
                        .testTag("breakdown_cat_${cat.name.lowercase()}"),
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) catColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(catColor)
                                )
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                            Text(
                                text = DateUtils.formatHours(totalHours),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (totalMinutes > 0) catColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (totalMinutes > 0 && members.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            ) {
                                members.forEach { m ->
                                    val memberMins = catLogs.filter { it.memberUid == m.member.uid }.sumOf { it.minutes }
                                    if (memberMins > 0) {
                                        Box(
                                            modifier = Modifier
                                                .weight(memberMins.toFloat())
                                                .fillMaxHeight()
                                                .background(parseHexColor(m.member.colorHex))
                                        )
                                    }
                                }
                            }
                            val shareText = members.joinToString(" · ") { m ->
                                val memberHours = catLogs.filter { it.memberUid == m.member.uid }.sumOf { it.minutes } / 60.0
                                "${m.member.name}: ${DateUtils.formatHours(memberHours)}"
                            }
                            Text(
                                text = shareText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class ChartSegment(
    val key: String,
    val label: String,
    val hours: Double,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayOfWeekChartCard(
    summaries: List<MemberLoadSummary>,
    maxHours: Double,
    categoryColors: Map<String, String>,
    segmentsByMemberDay: Map<String, Map<Int, List<ChartSegment>>>,
    legendItems: List<Pair<String, String>>,
    subtitle: String,
    accentColor: Color? = null,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (accentColor != null) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                }
                Text("Carga por día de la semana", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            val barWidth = when {
                summaries.size > 3 -> 7.dp
                summaries.size > 2 -> 9.dp
                else -> 14.dp
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (summaries.size > 1) 154.dp else 132.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom,
            ) {
                for (day in 1..7) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier
                                .height(104.dp)
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            summaries.forEach { s ->
                                val segments = segmentsByMemberDay[s.member.uid]?.get(day).orEmpty()
                                val totalH = segments.sumOf { it.hours }
                                val frac = (totalH / maxHours).toFloat().coerceIn(0.05f, 1f)
                                if (totalH > 0.0) {
                                    // Render top-to-bottom reversed so Trabajo sits cleanly at the base
                                    Column(
                                        modifier = Modifier
                                            .width(barWidth)
                                            .fillMaxHeight(frac)
                                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)),
                                        verticalArrangement = Arrangement.spacedBy(0.5.dp),
                                    ) {
                                        segments.asReversed().forEach { seg ->
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .weight(seg.hours.toFloat())
                                                    .background(categoryColor(seg.key, categoryColors))
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .width(barWidth)
                                            .fillMaxHeight(0.03f)
                                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                            .background(MaterialTheme.colorScheme.outlineVariant)
                                    )
                                }
                            }
                        }
                        if (summaries.size > 1) {
                            Spacer(Modifier.height(3.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                summaries.forEach { s ->
                                    Box(
                                        modifier = Modifier.width(barWidth),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = s.member.photoInitial.take(1).uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = parseHexColor(s.member.colorHex),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = DateUtils.dayShortLabel(day),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (legendItems.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    legendItems.forEach { (key, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(categoryColor(key, categoryColors))
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (summaries.size > 1) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    summaries.forEach { s ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = s.member.photoInitial.take(1).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = parseHexColor(s.member.colorHex),
                            )
                            Text(
                                text = "= ${s.member.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiCoachCard(
    aiState: AiCoachUiState,
    neutralColor: Color,
    onAnalyze: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Resumen semanal con IA", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            when (aiState) {
                AiCoachUiState.Idle -> {
                    Text(
                        text = "Obtén un análisis empático con propuestas de delegación, día más cargado, autocuidado y un mini-plan para la próxima semana.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onAnalyze,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("ai_analyze_button"),
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Analizar con IA")
                    }
                }
                AiCoachUiState.Loading -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Analizando el reparto del hogar…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is AiCoachUiState.Error -> {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    OutlinedButton(onClick = onAnalyze, shape = RoundedCornerShape(12.dp)) {
                        Text("Reintentar")
                    }
                }
                is AiCoachUiState.Success -> {
                    val r = aiState.report
                    Text(r.appreciation, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    r.recommendations.forEach { rec ->
                        Text("• $rec", style = MaterialTheme.typography.bodySmall)
                    }
                    if (r.peakDayTip.isNotBlank()) {
                        Text("Día pico: ${r.peakDayTip}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (r.selfCareNote.isNotBlank()) {
                        Text("Autocuidado: ${r.selfCareNote}", style = MaterialTheme.typography.bodySmall, color = neutralColor)
                    }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        Text(
                            text = "Meta próxima semana: ${r.nextWeekGoal}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                    TextButton(onClick = onAnalyze) { Text("Actualizar análisis") }
                }
            }
        }
    }
}

@Composable
private fun FavorsTabContent(
    data: ActiveHouseholdData,
    currentUserId: String,
    snapshot: PeriodBalanceSnapshot?,
    onCreateFavor: () -> Unit,
    onEditFavor: (FavorReward) -> Unit,
    onRedeemFavor: (FavorReward) -> Unit,
    onUpdateRedemption: (String, RedemptionStatus) -> Unit,
) {
    val activeRewards = data.favorRewards.filter { !it.archived }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.img_favors_banner_1798022486697,
                    contentDescription = "Ilustración de vales de cuidado y favores",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        // Family Points wallets
        item {
            Text("Cartera de Family Points", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Saldo canjeable por favores sin alterar el ranking histórico.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                snapshot?.summaries?.forEach { s ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(s.member.name, style = MaterialTheme.typography.labelLarge)
                            Text(
                                "${DateUtils.formatPoints(s.familyPointsAvailable)} pts",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Text(
                                "Ganados: ${DateUtils.formatPoints(s.familyPointsEarnedAllTime)} · Canjeados: ${DateUtils.formatPoints(s.familyPointsSpentAllTime)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Active Vouchers
        if (data.favorRedemptions.isNotEmpty()) {
            item { SectionHeader("Vales y devolución de favores") }
            items(data.favorRedemptions, key = { it.id }) { v ->
                VoucherRow(
                    voucher = v,
                    data = data,
                    currentUserId = currentUserId,
                    onUpdateStatus = { st -> onUpdateRedemption(v.id, st) },
                )
            }
        }

        item {
            SectionHeader(
                title = "Catálogo de favores",
                trailing = {
                    Button(onClick = onCreateFavor, shape = RoundedCornerShape(12.dp)) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Crear")
                    }
                },
            )
        }

        if (activeRewards.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.CardGiftcard,
                    title = "Sin favores aún",
                    subtitle = "Añade días libres, masajes o invitaciones para canjear.",
                )
            }
        } else {
            val myBalance = snapshot?.summaries?.firstOrNull { it.member.uid == currentUserId }?.familyPointsAvailable ?: 0.0
            items(activeRewards, key = { it.id }) { reward ->
                val canAfford = myBalance >= reward.pointsCost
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
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                mapEquilibraIcon(reward.iconName),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(reward.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${reward.categoryEnum().label} · ${DateUtils.formatPoints(reward.pointsCost)} Family Points",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { onEditFavor(reward) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Editar coste del favor")
                        }
                        Button(
                            onClick = { onRedeemFavor(reward) },
                            enabled = canAfford,
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Canjear")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }
}

@Composable
private fun VoucherRow(
    voucher: FavorRedemption,
    data: ActiveHouseholdData,
    currentUserId: String,
    onUpdateStatus: (RedemptionStatus) -> Unit,
) {
    val st = voucher.statusEnum()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(voucher.rewardName, style = MaterialTheme.typography.titleMedium)
                StatusPill(
                    text = st.label,
                    containerColor = when (st) {
                        RedemptionStatus.PENDIENTE -> MaterialTheme.colorScheme.tertiaryContainer
                        RedemptionStatus.ACEPTADO -> MaterialTheme.colorScheme.primaryContainer
                        RedemptionStatus.DISFRUTADO -> BalanceGood.copy(alpha = 0.16f)
                        RedemptionStatus.CANCELADO -> MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = when (st) {
                        RedemptionStatus.PENDIENTE -> MaterialTheme.colorScheme.onTertiaryContainer
                        RedemptionStatus.ACEPTADO -> MaterialTheme.colorScheme.onPrimaryContainer
                        RedemptionStatus.DISFRUTADO -> BalanceGood
                        RedemptionStatus.CANCELADO -> MaterialTheme.colorScheme.onErrorContainer
                    },
                )
            }
            Text(
                "${data.household.memberName(voucher.requesterUid)} → ${data.household.memberName(voucher.providerUid)} · ${DateUtils.formatPoints(voucher.pointsCostSnapshot)} FP",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            voucher.note?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
            if (st == RedemptionStatus.PENDIENTE || st == RedemptionStatus.ACEPTADO) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (st == RedemptionStatus.PENDIENTE && voucher.providerUid == currentUserId) {
                        Button(onClick = { onUpdateStatus(RedemptionStatus.ACEPTADO) }) { Text("Aceptar") }
                    }
                    if (st == RedemptionStatus.ACEPTADO) {
                        Button(onClick = { onUpdateStatus(RedemptionStatus.DISFRUTADO) }) { Text("Marcar disfrutado") }
                    }
                    TextButton(onClick = { onUpdateStatus(RedemptionStatus.CANCELADO) }) {
                        Text("Cancelar vale")
                    }
                }
            }
        }
    }
}

@Composable
private fun EditFavorDialog(
    existing: FavorReward?,
    onDismiss: () -> Unit,
    onSave: (String, FavorCategory, Double, String) -> Unit,
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.categoryEnum() ?: FavorCategory.TIEMPO_LIBRE) }
    var costText by remember { mutableStateOf(if (existing != null) existing.pointsCost.toString() else "4.0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Nuevo favor Family Points" else "Editar favor") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Favor (ej. Noche de sushi)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FavorCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.replace(',', '.') },
                    label = { Text("Coste en Family Points") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cost = (costText.toDoubleOrNull() ?: 4.0).coerceIn(0.5, 500.0)
                    val icon = existing?.iconName ?: if (category == FavorCategory.TIEMPO_LIBRE) "beach_access" else "spa"
                    onSave(name, category, cost, icon)
                },
                enabled = name.isNotBlank(),
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun RedeemFavorDialog(
    reward: FavorReward,
    providerName: String,
    availablePoints: Double,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit,
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Canjear «${reward.name}»") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Se enviará un vale a $providerName por ${DateUtils.formatPoints(reward.pointsCost)} Family Points (saldo actual: ${DateUtils.formatPoints(availablePoints)} pts).",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("¿Cuándo te vendría bien? (opcional)") },
                    placeholder = { Text("Ej. Este sábado por la tarde") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(note.takeIf { it.isNotBlank() }) }) {
                Text("Solicitar vale")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
