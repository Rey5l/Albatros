package org.reysl.albatros

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun GoalMenu(goal: Goal, onEdit: () -> Unit, onDelete: () -> Unit) {
    ItemMenu("Параметры цели", "Редактировать цель", "Удалить цель",
        "Цель «${goal.title}» и все её действия будут удалены.", onEdit, onDelete)
}

@Composable
internal fun GoalDetails(
    goal: Goal,
    area: LifeArea,
    onAddAction: () -> Unit,
    onEditAction: (GoalAction) -> Unit,
    onComplete: (GoalAction, Boolean) -> Unit,
    onDeleteAction: (GoalAction) -> Unit,
    onAchieved: (Boolean) -> Unit,
) {
    val progress = goal.progress
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val status = if (goal.isAchieved) "Цель достигнута" else "В процессе"
        Text("${area.title} · $status", style = MaterialTheme.typography.labelLarge, color = teal)
        Text(goal.title, style = MaterialTheme.typography.headlineMedium)
        if (goal.descriptionText.isNotEmpty()) Text(goal.descriptionText, color = quiet)
    }
    Panel {
        Text("Прогресс цели", style = MaterialTheme.typography.titleMedium)
        Text("${progress.percent}%", style = MaterialTheme.typography.headlineLarge, color = teal)
        LinearProgressIndicator(progress = { progress.fraction.toFloat() }, modifier = Modifier.fillMaxWidth())
        Text("Выполнено ${progress.completed} из ${progress.total}", style = MaterialTheme.typography.bodyMedium, color = quiet)
    }
    SectionTitle("Действия к цели")
    if (goal.actions.isEmpty()) Text("Действий пока нет.", color = quiet)
    goal.actions.forEach { action ->
        key(action.id) {
            ActionRow(action, action.descriptionText, { onComplete(action, it) }) {
                ItemMenu("Параметры действия «${action.title}»", "Редактировать", "Удалить",
                    "Действие «${action.title}» будет удалено.", { onEditAction(action) }, { onDeleteAction(action) })
            }
        }
    }
    ActionButton("Добавить действие", onClick = onAddAction)
    TextButton(onClick = { onAchieved(!goal.isAchieved) }, modifier = Modifier.fillMaxWidth()) {
        Text(if (goal.isAchieved) "Вернуть цель в работу" else "Отметить цель достигнутой")
    }
}

@Composable
private fun ItemMenu(
    label: String, edit: String, delete: String, message: String,
    onEdit: () -> Unit, onDelete: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var confirm by rememberSaveable { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.semantics { contentDescription = label }) {
            Glyph("more", ink, Modifier.size(24.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text(edit) }, onClick = {
                open = false
                onEdit()
            })
            DropdownMenuItem(text = { Text(delete, color = MaterialTheme.colorScheme.error) }, onClick = {
                open = false
                confirm = true
            })
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("$delete?") }, text = { Text(message) },
            dismissButton = { TextButton({ confirm = false }) { Text("Отмена") } },
            confirmButton = {
                TextButton({
                    confirm = false
                    onDelete()
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
        )
    }
}
