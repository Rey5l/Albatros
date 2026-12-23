package org.reysl.albatros

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

private enum class Screen(val title: String? = null) {
    LIFE, ACTIONS("Действия"), ALL("Все сферы и оценки"),
    AREA("Сфера жизни"), GOAL("Цель"), AUDIT("Еженедельный аудит"),
}

private enum class Editor { NEW_GOAL, EDIT_GOAL, ACTION }

private val lightColors = lightColorScheme(
    primary = Color(0xFF005248), onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F1E9), onPrimaryContainer = Color(0xFF003B34),
    secondary = Color(0xFF415F57), secondaryContainer = Color(0xFFD8F1E9), onSecondaryContainer = Color(0xFF003B34),
    tertiary = Color(0xFFA24135), surface = Color(0xFFF9F8F4), onSurface = Color(0xFF202C28),
    onSurfaceVariant = Color(0xFF50625B), surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEDF2EF), surfaceContainerHigh = Color(0xFFE6EEEA),
    outline = Color(0xFF6D7E77), outlineVariant = Color(0xFFBECBC5),
)
private val darkColors = darkColorScheme(
    primary = Color(0xFF78D8C6), onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF154C44), onPrimaryContainer = Color(0xFFADFAEA),
    secondary = Color(0xFFB4CCC3), secondaryContainer = Color(0xFF154C44), onSecondaryContainer = Color(0xFFADFAEA),
    tertiary = Color(0xFFFFB4A7), surface = Color(0xFF101513), onSurface = Color(0xFFE0EAE5),
    onSurfaceVariant = Color(0xFFBACBC3), surfaceContainerLow = Color(0xFF1B2421),
    surfaceContainer = Color(0xFF202D29), surfaceContainerHigh = Color(0xFF293731),
    outline = Color(0xFF889C94), outlineVariant = Color(0xFF42554D),
)

@Composable
internal fun ActionButton(title: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = enabled) {
        Text(title, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
internal fun SectionTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge)
}

