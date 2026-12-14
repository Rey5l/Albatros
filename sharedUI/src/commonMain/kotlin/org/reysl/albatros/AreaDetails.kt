package org.reysl.albatros

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp

private val cardShape = RoundedCornerShape(20.dp)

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
    AreaIcon(row.area.id)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Copy(row.area.title, 28, ink, true)
        Copy(row.area.prompt, 15, quiet)
    }
    Column(
        Modifier.fillMaxWidth().background(Color.White, cardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Copy(if (history.isEmpty()) "Пример оценки" else "Текущая оценка", 13, quiet)
        Copy("${row.score} из 10", 28, teal, true)
        row.previous?.let { Copy("К прошлому аудиту  ${row.changeLabel}", 13, quiet) }
    }
    Column(
        Modifier.fillMaxWidth().background(Color.White, cardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Copy("История оценок", 18, ink, true)
        if (history.isEmpty()) {
            Copy("После первого аудита здесь появится ваша оценка.", 14, quiet)
        } else {
            RatingChart(history, date)
        }
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) { Copy("Цели в этой сфере", 18, ink, true) }
        TextButton(onCreateGoal) { Copy("Создать цель", 14, teal, true) }
    }
    if (goals.isEmpty()) Copy("В этой сфере пока нет целей.", 14, quiet)
    goals.forEach { goal ->
        Row(
            Modifier.fillMaxWidth().clip(cardShape).background(Color.White)
                .clickable(role = Role.Button) { onOpenGoal(goal) }.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Copy(goal.title, 16, ink, true)
                val progress = goal.progress
                val summary = if (progress.total == 0) "Нет действий" else "Выполнено ${progress.completed} из ${progress.total}"
                Copy(summary, 13, quiet)
            }
            Glyph("next", quiet, Modifier.size(14.dp))
        }
    }
    ActionButton("Пройти аудит", onClick = onAudit)
}

@Composable
private fun RatingChart(history: List<RatingPoint>, date: (Long) -> String) {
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
                Copy("10", 11, quiet)
                Spacer(Modifier.weight(5f))
                Copy("5", 11, quiet)
                Spacer(Modifier.weight(4f))
                Copy("1", 11, quiet)
            }
            Canvas(Modifier.weight(1f).fillMaxHeight()) {
                val inset = 8.dp.toPx()
                val plotWidth = (size.width - 2 * inset).coerceAtLeast(0f)
                fun y(score: Int) = inset + (10 - score) / 9f * (size.height - 2 * inset)

                axisScores.forEach { score ->
                    drawLine(mint, Offset(0f, y(score)), Offset(size.width, y(score)), 1.dp.toPx())
                }
                val points = history.map { point ->
                    val fraction = if (duration == 0L) 0.5f else (point.atMillis - first).toFloat() / duration
                    Offset(inset + fraction * plotWidth, y(point.score))
                }
                for (index in 1 until points.size) {
                    drawLine(teal, points[index - 1], points[index], 2.dp.toPx(), cap = StrokeCap.Round)
                }
                points.forEach { drawCircle(teal, radius = 3.5.dp.toPx(), center = it) }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 32.dp, top = 4.dp),
            horizontalArrangement = if (firstDate == lastDate) Arrangement.Center else Arrangement.SpaceBetween,
        ) {
            Copy(firstDate, 11, quiet)
            if (firstDate != lastDate) Copy(lastDate, 11, quiet)
        }
    }
}

@Composable
internal fun GoalBackButton(title: String = "К сфере", onBack: () -> Unit) {
    TextButton(onBack) { Copy("‹  $title", 14, teal) }
}

@Composable
internal fun GoalForm(area: LifeArea, goal: Goal? = null, onSave: (String, String) -> Unit) {
    var title by rememberSaveable(goal?.id) { mutableStateOf(goal?.title.orEmpty()) }
    var description by rememberSaveable(goal?.id) { mutableStateOf(goal?.descriptionText.orEmpty()) }
    Copy(if (goal == null) "Новая цель" else "Редактировать цель", 28, ink, true)
    OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Copy("Название цели") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
    )
    Copy("Сфера жизни", 13, quiet)
    Row(
        Modifier.fillMaxWidth().background(Color.White, cardShape).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AreaIcon(area.id)
        Copy(area.title, 16, ink, true)
    }
    OutlinedTextField(
        value = description,
        onValueChange = { description = it },
        label = { Copy("Описание (необязательно)") },
        minLines = 3,
        maxLines = 6,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
    )
    ActionButton(if (goal == null) "Создать цель" else "Сохранить", isValidGoalTitle(title)) {
        onSave(title, description)
    }
}
