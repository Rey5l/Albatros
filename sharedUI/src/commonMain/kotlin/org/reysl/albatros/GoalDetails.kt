package org.reysl.albatros

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

private val cardShape = RoundedCornerShape(20.dp)

@Composable
internal fun GoalDetails(
    goal: Goal,
    area: LifeArea,
    backTitle: String,
    onBack: () -> Unit,
    onEditGoal: () -> Unit,
    onDeleteGoal: () -> Unit,
    onAddAction: () -> Unit,
    onEditAction: (GoalAction) -> Unit,
    onComplete: (GoalAction, Boolean) -> Unit,
    onDeleteAction: (GoalAction) -> Unit,
    onAchieved: (Boolean) -> Unit,
) {
    var pendingDeletionId by rememberSaveable(goal.id) { mutableStateOf<String?>(null) }
    var goalMenuOpen by remember { mutableStateOf(false) }
    var showingGoalDeletion by rememberSaveable(goal.id) { mutableStateOf(false) }
    val progress = goal.progress
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        GoalBackButton(backTitle, onBack)
        Box {
            IconButton(
                onClick = { goalMenuOpen = true },
                modifier = Modifier.semantics { contentDescription = "Параметры цели" },
            ) { Copy("⋯", 24, quiet) }
            DropdownMenu(expanded = goalMenuOpen, onDismissRequest = { goalMenuOpen = false }) {
                DropdownMenuItem(text = { Text("Редактировать цель") }, onClick = {
                    goalMenuOpen = false
                    onEditGoal()
                })
                DropdownMenuItem(
                    text = { Text("Удалить цель", color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        goalMenuOpen = false
                        showingGoalDeletion = true
                    },
                )
            }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Box(Modifier.background(mint, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 5.dp)) {
            Copy(area.title, 13, teal, true)
        }
        Copy(if (goal.isAchieved) "Цель достигнута" else "В процессе", 13, quiet)
    }
    Copy(goal.title, 28, ink, true)
    if (goal.descriptionText.isNotEmpty()) Copy(goal.descriptionText, 16, quiet)
    Column(
        Modifier.fillMaxWidth().background(Color.White, cardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Copy("Прогресс цели", 13, quiet)
        Copy("${progress.percent}%", 30, ink, true)
        LinearProgressIndicator(
            progress = { progress.fraction.toFloat() },
            modifier = Modifier.fillMaxWidth(),
            color = teal,
            trackColor = mint,
        )
        Copy("Выполнено ${progress.completed} из ${progress.total}", 13, quiet)
    }
    Copy("Действия к цели", 20, ink, true)
    if (goal.actions.isEmpty()) Copy("Действий пока нет.", 14, quiet)
    goal.actions.forEach { action ->
        key(action.id) {
            GoalActionRow(
                action = action,
                onComplete = { onComplete(action, it) },
                onEdit = { onEditAction(action) },
                onDelete = { pendingDeletionId = action.id },
            )
        }
    }
    ActionButton("Добавить действие", onClick = onAddAction)
    TextButton(onClick = { onAchieved(!goal.isAchieved) }) {
        Copy(if (goal.isAchieved) "Вернуть цель в работу" else "Отметить цель достигнутой", 14, teal, true)
    }

    goal.actions.firstOrNull { it.id == pendingDeletionId }?.let { action ->
        AlertDialog(
            onDismissRequest = { pendingDeletionId = null },
            title = { Copy("Удалить действие?", 20, ink, true) },
            text = { Copy(action.title) },
            dismissButton = { TextButton({ pendingDeletionId = null }) { Text("Отмена") } },
            confirmButton = {
                TextButton({
                    pendingDeletionId = null
                    onDeleteAction(action)
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
        )
    }

    if (showingGoalDeletion) {
        AlertDialog(
            onDismissRequest = { showingGoalDeletion = false },
            title = { Copy("Удалить цель?", 20, ink, true) },
            text = { Copy("Цель «${goal.title}» и все её действия будут удалены.") },
            dismissButton = { TextButton({ showingGoalDeletion = false }) { Text("Отмена") } },
            confirmButton = {
                TextButton({
                    showingGoalDeletion = false
                    onDeleteGoal()
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}

@Composable
private fun GoalActionRow(
    action: GoalAction,
    onComplete: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().background(Color.White, cardShape).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = action.isCompleted,
            onCheckedChange = onComplete,
            modifier = Modifier.semantics { contentDescription = action.title },
        )
        Column(Modifier.weight(1f).padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = action.title,
                color = if (action.isCompleted) quiet else ink,
                textDecoration = if (action.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            )
            if (action.descriptionText.isNotEmpty()) Copy(action.descriptionText, 13, quiet)
        }
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.semantics { contentDescription = "Параметры действия «${action.title}»" },
            ) { Copy("⋯", 24, quiet) }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("Редактировать") }, onClick = {
                    menuOpen = false
                    onEdit()
                })
                DropdownMenuItem(text = { Text("Удалить", color = MaterialTheme.colorScheme.error) }, onClick = {
                    menuOpen = false
                    onDelete()
                })
            }
        }
    }
}

@Composable
internal fun ActionForm(goal: Goal, action: GoalAction?, onSave: (String, String) -> Unit) {
    var title by rememberSaveable(goal.id, action?.id) { mutableStateOf(action?.title.orEmpty()) }
    var description by rememberSaveable(goal.id, action?.id) { mutableStateOf(action?.descriptionText.orEmpty()) }
    Copy(if (action == null) "Новое действие" else "Редактировать действие", 28, ink, true)
    OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Copy("Название действия") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(15.dp),
    )
    Copy("Цель", 13, quiet)
    Box(Modifier.fillMaxWidth().background(Color.White, cardShape).padding(14.dp)) {
        Copy(goal.title, 16, ink, true)
    }
    OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Copy("Описание (необязательно)") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 3,
        maxLines = 6,
        shape = RoundedCornerShape(15.dp),
    )
    ActionButton(if (action == null) "Добавить действие" else "Сохранить", isValidActionTitle(title)) {
        onSave(title, description)
    }
}
