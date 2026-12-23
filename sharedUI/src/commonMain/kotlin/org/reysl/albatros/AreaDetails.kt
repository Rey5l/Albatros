package org.reysl.albatros

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

@Composable
internal fun AreaDetails(
    row: AreaScore,
    history: List<RatingPoint>,
    goals: List<Goal>,
    date: (Long) -> String,
    onCreateGoal: () -> Unit,
    onOpenGoal: (Goal) -> Unit,
    onAudit: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        AreaIcon(row.area.id)
        Column {
            Text(row.area.title, style = MaterialTheme.typography.headlineMedium)
            Text(row.area.prompt, color = quiet)
        }
    }
    Panel {
        Text(if (history.isEmpty()) "Пример оценки" else "Текущая оценка", style = MaterialTheme.typography.bodyMedium, color = quiet)
        Text("${row.score} из 10", style = MaterialTheme.typography.headlineLarge, color = teal)
        if (row.previous != null) Text("К прошлому аудиту: ${row.changeLabel}", color = quiet)
        HorizontalDivider()
        Text("История оценок", style = MaterialTheme.typography.titleMedium)
        if (history.isEmpty()) {
            Text("После первого аудита здесь появится ваша оценка.", color = quiet)
        } else {
            RatingChart(history, date)
        }
        TextButton(onAudit, Modifier.fillMaxWidth()) { Text("Пройти аудит") }
    }
    SectionTitle("Цели в этой сфере")
    if (goals.isEmpty()) Text("В этой сфере пока нет целей.", color = quiet)
    goals.forEach { goal ->
        Card(onClick = { onOpenGoal(goal) }, shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(goal.title, style = MaterialTheme.typography.titleMedium)
                    val progress = goal.progress
                    Text(if (progress.total == 0) "Нет действий" else "Выполнено ${progress.completed} из ${progress.total}",
                        style = MaterialTheme.typography.bodyMedium, color = quiet)
                    if (goal.isAchieved) Text("Цель достигнута", style = MaterialTheme.typography.labelLarge, color = teal)
                    if (progress.total > 0) LinearProgressIndicator({ progress.fraction.toFloat() }, Modifier.fillMaxWidth())
                }
                Glyph("next", quiet)
            }
        }
    }
    ActionButton("Создать цель", onClick = onCreateGoal)
}

@Composable
private fun RatingChart(history: List<RatingPoint>, date: (Long) -> String) {
    val lineColor = teal
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val first = history.first().atMillis
    val duration = history.last().atMillis - first
    val firstDate = date(first)
    val lastDate = date(history.last().atMillis)
    val axisScores = listOf(10, 5, 1)
    Column(Modifier.clearAndSetSemantics {
        contentDescription = history.joinToString(". ") { "${date(it.atMillis)}, ${it.score} из 10" }
    }) {
        Row(Modifier.height(132.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.width(24.dp).fillMaxHeight(), horizontalAlignment = Alignment.End) {
                Text("10", style = MaterialTheme.typography.labelMedium, color = quiet)
                Spacer(Modifier.weight(5f))
                Text("5", style = MaterialTheme.typography.labelMedium, color = quiet)
                Spacer(Modifier.weight(4f))
                Text("1", style = MaterialTheme.typography.labelMedium, color = quiet)
            }
            Canvas(Modifier.weight(1f).fillMaxHeight()) {
                val inset = 8.dp.toPx()
                val plotWidth = (size.width - 2 * inset).coerceAtLeast(0f)
                fun y(score: Int) = inset + (10 - score) / 9f * (size.height - 2 * inset)

                axisScores.forEach { score ->
                    drawLine(gridColor, Offset(0f, y(score)), Offset(size.width, y(score)), 1.dp.toPx())
                }
                val points = history.map { point ->
                    val fraction = if (duration == 0L) 0.5f else (point.atMillis - first).toFloat() / duration
                    Offset(inset + fraction * plotWidth, y(point.score))
                }
                for (index in 1 until points.size) {
                    drawLine(lineColor, points[index - 1], points[index], 2.dp.toPx(), cap = StrokeCap.Round)
                }
                points.forEach { drawCircle(lineColor, radius = 3.5.dp.toPx(), center = it) }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 32.dp, top = 4.dp),
            horizontalArrangement = if (firstDate == lastDate) Arrangement.Center else Arrangement.SpaceBetween,
        ) {
            Text(firstDate, style = MaterialTheme.typography.labelMedium, color = quiet)
            if (firstDate != lastDate) Text(lastDate, style = MaterialTheme.typography.labelMedium, color = quiet)
        }
    }
}
