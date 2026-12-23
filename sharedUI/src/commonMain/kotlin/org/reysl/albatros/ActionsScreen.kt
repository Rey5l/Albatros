package org.reysl.albatros

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

@Composable
internal fun ActionsScreen(
    goals: GoalStore,
    showCompleted: Boolean,
    onFilterChange: (Boolean) -> Unit,
    onComplete: (GoalActionItem, Boolean) -> Unit,
    onOpenGoal: (String) -> Unit,
    scroll: LazyListState,
    modifier: Modifier = Modifier,
) {
    val actions = remember(goals, showCompleted) { goals.actionsForActiveGoals(showCompleted) }
    Column(modifier) {
        ActionFilters(showCompleted, onFilterChange)
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            state = scroll,
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (actions.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Glyph("actions", teal, Modifier.size(44.dp))
                        Text(if (showCompleted) "Пока нет выполненных действий" else "Пока нет активных действий",
                            style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        Text(if (showCompleted) "Здесь появятся выполненные действия по активным целям."
                            else "Добавьте действие в одну из целей на вкладке «Моя жизнь».",
                            color = quiet, textAlign = TextAlign.Center)
                    }
                }
            }
            items(actions, key = { it.action.id }) { item ->
                ActionRow(item.action, "${item.goalTitle} · ${item.area.title}",
                    onComplete = { onComplete(item, it) }, onOpen = { onOpenGoal(item.goalId) }) {
                    Glyph("next", quiet, Modifier.size(36.dp).padding(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ActionFilters(showCompleted: Boolean, onFilterChange: (Boolean) -> Unit) {
    val labels = listOf("Активные", "Выполненные")
    val measure = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val longest = labels.maxOf { measure.measure(it, style).size.width }
        // Leave space for the selected segment's checkmark and horizontal padding.
        if (longest + with(androidx.compose.ui.platform.LocalDensity.current) { 52.dp.roundToPx() } <= constraints.maxWidth / 2) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                labels.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = showCompleted == (index == 1),
                        onClick = { onFilterChange(index == 1) },
                        shape = SegmentedButtonDefaults.itemShape(index, labels.size),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text(label) }
                }
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                labels.forEachIndexed { index, label ->
                    val selected = showCompleted == (index == 1)
                    FilterChip(selected, { onFilterChange(index == 1) }, label = { Text(label) },
                        leadingIcon = if (selected) ({ Glyph("check", LocalContentColor.current) }) else null)
                }
            }
        }
    }
}

@Composable
internal fun ActionRow(
    action: GoalAction,
    supportingText: String,
    onComplete: (Boolean) -> Unit,
    onOpen: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(action.isCompleted, onComplete, Modifier.semantics { contentDescription = action.title })
            val open = if (onOpen == null) Modifier else Modifier.clickable(
                role = Role.Button, onClickLabel = "Открыть цель", onClick = onOpen)
            Row(Modifier.weight(1f).then(open).heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(action.title, color = if (action.isCompleted) quiet else ink,
                        textDecoration = if (action.isCompleted) TextDecoration.LineThrough else TextDecoration.None)
                    if (supportingText.isNotEmpty()) {
                        Text(supportingText, style = MaterialTheme.typography.bodyMedium, color = quiet)
                    }
                }
                trailing()
            }
        }
    }
}
