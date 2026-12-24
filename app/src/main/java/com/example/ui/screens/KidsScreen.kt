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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.KidGoal
import com.example.data.KidProfile
import com.example.data.KidPronoun
import com.example.data.KidTask
import com.example.ui.components.AsyncDrawableImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.mapEquilibraIcon
import com.example.ui.theme.BalanceGood
import com.example.ui.theme.KidColorPalette
import com.example.ui.theme.OchreTertiaryLight
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.ActiveHouseholdData

@Composable
fun KidsScreen(
    data: ActiveHouseholdData,
    onAddKid: (String, KidPronoun, String, String) -> Unit,
    onAddKidTask: (String, Int, String) -> Unit,
    onLogKidTask: (String, String, KidTask) -> Unit,
    onAddKidGoal: (String, String, Int) -> Unit,
    onRedeemKidGoal: (KidGoal) -> Unit,
) {
    var selectedKidId by remember(data.kids) { mutableStateOf(data.kids.firstOrNull()?.id) }
    var kidMode by remember { mutableStateOf(false) }
    var showAddKid by remember { mutableStateOf(false) }
    var showAddTask by remember { mutableStateOf(false) }
    var showAddGoal by remember { mutableStateOf(false) }

    val selectedKid = data.kids.firstOrNull { it.id == selectedKidId } ?: data.kids.firstOrNull()
    val kidStars = remember(selectedKid, data.kidLogs, data.kidGoals) {
        if (selectedKid == null) 0
        else {
            val earned = data.kidLogs.filter { it.kidId == selectedKid.id }.sumOf { it.starsAwarded }
            val spent = data.kidGoals.filter { it.kidId == selectedKid.id && it.redeemed }.sumOf { it.starsRequired }
            (earned - spent).coerceAtLeast(0)
        }
    }
    val activeGoals = remember(selectedKid, data.kidGoals) {
        if (selectedKid == null) emptyList()
        else data.kidGoals.filter { it.kidId == selectedKid.id && !it.redeemed }
    }
    val activeKidTasks = data.kidTasks.filter { !it.archived }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Peques", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Estrellas y metas separadas del ranking adulto",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Modo peque", style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = kidMode, onCheckedChange = { kidMode = it })
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.img_kids_stars_1798022487723,
                    contentDescription = "Ilustración infantil de estrellas y juegos",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }

        // Kid selector row
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items(data.kids, key = { it.id }) { kid ->
                    FilterChip(
                        selected = selectedKid?.id == kid.id,
                        onClick = { selectedKidId = kid.id },
                        label = { Text("${kid.name} (${kid.pronounEnum().label})") },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(parseHexColor(kid.colorHex))
                            )
                        },
                    )
                }
                if (!kidMode) {
                    item {
                        OutlinedButton(
                            onClick = { showAddKid = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("add_kid_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Añadir peque")
                        }
                    }
                }
            }
        }

        if (selectedKid == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ChildCare,
                    title = "Añade a los peques de casa",
                    subtitle = "No necesitan cuenta de Google: solo su nombre para ganar estrellas y cumplir metas divertidas.",
                    action = {
                        Button(onClick = { showAddKid = true }, shape = RoundedCornerShape(14.dp)) {
                            Text("Añadir primer peque")
                        }
                    },
                )
            }
        } else {
            // Star balance hero
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "¡Hola, ${selectedKid.name}!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Tienes $kidStars estrellas para tus premios",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = OchreTertiaryLight,
                            contentColor = Color.White,
                            modifier = Modifier.size(60.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Outlined.Star, contentDescription = null, modifier = Modifier.size(22.dp))
                                    Text("$kidStars", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Goals & rewards
            item {
                SectionHeader(
                    title = "Metas y premios",
                    trailing = if (!kidMode) {
                        {
                            TextButton(onClick = { showAddGoal = true }) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Nueva meta")
                            }
                        }
                    } else null,
                )
            }

            if (activeGoals.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.CardGiftcard,
                        title = "Crea su primera meta",
                        subtitle = "Por ejemplo: «Elegir película del viernes» por 8 estrellas.",
                    )
                }
            } else {
                items(activeGoals, key = { it.id }) { goal ->
                    val progress = (kidStars.toFloat() / goal.starsRequired.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val reached = kidStars >= goal.starsRequired
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        tonalElevation = 1.dp,
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(goal.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "$kidStars / ${goal.starsRequired} ⭐",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (reached) BalanceGood else MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = if (reached) BalanceGood else OchreTertiaryLight,
                            )
                            if (reached) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { onRedeemKidGoal(goal) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BalanceGood),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text("¡Canjear premio!")
                                }
                            }
                        }
                    }
                }
            }

            // Kid tasks
            item {
                SectionHeader(
                    title = "Tareas para ganar estrellas",
                    trailing = if (!kidMode) {
                        {
                            TextButton(onClick = { showAddTask = true }) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Nueva tarea")
                            }
                        }
                    } else null,
                )
            }

            items(activeKidTasks, key = { it.id }) { task ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLogKidTask(selectedKid.id, selectedKid.name, task) },
                    shape = RoundedCornerShape(if (kidMode) 22.dp else 16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    tonalElevation = 1.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = if (kidMode) 18.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (kidMode) 50.dp else 40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                mapEquilibraIcon(task.iconName),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            task.name,
                            style = if (kidMode) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = { onLogKidTask(selectedKid.id, selectedKid.name, task) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = OchreTertiaryLight),
                        ) {
                            Text("+${task.starsReward} ⭐", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(80.dp)) }
    }

    if (showAddKid) {
        AddKidDialog(
            onDismiss = { showAddKid = false },
            onSave = { name, pronoun, color ->
                onAddKid(name, pronoun, color, "star")
                showAddKid = false
            },
        )
    }

    if (showAddTask) {
        AddKidTaskDialog(
            onDismiss = { showAddTask = false },
            onSave = { name, stars ->
                onAddKidTask(name, stars, "sparkles")
                showAddTask = false
            },
        )
    }

    if (showAddGoal && selectedKid != null) {
        AddKidGoalDialog(
            kidName = selectedKid.name,
            onDismiss = { showAddGoal = false },
            onSave = { title, req ->
                onAddKidGoal(selectedKid.id, title, req)
                showAddGoal = false
            },
        )
    }
}

