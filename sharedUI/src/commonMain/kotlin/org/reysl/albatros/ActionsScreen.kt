package org.reysl.albatros

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

@Composable
internal fun ActionsScreen(
    goals: GoalStore,
    showCompleted: Boolean,
    onFilterChange: (Boolean) -> Unit,
    onComplete: (GoalActionItem, Boolean) -> Unit,
    onOpenGoal: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val actions = remember(goals, showCompleted) { goals.actionsForActiveGoals(showCompleted) }
    Column(modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
        Copy("Действия", 30, ink, true)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionFilter("Активные", !showCompleted, Modifier.weight(1f)) { onFilterChange(false) }
            ActionFilter("Выполненные", showCompleted, Modifier.weight(1f)) { onFilterChange(true) }
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (actions.isEmpty()) {
                item {
                    Copy(
                        if (showCompleted) "Пока нет выполненных действий." else "Пока нет активных действий.",
                        16,
                        quiet,
                    )
                }
            }
            items(actions, key = { it.action.id }) { item ->
                ActionListRow(item, { onComplete(item, it) }, { onOpenGoal(item.goalId) })
            }
        }
    }
}

@Composable
private fun ActionFilter(title: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(15.dp))
            .background(if (selected) mint else Color.White)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Copy(title, 14, if (selected) teal else quiet, true)
    }
}

@Composable
private fun ActionListRow(item: GoalActionItem, onComplete: (Boolean) -> Unit, onOpenGoal: () -> Unit) {
    val action = item.action
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = action.isCompleted,
            onCheckedChange = onComplete,
            modifier = Modifier.semantics { contentDescription = action.title },
        )
        Row(
            Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "Открыть цель", onClick = onOpenGoal)
                .heightIn(min = 64.dp).padding(end = 14.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = action.title,
                    color = if (action.isCompleted) quiet else ink,
                    textDecoration = if (action.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                )
                Copy("${item.goalTitle} · ${item.area.title}", 13, quiet)
            }
            Glyph("next", quiet, Modifier.size(14.dp))
        }
    }
}