@Composable
internal fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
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
    var path by rememberSaveable { mutableStateOf(listOf(Screen.LIFE)) }
    val screen = path.last()
    var showCompleted by rememberSaveable { mutableStateOf(false) }
    var areaId by rememberSaveable { mutableStateOf("") }
    var goalId by rememberSaveable { mutableStateOf("") }
    var editor by rememberSaveable { mutableStateOf<Editor?>(null) }
    var actionId by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedGoal = goals.goal(goalId)
    val selectedArea = journal.rows.firstOrNull { it.area.id == areaId }
    val lifeScroll = rememberScrollState()
    val allScroll = rememberScrollState()
    val areaScroll = key(areaId) { rememberScrollState() }
    val goalScroll = key(goalId) { rememberScrollState() }
    val actionsScroll = androidx.compose.foundation.lazy.rememberLazyListState()
    fun back() {
        if (path.size > 1) path = path.dropLast(1)
    }
    fun openArea(row: AreaScore) {
        areaId = row.area.id
        path = path + Screen.AREA
    }
    fun openGoal(id: String) {
        goalId = id
        path = path + Screen.GOAL
    }

    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = path.size > 1 && editor == null, onBackCompleted = ::back)

    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColors else lightColors) {
        Scaffold(
            containerColor = paper, contentColor = ink,
            topBar = {
                if (screen.title != null) TopAppBar(
                    title = { Text(screen.title, style = if (path.size == 1) MaterialTheme.typography.headlineMedium
                        else MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        if (path.size > 1) {
                            val audit = screen == Screen.AUDIT
                            IconButton(onClick = ::back, modifier = Modifier.semantics {
                                contentDescription = if (audit) "Закрыть" else "Назад"
                            }) { Glyph(if (audit) "close" else "back", ink, Modifier.size(24.dp)) }
                        }
                    },
                    actions = {
                        if (screen == Screen.GOAL && selectedGoal != null) {
                            GoalMenu(selectedGoal, onEdit = { editor = Editor.EDIT_GOAL }, onDelete = {
                                onUpdateGoals { it.removeGoal(goalId) }
                                back()
                            })
                        }
                    },
                )
            },
            bottomBar = {
                if (path.size == 1) {
                    NavigationBar {
                        for (tab in listOf(Screen.LIFE, Screen.ACTIONS)) {
                            val life = tab == Screen.LIFE
                            NavigationBarItem(
                                selected = tab == screen, onClick = { path = listOf(tab) },
                                icon = { Glyph(if (life) "life" else "actions", LocalContentColor.current, Modifier.size(24.dp)) },
                                label = { Text(if (life) "Моя жизнь" else "Действия") },
                                colors = NavigationBarItemDefaults.colors(selectedTextColor = teal),
                            )
                        }
                    }
                }
            },
        ) { insets ->
            Box(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets), contentAlignment = Alignment.TopCenter) {
                val body = Modifier.widthIn(max = 640.dp).fillMaxSize().padding(horizontal = 16.dp)
                if (screen == Screen.ACTIONS) {
                    ActionsScreen(goals, showCompleted, { showCompleted = it }, { item, completed ->
                        onUpdateGoals { it.setActionCompleted(item.goalId, item.action.id, completed) }
                    }, ::openGoal, actionsScroll, body)
                } else {
                    val scroll = when (screen) {
                        Screen.LIFE -> lifeScroll
                        Screen.ALL -> allScroll
                        Screen.AREA -> areaScroll
                        Screen.GOAL -> goalScroll
                        else -> rememberScrollState()
                    }
                    Column(body.verticalScroll(scroll).padding(top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        when (screen) {
                            Screen.LIFE -> LifeOverview(journal, date, ::openArea,
                                onAll = { path = path + Screen.ALL }, onAudit = { path = path + Screen.AUDIT })
                            Screen.ALL -> {
                                Text(if (journal.isExample) "Пример оценок · шкала от 1 до 10"
                                    else "Последний аудит · ${date(journal.lastAuditMillis)}", color = quiet)
                                AreaList(journal.rows, ::openArea)
                            }
                            Screen.AREA -> selectedArea?.let { row ->
                                AreaDetails(row, journal.history(row.area.id).sortedBy { it.atMillis },
                                    goals.goalsIn(row.area.id), date, onCreateGoal = { editor = Editor.NEW_GOAL },
                                    onOpenGoal = { openGoal(it.id) }, onAudit = { path = path + Screen.AUDIT })
                            }
                            Screen.GOAL -> selectedGoal?.let { goal ->
                                GoalDetails(goal, journal.rows.first { it.area.id == goal.areaId }.area,
                                    onAddAction = {
                                        actionId = null
                                        editor = Editor.ACTION
                                    },
                                    onEditAction = {
                                        actionId = it.id
                                        editor = Editor.ACTION
                                    },
                                    onComplete = { action, done -> onUpdateGoals { it.setActionCompleted(goal.id, action.id, done) } },
                                    onDeleteAction = { action -> onUpdateGoals { it.removeAction(goal.id, action.id) } },
                                    onAchieved = { done -> onUpdateGoals { it.setGoalAchieved(goal.id, done) } })
                            }
                            Screen.AUDIT -> AuditForm(journal, scroll) { ratings ->
                                onSave(journal.record(now(), ratings).encode())
                                path = listOf(Screen.LIFE)
                            }
                            Screen.ACTIONS -> Unit
                        }
                    }
                }
            }
        }

        editor?.let { mode ->
            ModalBottomSheet(onDismissRequest = { editor = null }, sheetState = rememberBottomSheetState(
                initialValue = SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)),
                containerColor = paper) {
                val goal = if (mode == Editor.NEW_GOAL) null else selectedGoal
                val action = goal?.actions?.firstOrNull { it.id == actionId }
                val editingAction = mode == Editor.ACTION
                val area = if (goal != null) journal.rows.first { it.area.id == goal.areaId } else selectedArea
                if (area != null && (mode == Editor.NEW_GOAL || goal != null)) {
                    ItemEditor(area.area, goal, if (editingAction) action else null, editingAction,
                        onCancel = { editor = null }) { title, description ->
                        if (editor == mode) {
                            onUpdateGoals {
                                when (mode) {
                                    Editor.NEW_GOAL -> it.add(area.area, title, description)
                                    Editor.EDIT_GOAL -> it.editGoal(goalId, title, description)
                                    Editor.ACTION -> if (action == null) it.addAction(goalId, title, description)
                                        else it.editAction(goalId, action.id, title, description)
                                }
                            }
                            editor = null
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LifeOverview(journal: LifeJournal, date: (Long) -> String, onArea: (AreaScore) -> Unit,
                         onAll: () -> Unit, onAudit: () -> Unit) {
    Panel {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("${journal.rows.size} сфер", style = MaterialTheme.typography.labelLarge, color = quiet)
            Text(if (journal.isExample) "Пример оценок" else date(journal.lastAuditMillis),
                style = MaterialTheme.typography.bodyMedium, color = quiet)
        }
        LifeWheel(journal)
        if (journal.rows.first().previous != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Legend("Текущий баланс", teal)
                Legend("Прошлый аудит", coral, dashed = true)
            }
        }
        ActionButton("Пройти аудит", onClick = onAudit)
    }
    SectionTitle("Фокусные сферы")
    AreaList(journal.focus, onArea)
    OutlinedButton(onAll, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Все сферы и оценки") }
}

@Composable
private fun Legend(label: String, color: Color, dashed: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(20.dp, 3.dp)) {
            drawLine(color, Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 2.dp.toPx(),
                pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null)
        }
        Text(label, style = MaterialTheme.typography.bodySmall, color = quiet)
    }
}

@Composable
internal fun AreaIcon(id: String) {
    Surface(shape = MaterialTheme.shapes.medium, color = mint) {
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            Glyph(id, MaterialTheme.colorScheme.onPrimaryContainer, Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun AreaList(rows: List<AreaScore>, onClick: (AreaScore) -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column {
            rows.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider(Modifier.padding(start = 72.dp))
                ListItem(
                    onClick = { onClick(row) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = { AreaIcon(row.area.id) },
                    supportingContent = { Text(row.area.prompt) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${row.score} / 10", color = teal, style = MaterialTheme.typography.titleSmall)
                                if (row.previous != null) Text(row.changeLabel, color = quiet,
                                    modifier = Modifier.semantics { contentDescription = "Изменение: ${row.changeLabel}" })
                            }
                            Glyph("next", quiet, Modifier.size(18.dp))
                        }
                    },
                ) { Text(row.area.title, style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}
