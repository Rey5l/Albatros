package org.reysl.albatros

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
internal fun AuditForm(journal: LifeJournal, scroll: ScrollState, save: (List<AreaRating>) -> Unit) {
    val rows = journal.rows
    var index by rememberSaveable { mutableIntStateOf(0) }
    var scores by rememberSaveable { mutableStateOf(IntArray(rows.size)) }
    val row = rows[index]
    val ratings = rows.mapIndexed { i, item -> AreaRating(item.area.id, scores[i]) }
    val progress = journal.auditProgress(row.area.id, ratings)
    val last = index == rows.lastIndex
    LaunchedEffect(index) { scroll.scrollTo(0) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Сфера ${index + 1} из ${rows.size}", style = MaterialTheme.typography.labelLarge, color = quiet)
        LinearProgressIndicator({ (index + 1f) / rows.size }, Modifier.fillMaxWidth())
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AreaIcon(row.area.id)
        Text(row.area.title, style = MaterialTheme.typography.headlineMedium)
    }
    Text("Насколько вы довольны этой сферой сейчас?", style = MaterialTheme.typography.titleMedium)
    val columns = if (LocalDensity.current.fontScale > 1.5f) 3 else 5
    Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..10).chunked(columns).forEach { values ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (value in values) {
                    val active = scores[index] == value
                    Surface(
                        selected = active,
                        onClick = { scores = scores.copyOf().also { it[index] = value } },
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp).semantics { role = Role.RadioButton },
                        shape = MaterialTheme.shapes.medium,
                        color = if (active) teal else MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = if (active) MaterialTheme.colorScheme.onPrimary else ink,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(value.toString(), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                repeat(columns - values.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Совсем не устраивает", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = quiet)
        Text("Всё устраивает", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = quiet, textAlign = TextAlign.End)
    }
    Panel {
        progress.previousScore?.let { previous ->
            Text("В прошлом аудите: $previous из 10", color = quiet)
            progress.changeLabel?.let { Text("Изменение: $it") }
            HorizontalDivider()
        }
        Text("Средняя оценка: ${progress.averageLabel ?: "—"}", style = MaterialTheme.typography.titleMedium, color = teal)
    }
    ActionButton(if (last) "Завершить аудит" else "Далее", scores[index] != 0) {
        if (last) save(ratings) else index++
    }
    if (index > 0) TextButton({ index-- }, Modifier.fillMaxWidth()) { Text("Назад") }
}
