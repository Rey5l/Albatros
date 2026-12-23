package org.reysl.albatros

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val round = RoundedCornerShape(20.dp)

@Composable
internal fun Copy(text: String, size: Int = 14, color: Color = ink, bold: Boolean = false) {
    Text(text, fontSize = size.sp, lineHeight = (size + 5).sp, color = color,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
}

@Composable
private fun Pill(text: String, tint: Color = mint) {
    Box(Modifier.background(tint, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Copy(text, 11, quiet)
    }
}

@Composable
internal fun ActionButton(title: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled,
        shape = RoundedCornerShape(15.dp), colors = ButtonDefaults.buttonColors(containerColor = teal)) {
        Text(title, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(
    stored: String,
    onSave: (String) -> Unit,
    goals: GoalStore,
    onUpdateGoals: ((GoalStore) -> GoalStore) -> Unit,
    now: () -> Long,
    date: (Long) -> String,
) {
    val journal = remember(stored) { LifeJournal(stored) }
    var tab by rememberSaveable { mutableStateOf("life") }
    var showCompletedActions by rememberSaveable { mutableStateOf(false) }
    var panel by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    var selectedGoal by rememberSaveable { mutableStateOf("") }
    var editingActionId by rememberSaveable { mutableStateOf<String?>(null) }
    var fromList by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    fun openArea(row: AreaScore, list: Boolean) {
        selected = row.area.id
        fromList = list
        panel = "area"
    }
    MaterialTheme(colorScheme = lightColorScheme(primary = teal, surface = Color.White,
        onSurface = ink, background = paper, onBackground = ink)) {
        Column(Modifier.fillMaxSize().background(paper).safeDrawingPadding()) {
            if (tab == "life") {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll).padding(horizontal = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Copy("ТВОЯ ТОЧКА ОПОРЫ", 10, quiet, true)
                        Copy("Жизнь в балансе", 30, ink, true)
                    }
                    Column(Modifier.fillMaxWidth().background(Color.White, round).padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Pill("${journal.rows.size} сфер", paper)
                            Copy(if (journal.isExample) "Пример оценок" else date(journal.lastAuditMillis), 12, quiet)
                        }
                        LifeWheel(journal)
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Legend(if (journal.isExample) "Пример баланса" else "Текущий баланс", teal)
                            if (journal.rows.first().previous != null) Legend("Прошлый аудит", coral)
                        }
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(color = mint)
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button) { panel = "audit" }.heightIn(min = 44.dp),
                            Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Copy("Пройти аудит", 14, teal, true)
                            Glyph("next", teal, Modifier.size(16.dp))
                        }
                    }
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Copy("Фокусные сферы", 21, ink, true)
                        Pill("${journal.focus.size} из ${journal.rows.size}")
                    }
                    journal.focus.forEach { row -> AreaRow(row) { openArea(row, false) } }
                    OutlinedButton({ panel = "all" }, Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Color(0xFFBCD2CA))) {
                        Copy("Все сферы и оценки", 14, teal, true)
                    }
                    Spacer(Modifier.height(2.dp))
                }
            } else {
                ActionsScreen(
                    goals = goals,
                    showCompleted = showCompletedActions,
                    onFilterChange = { showCompletedActions = it },
                    onComplete = { item, completed ->
                        onUpdateGoals { it.setActionCompleted(item.goalId, item.action.id, completed) }
                    },
                    onOpenGoal = { goalId ->
                        selectedGoal = goalId
                        panel = "goal"
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(color = Color(0xFFE6E8E1))
            Row(Modifier.fillMaxWidth().selectableGroup().padding(vertical = 6.dp)) {
                listOf("life" to "Моя жизнь", "actions" to "Действия").forEach { (id, name) ->
                    val active = tab == id
                    Column(Modifier.weight(1f).selectable(active, role = Role.Tab) { tab = id }.padding(3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.background(if (active) mint else Color.Transparent, RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 3.dp)) { Glyph(id, if (active) teal else quiet) }
                        Copy(name, 11, if (active) teal else quiet, active)
                    }
                }
            }
        }
        if (panel.isNotEmpty()) {
            ModalBottomSheet(onDismissRequest = { panel = "" }, sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
                containerColor = paper) {
                val sheetScroll = key(panel, selected, selectedGoal) { rememberScrollState() }
                Column(Modifier.fillMaxWidth().verticalScroll(sheetScroll).padding(start = 22.dp, end = 22.dp, bottom = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when (panel) {
                        "all" -> {
                            Copy("Все сферы и оценки", 25, ink, true)
                            Copy(if (journal.isExample) "Пример оценок · шкала от 1 до 10" else "Последний аудит · ${date(journal.lastAuditMillis)}", 13, quiet)
                            journal.rows.forEach { row -> AreaRow(row) { openArea(row, true) } }
                        }
                        "area" -> {
                            val row = journal.rows.first { it.area.id == selected }
                            TextButton({ panel = if (fromList) "all" else "" }) {
                                Copy(if (fromList) "‹  Все сферы" else "‹  Моя жизнь", 14, teal)
                            }
                            AreaDetails(
                                row = row,
                                history = journal.history(row.area.id).sortedBy { it.atMillis },
                                goals = goals.goalsIn(row.area.id),
                                date = date,
                                onCreateGoal = { panel = "newGoal" },
                                onOpenGoal = {
                                    selectedGoal = it.id
                                    panel = "goal"
                                },
                                onAudit = { panel = "audit" },
                            )
                        }
                        "newGoal" -> {
                            val area = journal.rows.first { it.area.id == selected }.area
                            GoalBackButton { panel = "area" }
                            GoalForm(area) { title, description ->
                                if (panel == "newGoal") {
                                    onUpdateGoals { it.add(area, title, description) }
                                    panel = "area"
                                }
                            }
                        }
                        "goal" -> {
                            val fromActions = tab == "actions"
                            val previousPanel = if (fromActions) "" else "area"
                            goals.goal(selectedGoal)?.let { goal ->
                                val area = journal.rows.first { it.area.id == goal.areaId }.area
                                GoalDetails(
                                    goal = goal,
                                    area = area,
                                    backTitle = if (fromActions) "К действиям" else "К сфере",
                                    onBack = { panel = previousPanel },
                                    onEditGoal = { panel = "editGoal" },
                                    onDeleteGoal = {
                                        onUpdateGoals { it.removeGoal(goal.id) }
                                        panel = previousPanel
                                    },
                                    onAddAction = {
                                        editingActionId = null
                                        panel = "action"
                                    },
                                    onEditAction = { action ->
                                        editingActionId = action.id
                                        panel = "action"
                                    },
                                    onComplete = { action, completed ->
                                        onUpdateGoals { it.setActionCompleted(goal.id, action.id, completed) }
                                    },
                                    onDeleteAction = { action ->
                                        onUpdateGoals { it.removeAction(goal.id, action.id) }
                                    },
                                    onAchieved = { achieved ->
                                        onUpdateGoals { it.setGoalAchieved(goal.id, achieved) }
                                    },
                                )
                            }
                        }
                        "editGoal" -> goals.goal(selectedGoal)?.let { goal ->
                            val area = journal.rows.first { it.area.id == goal.areaId }.area
                            GoalBackButton("К цели") { panel = "goal" }
                            GoalForm(area, goal) { title, description ->
                                if (panel == "editGoal") {
                                    onUpdateGoals { it.editGoal(goal.id, title, description) }
                                    panel = "goal"
                                }
                            }
                        }
                        "action" -> goals.goal(selectedGoal)?.let { goal ->
                            val action = goal.actions.firstOrNull { it.id == editingActionId }
                            TextButton({ panel = "goal" }) { Copy("‹  К цели", 14, teal) }
                            if (editingActionId == null || action != null) {
                                ActionForm(goal, action) { title, description ->
                                    if (panel == "action") {
                                        onUpdateGoals {
                                            if (action == null) it.addAction(goal.id, title, description)
                                            else it.editAction(goal.id, action.id, title, description)
                                        }
                                        panel = "goal"
                                    }
                                }
                            }
                        }
                        "audit" -> AuditForm(journal) { values ->
                            onSave(journal.record(now(), values).encode())
                            panel = ""
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Legend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(Modifier.size(10.dp, 3.dp).background(color, RoundedCornerShape(2.dp)))
        Copy(label, 11, quiet)
    }
}

@Composable
internal fun AreaIcon(id: String) {
    val olive = id == "money"
    Box(Modifier.size(43.dp).background(if (olive) Color(0xFFEDF1DF) else mint, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center) {
        Glyph(id, if (olive) Color(0xFF657D40) else teal, Modifier.size(21.dp))
    }
}

@Composable
private fun AreaRow(row: AreaScore, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(round).background(Color.White).clickable(role = Role.Button, onClick = onClick)
        .padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AreaIcon(row.area.id)
        Column(Modifier.weight(1f)) {
            Copy(row.area.title, 16, ink, true)
            Copy(row.area.prompt, 12, quiet)
        }
        Column(horizontalAlignment = Alignment.End) {
            Copy("${row.score} / 10", 14, teal, true)
            row.previous?.let { previous ->
                Copy("Δ ${row.changeLabel}", 12, if (row.score < previous) coral else quiet)
            }
        }
        Glyph("next", quiet, Modifier.size(12.dp))
    }
}

@Composable
private fun AuditForm(journal: LifeJournal, save: (List<AreaRating>) -> Unit) {
    val rows = journal.rows
    var index by rememberSaveable { mutableIntStateOf(0) }
    var scores by rememberSaveable { mutableStateOf(IntArray(rows.size)) }
    val row = rows[index]
    val ratings = rows.mapIndexed { i, item -> AreaRating(item.area.id, scores[i]) }
    val progress = journal.auditProgress(row.area.id, ratings)
    val last = index == rows.lastIndex
    Copy("Еженедельный аудит", 13, quiet, true)
    Copy("Время для себя", 28, ink, true)
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Pill("Сфера ${index + 1} из ${rows.size}")
        Spacer(Modifier.width(8.dp))
        Copy("Средняя оценка: ${progress.averageLabel ?: "—"}", 14, teal, true)
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AreaIcon(row.area.id)
        Copy(row.area.title, 23, ink, true)
    }
    Copy("Насколько вы довольны этой сферой сейчас?", 16)
    (0..1).forEach { group ->
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            (1..5).forEach { column ->
                val value = group * 5 + column
                val active = scores[index] == value
                Box(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(13.dp))
                    .background(if (active) teal else Color.White)
                    .selectable(active, role = Role.RadioButton) { scores = scores.copyOf().also { it[index] = value } },
                    contentAlignment = Alignment.Center) { Copy(value.toString(), 16, if (active) Color.White else ink, true) }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) { Copy("Совсем не устраивает", 11, quiet); Copy("Всё устраивает", 11, quiet) }
    progress.previousScore?.let { previous ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill("В прошлом аудите: $previous из 10", Color.White)
            progress.changeLabel?.let { Pill("Изменение: $it") }
        }
    }
    ActionButton(if (last) "Завершить аудит" else "Далее", scores[index] != 0) {
        if (last) save(ratings) else index++
    }
    if (index > 0) TextButton({ index-- }) { Copy("Назад", 14, teal) }
}