@Composable
private fun AddKidDialog(
    onDismiss: () -> Unit,
    onSave: (String, KidPronoun, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var pronoun by remember { mutableStateOf(KidPronoun.NINE) }
    var colorIdx by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir peque") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KidPronoun.entries.forEach { p ->
                        FilterChip(
                            selected = pronoun == p,
                            onClick = { pronoun = p },
                            label = { Text(p.label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KidColorPalette.forEachIndexed { idx, hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(parseHexColor(hex))
                                .clickable { colorIdx = idx },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (colorIdx == idx) {
                                Icon(Icons.Outlined.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, pronoun, KidColorPalette[colorIdx]) },
                enabled = name.isNotBlank(),
            ) { Text("Añadir") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun AddKidTaskDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var starsText by remember { mutableStateOf("2") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva tarea infantil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Tarea") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = starsText,
                    onValueChange = { if (it.all(Char::isDigit)) starsText = it },
                    label = { Text("Estrellas que otorga (1–20)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, (starsText.toIntOrNull() ?: 1).coerceIn(1, 20)) },
                enabled = name.isNotBlank(),
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun AddKidGoalDialog(
    kidName: String,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var reqText by remember { mutableStateOf("10") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva meta para $kidName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Premio o actividad") },
                    placeholder = { Text("Ej. Elegir película del viernes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = reqText,
                    onValueChange = { if (it.all(Char::isDigit)) reqText = it },
                    label = { Text("Estrellas necesarias") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, (reqText.toIntOrNull() ?: 10).coerceIn(1, 500)) },
                enabled = title.isNotBlank(),
            ) { Text("Crear meta") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
