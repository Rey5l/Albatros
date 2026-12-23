package org.reysl.albatros

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp

@Composable
internal fun ItemEditor(
    area: LifeArea,
    goal: Goal?,
    action: GoalAction?,
    isAction: Boolean,
    onCancel: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    val originalTitle = if (isAction) action?.title else goal?.title
    val originalDescription = if (isAction) action?.descriptionText else goal?.descriptionText
    var title by rememberSaveable { mutableStateOf(originalTitle.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(originalDescription.orEmpty()) }
    val editing = originalTitle != null
    val valid = if (isAction) isValidActionTitle(title) else isValidGoalTitle(title)

    Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val heading = if (isAction) {
                if (editing) "Редактировать действие" else "Новое действие"
            } else {
                if (editing) "Редактировать цель" else "Новая цель"
            }
            Text(heading, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            IconButton(onCancel, Modifier.semantics { contentDescription = "Отмена" }) { Glyph("close", ink) }
        }
        Text(if (isAction) "Цель: ${goal?.title}" else "Сфера жизни: ${area.title}", color = quiet)
        OutlinedTextField(
            value = title, onValueChange = { title = it },
            label = { Text(if (isAction) "Название действия" else "Название цели") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
        )
        OutlinedTextField(
            value = description, onValueChange = { description = it },
            label = { Text("Описание (необязательно)") },
            minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        val confirm = if (editing) "Сохранить" else if (isAction) "Добавить действие" else "Создать цель"
        ActionButton(confirm, valid) { onSave(title, description) }
        Spacer(Modifier.height(8.dp))
    }
}
