package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import com.example.data.MemberProfile
import com.example.data.TaskCategory
import com.example.ui.components.MemberAvatar
import com.example.ui.components.StatusPill
import com.example.ui.components.mapEquilibraIcon
import com.example.ui.theme.categoryColor
import com.example.util.DateUtils

@Composable
fun ExtraordinaryTaskCard(
    task: ExtraordinaryTask,
    catColor: Color,
    assignedMember: MemberProfile?,
    onCompleteClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCompleteClick),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        imageVector = mapEquilibraIcon(ExtraordinaryTask.iconForCategory(task.categoryEnum())),
                        contentDescription = null,
                        tint = catColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = task.categoryEnum().label,
                            style = MaterialTheme.typography.bodySmall,
                            color = catColor,
                            fontWeight = FontWeight.Medium,
                        )
                        StatusPill(
                            text = "Prev. ${DateUtils.formatMinutes(task.estimatedMinutes)}",
                            containerColor = catColor.copy(alpha = 0.14f),
                            contentColor = catColor,
                        )
                        if (!task.neutral) {
                            StatusPill(
                                text = "${DateUtils.formatPoints(task.pointsPerHour)} pts/h",
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            StatusPill(
                                text = "Neutra",
                                containerColor = catColor.copy(alpha = 0.14f),
                                contentColor = catColor,
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("edit_extra_${task.id}"),
                ) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Editar tarea pendiente",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            task.note?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (assignedMember != null) {
                        MemberAvatar(
                            initial = assignedMember.photoInitial,
                            colorHex = assignedMember.colorHex,
                            size = 24.dp,
                        )
                        Text(
                            text = "Encargado/a: ${assignedMember.name}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Group,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Sin asignar (cualquiera)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Button(
                    onClick = onCompleteClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("complete_extra_${task.id}"),
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Completar")
                }
            }
        }
    }
}

@Composable
fun EditExtraordinaryTaskDialog(
    existing: ExtraordinaryTask?,
    members: List<MemberProfile>,
    categoryColors: Map<String, String>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        category: TaskCategory,
        estimatedMinutes: Int,
        pointsPerHour: Double,
        assignedMemberUid: String?,
        note: String?,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember { mutableStateOf(existing?.categoryEnum() ?: TaskCategory.COMPRAS_GESTION) }
    var minutesText by remember { mutableStateOf((existing?.estimatedMinutes ?: 60).toString()) }
    var pointsText by remember {
        mutableStateOf(
            if (existing != null) existing.pointsPerHour.toString() else "1.5"
        )
    }
    // Defaults to null ("Sin asignar") for new extraordinary pending tasks
    var assignedUid by remember { mutableStateOf(existing?.assignedMemberUid) }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }

    val minutes = minutesText.toIntOrNull()?.coerceIn(1, 1440) ?: 60
    val neutralColor = categoryColor(TaskCategory.NEUTRA_AUTOCUIDADO.name, categoryColors)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) "Nueva tarea extraordinaria" else "Editar tarea pendiente"
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("¿Qué hay pendiente?") },
                    placeholder = { Text("Ej. Llevar el coche al taller") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("extra_task_title_input"),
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

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Duración prevista", style = MaterialTheme.typography.labelLarge)
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    label = { Text("Minutos previstos") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (category.neutralCategory) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = neutralColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "Actividad neutra (0 pts): no suma al ranking de carga.",
                            style = MaterialTheme.typography.bodySmall,
                            color = neutralColor,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = pointsText,
                        onValueChange = { pointsText = it.replace(',', '.') },
                        label = { Text("Puntos por hora (ej. 1.5)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Text("¿Quién se encarga?", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = assignedUid == null,
                            onClick = { assignedUid = null },
                            leadingIcon = {
                                Icon(Icons.Outlined.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Sin asignar") },
                            modifier = Modifier.testTag("extra_assign_none"),
                        )
                    }
                    items(members, key = { it.uid }) { member ->
                        FilterChip(
                            selected = assignedUid == member.uid,
                            onClick = { assignedUid = member.uid },
                            leadingIcon = {
                                MemberAvatar(
                                    initial = member.photoInitial,
                                    colorHex = member.colorHex,
                                    size = 20.dp,
                                )
                            },
                            label = { Text(member.name) },
                            modifier = Modifier.testTag("extra_assign_${member.uid}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(200) },
                    label = { Text("Detalles o fecha orientativa (opcional)") },
                    placeholder = { Text("Ej. Cita el martes por la mañana") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val pts = if (category.neutralCategory) 0.0
                    else (pointsText.toDoubleOrNull() ?: 1.5).coerceIn(0.0, 20.0)
                    onSave(
                        title,
                        category,
                        minutes,
                        pts,
                        assignedUid,
                        note.takeIf { it.isNotBlank() },
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("save_extra_task_button"),
            ) { Text("Guardar") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        },
    )
}
