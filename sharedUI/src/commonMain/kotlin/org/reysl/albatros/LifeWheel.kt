package org.reysl.albatros

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.*

internal val ink @Composable get() = MaterialTheme.colorScheme.onSurface
internal val quiet @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val teal @Composable get() = MaterialTheme.colorScheme.primary
internal val mint @Composable get() = MaterialTheme.colorScheme.primaryContainer
internal val paper @Composable get() = MaterialTheme.colorScheme.surface
internal val coral @Composable get() = MaterialTheme.colorScheme.tertiary

private val washes = listOf(0xFFF4E4C9, 0xFFEDEDD1, 0xFFDCECD8, 0xFFD5E9E1,
    0xFFD9EBEE, 0xFFDFE5F0, 0xFFEAE3EF, 0xFFF1DFE8, 0xFFF3DFDA, 0xFFF1E2D2,
    0xFFF0E6D8, 0xFFE8E8CF).map { Color(it) }

@Composable
internal fun LifeWheel(journal: LifeJournal) {
    val measure = rememberTextMeasurer()
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val rows = journal.rows
    val hasPrevious = rows.first().previous != null
    Canvas(Modifier.fillMaxWidth().height(240.dp).semantics {
        contentDescription = "Колесо баланса, ${rows.size} сфер, средняя оценка ${journal.balanceLabel} из 10"
    }) {
        val c = center
        val radius = min(size.width * .269f, size.height * .397f)
        fun point(i: Int, r: Float): Offset {
            val a = 2 * PI * i / rows.size - PI / 2
            return c + Offset(cos(a).toFloat() * r, sin(a).toFloat() * r)
        }
        val step = 360f / rows.size
        rows.forEachIndexed { i, _ ->
            drawArc(washes[i].copy(alpha = if (isDark) .16f else 1f), -90f + (i - .5f) * step, step, true,
                c - Offset(radius, radius), Size(radius * 2, radius * 2))
        }
        for (ring in 1..10) drawCircle(colors.primary.copy(alpha = if (ring == 10) .24f else .10f),
            radius * ring / 10f, c, style = Stroke(.65.dp.toPx()))
        rows.indices.forEach { drawLine(colors.primary.copy(alpha = .14f), c, point(it, radius), .7.dp.toPx()) }
        fun trace(previous: Boolean) {
            val points = rows.mapIndexed { i, row -> point(i, radius * (if (previous) row.previous!! else row.score) / 10f) }
            val path = Path().apply {
                moveTo(points[0].x, points[0].y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            if (!previous) drawPath(path, colors.primary.copy(alpha = .13f))
            val color = if (previous) colors.tertiary else colors.primary
            drawPath(path, color, style = Stroke(if (previous) 1.6.dp.toPx() else 2.dp.toPx(),
                join = StrokeJoin.Round, pathEffect = if (previous) PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())) else null))
            if (!previous) points.forEach { drawCircle(color, 2.4.dp.toPx(), it) }
        }
        if (hasPrevious) trace(true)
        trace(false)
        val average = measure.measure(journal.balanceLabel, TextStyle(color = colors.onSurface, fontSize = min(24.dp.toPx(), radius * .28f).toSp(),
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold))
        drawRoundRect(colors.surfaceContainerLow.copy(alpha = .95f), Offset(c.x - average.size.width / 2f - 3.dp.toPx(), c.y - average.size.height / 2f),
            Size(average.size.width + 6.dp.toPx(), average.size.height.toFloat()), androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
        drawText(average, topLeft = Offset(c.x - average.size.width / 2f, c.y - average.size.height / 2f))
        rows.forEachIndexed { i, row ->
            val p = point(i, radius + 8.dp.toPx())
            val label = measure.measure(row.area.title, TextStyle(color = colors.onSurfaceVariant, fontSize = min(12.dp.toPx(), size.width / 28f).toSp()))
            val dx = (p.x - c.x) / radius
            val left = when { dx > .2f -> p.x; dx < -.2f -> p.x - label.size.width; else -> p.x - label.size.width / 2f }
            drawText(label, topLeft = Offset(left.coerceIn(0f, (size.width - label.size.width).coerceAtLeast(0f)),
                (p.y - label.size.height / 2f).coerceIn(0f, (size.height - label.size.height).coerceAtLeast(0f))))
        }
    }
}

private val symbols = mapOf(
    "health" to "M20.8 4.7a5.5 5.5 0 0 0-7.8 0L12 5.8l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.8-8.5a5.5 5.5 0 0 0 0-7.8z",
    "money" to "M20 8H5a2 2 0 0 1 0-4h13v4M4 7v12h17V8H6M16 12h5v4h-5z",
    "actions" to "M9 6h12M9 12h12M9 18h12M2 5l1 1 3-3M2 11l1 1 3-3M2 17l1 1 3-3",
    "life" to "M12 2a10 10 0 1 0 .01 0M12 2v20M2 12h20M5 5l14 14M19 5L5 19",
    "next" to "M9 5l7 7-7 7",
    "back" to "M20 12H4M12 4l-8 8 8 8",
    "close" to "M6 6l12 12M18 6L6 18",
    "check" to "M4 13l5 5L20 6",
    "more" to "M12 5v.1M12 12v.1M12 19v.1",
    "growth" to "M3 19l6-8 5 4 7-11M15 4h6v6",
    "confidence" to "M12 2l8 3v6c0 5-4 8-8 11-4-3-8-6-8-11V5zM8 11l3 3 5-6",
    "work" to "M3 8h18v12H3zM8 8V5h8v3M3 12c6 4 12 4 18 0",
    "family" to "M2 11l10-8 10 8M5 10v11h14V10M10 21v-7h4v7",
    "creativity" to "M4 20l5-1L21 7l-4-4L5 15zM14 6l4 4",
    "freedom" to "M3 10l18-7-7 18-3-8z",
    "beauty" to "M12 2l2.5 7.5L22 12l-7.5 2.5L12 22l-2.5-7.5L2 12l7.5-2.5z",
    "friends" to "M8 4a3 3 0 1 0 .01 0M16 6a2.5 2.5 0 1 0 .01 0M2 20v-2a6 6 0 0 1 12 0v2M16 14a5 5 0 0 1 5 5",
    "activity" to "M2 13h5l3-9 4 16 3-7h5",
)

@Composable
internal fun Glyph(id: String, color: Color, modifier: Modifier = Modifier.size(20.dp)) {
    val path = remember(id) { PathParser().parsePathString(symbols[if (id == "love") "health" else id] ?: symbols.getValue("life")).toPath() }
    Canvas(modifier) {
        withTransform({ scale(size.width / 24f, size.height / 24f, Offset.Zero) }) {
            drawPath(path, color, style = Stroke(if (id == "more") 4f else 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
