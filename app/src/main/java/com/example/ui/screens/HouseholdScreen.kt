package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Household
import com.example.data.HouseholdRepository
import com.example.data.MemberProfile
import com.example.data.TaskCategory
import com.example.data.VacationDay
import com.example.data.VacationType
import com.example.data.WorkSchedule
import com.example.domain.BalanceCalculator
import com.example.domain.RankingPeriod
import com.example.ui.components.MemberAvatar
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.BalanceGood
import com.example.ui.theme.BalanceWarning
import com.example.ui.theme.NeutralCategorySwatchPalette
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.WORK_COLOR_KEY
import com.example.ui.theme.parseHexColor
import com.example.util.DateUtils
import com.example.viewmodel.ActiveHouseholdData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseholdScreen(
    data: ActiveHouseholdData,
    currentUserId: String,
    themeMode: ThemeMode,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onUpdateCategoryColor: (key: String, hexColor: String) -> Unit,
    onResetCategoryColors: () -> Unit,
    openVacationDialogImmediately: Boolean,
    onConsumeVacationDialogFlag: () -> Unit,
    onRegenerateInvite: () -> Unit,
    onUpdateHouseholdName: (String) -> Unit,
    onUpdateMyProfile: (MemberProfile) -> Unit,
    onSaveWorkSchedule: (WorkSchedule) -> Unit,
    onAddVacationRange: (startDateKey: String, endDateKey: String, VacationType, Double, String) -> Unit,
    onDeleteVacationDay: (String) -> Unit,
    onLeaveHousehold: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val mySchedule = data.schedules.firstOrNull { it.memberUid == currentUserId }
        ?: WorkSchedule(memberUid = currentUserId)
    val myProfile = data.household.memberProfiles[currentUserId]
        ?: MemberProfile(uid = currentUserId, name = data.household.memberName(currentUserId))

    var showVacationDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var editingColorEntry by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openVacationDialogImmediately) {
        if (openVacationDialogImmediately) {
            showVacationDialog = true
            onConsumeVacationDialogFlag()
        }
    }

    // Editable schedule state
    val weeklyHoursState = remember(mySchedule.id, mySchedule.weeklyHours) {
        mutableStateMapOf<String, String>().apply {
            (1..7).forEach { d ->
                val v = mySchedule.weeklyHours[d.toString()] ?: 0.0
                put(d.toString(), if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString())
            }
        }
    }
    var summerEnabled by remember(mySchedule.id, mySchedule.summerEnabled) { mutableStateOf(mySchedule.summerEnabled) }
    var summerStart by remember(mySchedule.id, mySchedule.summerStart) { mutableStateOf(mySchedule.summerStart) }
    var summerEnd by remember(mySchedule.id, mySchedule.summerEnd) { mutableStateOf(mySchedule.summerEnd) }
    val summerHoursState = remember(mySchedule.id, mySchedule.summerWeeklyHours) {
        mutableStateMapOf<String, String>().apply {
            (1..7).forEach { d ->
                val v = mySchedule.summerWeeklyHours[d.toString()] ?: 0.0
                put(d.toString(), if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString())
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("Hogar y horarios", style = MaterialTheme.typography.headlineMedium)
        }

        // Theme appearance selector (Default: Día)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (themeMode == ThemeMode.NIGHT) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text("Apariencia", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Elige entre modo día (por defecto), noche o seguir el sistema.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEachIndexed { idx, mode ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { onChangeThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(idx, ThemeMode.entries.size),
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                            ) {
                                Text(mode.label)
                            }
                        }
                    }
                }
            }
        }

        // Editable gender-neutral category colors (shared across household)
        item {
            val entries = remember {
                listOf(WORK_COLOR_KEY to "Trabajo remunerado") +
                    TaskCategory.entries.map { it.name to it.label }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Colores por tipo", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Paleta neutra personalizable (trabajo gris por defecto).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    entries.forEach { (key, label) ->
                        val hex = data.household.colorHexForKey(key)
                        val color = parseHexColor(hex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { editingColorEntry = key to label }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(color),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(
                                text = "Cambiar",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    TextButton(
                        onClick = onResetCategoryColors,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text("Restablecer colores por defecto")
                    }
                }
            }
        }

        // Group info + Private invite link sharing
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 2.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(data.household.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${data.household.memberUids.size} adulto(s) · Grupo privado",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { showRenameDialog = true }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Renombrar hogar")
                        }
                    }

                    data.household.profileList().forEach { member ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MemberAvatar(member.photoInitial, member.colorHex, size = 34.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = member.name + if (member.uid == currentUserId) " (Tú)" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            if (member.uid == currentUserId) {
                                TextButton(onClick = { showProfileDialog = true }) { Text("Editar") }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Código de invitación privado", style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = data.household.inviteCode,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val msg = HouseholdRepository.buildShareMessage(
                                            data.household.name,
                                            data.household.inviteCode,
                                        )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, msg)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Invitar a FamilyTeam"))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("share_invite_button"),
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Compartir enlace")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Código", data.household.inviteCode))
                                        onNotify("Código copiado al portapapeles.")
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Copiar")
                                }
                            }
                            TextButton(onClick = onRegenerateInvite) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Regenerar y revocar anterior")
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val today = DateUtils.todayKey()
                            val monthSnap = BalanceCalculator.computeSnapshot(
                                household = data.household,
                                period = RankingPeriod.MENSUAL,
                                anchorDateKey = today,
                                allLogs = data.logs,
                                schedules = data.schedules,
                                vacationDays = data.vacationDays,
                                favorRewards = data.favorRewards,
                                favorRedemptions = data.favorRedemptions,
                            )
                            val report = BalanceCalculator.buildMonthlyShareReport(
                                household = data.household,
                                monthTitle = DateUtils.displayMonthTitle(today),
                                snapshot = monthSnap,
                            )
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            context.startActivity(Intent.createChooser(send, "Compartir resumen mensual"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Compartir resumen mensual")
                    }
                }
            }
        }

        // Work Schedule Editor (Per-day + Summer Schedule)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 1.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tu horario laboral semanal", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Define cuántas horas trabajas cada día para equilibrar la carga real junto con las tareas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    // Day-by-day grid (2 rows compact)
                    PerDayHoursEditor(weeklyHoursState)

                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Horario de verano", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Jornada reducida entre fechas concretas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Switch(checked = summerEnabled, onCheckedChange = { summerEnabled = it })
                    }

                    if (summerEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = summerStart,
                                onValueChange = { summerStart = it.take(5) },
                                label = { Text("Desde (MM-DD)") },
                                placeholder = { Text("06-15") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = summerEnd,
                                onValueChange = { summerEnd = it.take(5) },
                                label = { Text("Hasta (MM-DD)") },
                                placeholder = { Text("09-15") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text("Horas por día en verano", style = MaterialTheme.typography.labelLarge)
                        PerDayHoursEditor(summerHoursState)
                    }

                    Button(
                        onClick = {
                            val weekly = (1..7).associate { d ->
                                d.toString() to (weeklyHoursState[d.toString()]?.replace(',', '.')?.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 24.0)
                            }
                            val summer = (1..7).associate { d ->
                                d.toString() to (summerHoursState[d.toString()]?.replace(',', '.')?.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 24.0)
                            }
                            val validStart = if (summerStart.matches(Regex("^\\d{2}-\\d{2}$"))) summerStart else "06-15"
                            val validEnd = if (summerEnd.matches(Regex("^\\d{2}-\\d{2}$"))) summerEnd else "09-15"
                            onSaveWorkSchedule(
                                mySchedule.copy(
                                    memberUid = currentUserId,
                                    weeklyHours = weekly,
                                    summerEnabled = summerEnabled,
                                    summerStart = validStart,
                                    summerEnd = validEnd,
                                    summerWeeklyHours = summer,
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_work_schedule_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Guardar horario laboral")
                    }
                }
            }
        }

        // Vacation Days, Holidays & Custom Hours Calendar Manager
        item {
            SectionHeader(
                title = "Festivos, vacaciones y ajustes",
                trailing = {
                    Button(
                        onClick = { showVacationDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_vacation_day_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Añadir")
                    }
                },
            )
        }

        if (data.vacationDays.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.BeachAccess, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Añade festivos, vacaciones, menos horas (ej. Nochevieja) u horas extra para cualquier día o rango de fechas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            val schedulesByUid = mapOf(currentUserId to mySchedule)
            items(data.vacationDays, key = { it.id }) { vDay ->
                val baseForDay = BalanceCalculator.expectedWorkHoursForDate(
                    memberUid = vDay.memberUid ?: currentUserId,
                    dateKey = vDay.dateKey,
                    schedulesByUid = schedulesByUid,
                    vacationDays = emptyList(),
                )
                val delta = vDay.overrideHours - baseForDay
                val pillText = when {
                    vDay.typeEnum() != VacationType.EXCEPCION_HORAS -> DateUtils.formatHours(vDay.overrideHours)
                    delta > 0.0 -> "${DateUtils.formatHours(vDay.overrideHours)} (+${DateUtils.formatHours(delta)})"
                    delta < 0.0 -> "${DateUtils.formatHours(vDay.overrideHours)} (${DateUtils.formatHours(delta)})"
                    else -> DateUtils.formatHours(vDay.overrideHours)
                }
                val pillColors = when {
                    vDay.typeEnum() == VacationType.EXCEPCION_HORAS && delta > 0.0 ->
                        BalanceWarning.copy(alpha = 0.16f) to BalanceWarning
                    vDay.typeEnum() == VacationType.EXCEPCION_HORAS && delta < 0.0 ->
                        BalanceGood.copy(alpha = 0.14f) to BalanceGood
                    else -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
                }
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(DateUtils.displayFullDate(vDay.dateKey), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = buildString {
                                    append(vDay.typeEnum().label)
                                    if (vDay.typeEnum() != VacationType.FESTIVO_HOGAR && vDay.memberUid != null) {
                                        append(" · ${data.household.memberName(vDay.memberUid)}")
                                    }
                                    if (vDay.label.isNotBlank()) append(" · ${vDay.label}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        StatusPill(
                            text = pillText,
                            containerColor = pillColors.first,
                            contentColor = pillColors.second,
                        )
                        IconButton(onClick = { onDeleteVacationDay(vDay.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Eliminar día")
                        }
                    }
                }
            }
        }

        // Privacy & Account actions
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(title = "Privacidad y cuenta")
                OutlinedButton(
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("household_privacy_policy_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Outlined.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Política de privacidad y datos")
                }
                if (currentUserId != data.household.ownerUid) {
                    OutlinedButton(
                        onClick = onLeaveHousehold,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Salir de este hogar") }
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Cerrar sesión")
                }
                TextButton(
                    onClick = { showDeleteAccountDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_button"),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Eliminar mi cuenta y datos")
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }

    if (showVacationDialog) {
        AddVacationDayDialog(
            mySchedule = mySchedule,
            onDismiss = { showVacationDialog = false },
            onSaveRange = { startKey, endKey, type, hours, label ->
                onAddVacationRange(startKey, endKey, type, hours, label)
                showVacationDialog = false
            },
        )
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showDeleteAccountDialog) {
        val isOwner = currentUserId == data.household.ownerUid
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text("¿Eliminar tu cuenta y datos?") },
            text = {
                Text(
                    text = if (isOwner) {
                        "Esta acción es irreversible. Como creaste el hogar «${data.household.name}», se borrarán también sus tareas, registros, horarios, Family Points, perfiles infantiles y el acceso de tu cuenta."
                    } else {
                        "Esta acción es irreversible. Se eliminarán tu perfil visible, tu horario laboral y tu acceso de cuenta en FamilyTeam."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("confirm_delete_account_button"),
                ) {
                    Text("Eliminar definitivamente")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }

    if (showRenameDialog) {
        var newName by remember { mutableStateOf(data.household.name) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Renombrar hogar") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(60) },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateHouseholdName(newName)
                        showRenameDialog = false
                    },
                    enabled = newName.isNotBlank(),
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancelar") } },
        )
    }

    if (showProfileDialog) {
        var newName by remember { mutableStateOf(myProfile.name) }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Tu nombre en el hogar") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(24) },
                    label = { Text("Nombre visible") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMyProfile(myProfile.copy(name = newName))
                        showProfileDialog = false
                    },
                    enabled = newName.isNotBlank(),
                ) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Cancelar") } },
        )
    }

    editingColorEntry?.let { (key, label) ->
        val currentHex = data.household.colorHexForKey(key)
        AlertDialog(
            onDismissRequest = { editingColorEntry = null },
            title = { Text("Color para «$label»") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Elige un tono neutro para distinguir esta categoría en todo el hogar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val rows = NeutralCategorySwatchPalette.chunked(5)
                    rows.forEach { rowSwatches ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowSwatches.forEach { hex ->
                                val selected = currentHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            onUpdateCategoryColor(key, hex)
                                            editingColorEntry = null
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColor(hex))
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (selected) {
                                            Icon(
                                                Icons.Outlined.Check,
                                                contentDescription = "Seleccionado",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { editingColorEntry = null }) { Text("Cerrar") }
            },
        )
    }
}

@Composable
private fun PerDayHoursEditor(hoursMap: MutableMap<String, String>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..4).forEach { d ->
                OutlinedTextField(
                    value = hoursMap[d.toString()].orEmpty(),
                    onValueChange = { if (it.length <= 4) hoursMap[d.toString()] = it },
                    label = { Text(DateUtils.dayShortLabel(d)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (5..7).forEach { d ->
                OutlinedTextField(
                    value = hoursMap[d.toString()].orEmpty(),
                    onValueChange = { if (it.length <= 4) hoursMap[d.toString()] = it },
                    label = { Text(DateUtils.dayShortLabel(d)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private enum class DayOverridePreset(
    val label: String,
    val type: VacationType,
) {
    VACACIONES("Vacaciones", VacationType.VACACIONES_PERSONAL),
    FESTIVO("Festivo", VacationType.FESTIVO_HOGAR),
    MENOS_HORAS("Menos horas", VacationType.EXCEPCION_HORAS),
    HORAS_EXTRA("Horas extra", VacationType.EXCEPCION_HORAS),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddVacationDayDialog(
    mySchedule: WorkSchedule,
    onDismiss: () -> Unit,
    onSaveRange: (String, String, VacationType, Double, String) -> Unit,
) {
    var isRangeMode by remember { mutableStateOf(false) }
    var startDateKey by remember { mutableStateOf(DateUtils.todayKey()) }
    var endDateKey by remember { mutableStateOf(DateUtils.todayKey()) }
    var pickingEnd by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var preset by remember { mutableStateOf(DayOverridePreset.MENOS_HORAS) }

    val baseHoursForStart = remember(startDateKey, mySchedule) {
        BalanceCalculator.expectedWorkHoursForDate(
            memberUid = mySchedule.memberUid,
            dateKey = startDateKey,
            schedulesByUid = mapOf(mySchedule.memberUid to mySchedule),
            vacationDays = emptyList(),
        )
    }

    var hoursText by remember { mutableStateOf("4") }
    var label by remember { mutableStateOf("") }

    if (showDatePicker) {
        val state = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            val picked = sdf.format(Date(millis))
                            if (pickingEnd) {
                                endDateKey = if (picked < startDateKey) startDateKey else picked
                            } else {
                                startDateKey = picked
                                if (!isRangeMode || endDateKey < picked) endDateKey = picked
                            }
                        }
                        showDatePicker = false
                    }
                ) { Text("Elegir") }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") } },
        ) {
            DatePicker(state = state)
        }
    }

    val previewRange = if (isRangeMode) DateUtils.dateKeysInRange(startDateKey, endDateKey, 31) else listOf(startDateKey)
    val parsedHours = (hoursText.replace(',', '.').toDoubleOrNull() ?: 0.0).coerceIn(0.0, 24.0)
    val effectiveHours = if (preset.type == VacationType.EXCEPCION_HORAS) parsedHours else 0.0
    val delta = effectiveHours - baseHoursForStart

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajustar horario o festivo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isRangeMode,
                        onClick = {
                            isRangeMode = false
                            endDateKey = startDateKey
                        },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text("Un día") }
                    SegmentedButton(
                        selected = isRangeMode,
                        onClick = { isRangeMode = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text("Intervalo") }
                }

                if (!isRangeMode) {
                    OutlinedButton(
                        onClick = {
                            pickingEnd = false
                            showDatePicker = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text("Fecha: ${DateUtils.displayFullDate(startDateKey)}")
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                pickingEnd = false
                                showDatePicker = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Desde: ${DateUtils.displayShortDate(startDateKey)}", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                pickingEnd = true
                                showDatePicker = true
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text("Hasta: ${DateUtils.displayShortDate(endDateKey)}", maxLines = 1)
                        }
                    }
                    Text(
                        text = "Se aplicará a ${previewRange.size} día(s) (máx. 31 por vez).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(DayOverridePreset.MENOS_HORAS, DayOverridePreset.HORAS_EXTRA).forEach { p ->
                            FilterChip(
                                selected = preset == p,
                                onClick = {
                                    preset = p
                                    hoursText = when (p) {
                                        DayOverridePreset.MENOS_HORAS -> {
                                            val suggested = (baseHoursForStart / 2.0).coerceAtLeast(1.0)
                                            if (suggested == suggested.toLong().toDouble()) suggested.toLong().toString() else suggested.toString()
                                        }
                                        DayOverridePreset.HORAS_EXTRA -> {
                                            val suggested = (baseHoursForStart + 2.0).coerceAtMost(24.0)
                                            if (suggested == suggested.toLong().toDouble()) suggested.toLong().toString() else suggested.toString()
                                        }
                                        else -> "0"
                                    }
                                },
                                label = { Text(p.label, maxLines = 1) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(DayOverridePreset.VACACIONES, DayOverridePreset.FESTIVO).forEach { p ->
                            FilterChip(
                                selected = preset == p,
                                onClick = {
                                    preset = p
                                    hoursText = "0"
                                },
                                label = { Text(p.label, maxLines = 1) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                if (preset.type == VacationType.EXCEPCION_HORAS) {
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { hoursText = it.replace(',', '.') },
                        label = { Text("Total horas trabajadas por día") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("override_hours_input"),
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (delta > 0.0) BalanceWarning.copy(alpha = 0.14f) else BalanceGood.copy(alpha = 0.14f),
                    ) {
                        val diffLabel = when {
                            delta > 0.0 -> "+${DateUtils.formatHours(delta)} extra"
                            delta < 0.0 -> "${DateUtils.formatHours(delta)} menos"
                            else -> "igual que tu horario"
                        }
                        Text(
                            text = "Base (${DateUtils.displayShortDate(startDateKey)}): ${DateUtils.formatHours(baseHoursForStart)} → Nuevo: ${DateUtils.formatHours(effectiveHours)} ($diffLabel)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (delta > 0.0) BalanceWarning else BalanceGood,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(80) },
                    label = { Text("Etiqueta opcional") },
                    placeholder = {
                        Text(
                            when (preset) {
                                DayOverridePreset.HORAS_EXTRA -> "Ej. Cierre de mes / guardia"
                                DayOverridePreset.MENOS_HORAS -> "Ej. Nochebuena / Nochevieja"
                                DayOverridePreset.FESTIVO -> "Ej. Navidad / Fiesta local"
                                DayOverridePreset.VACACIONES -> "Ej. Semana de fiestas patronales"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val end = if (isRangeMode) endDateKey else startDateKey
                    onSaveRange(startDateKey, end, preset.type, effectiveHours, label)
                },
                modifier = Modifier.testTag("confirm_vacation_override_button"),
            ) {
                Text(if (isRangeMode && previewRange.size > 1) "Guardar ${previewRange.size} días" else "Guardar día")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
