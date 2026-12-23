package org.reysl.albatros

data class LifeArea(val id: String, val title: String, val prompt: String)

internal val lifeAreas = listOf(
    LifeArea("confidence", "Уверенность", "Вера в свои решения"),
    LifeArea("money", "Деньги", "Спокойствие за будущее"),
    LifeArea("growth", "Саморазвитие", "Время для нового"),
    LifeArea("family", "Семья", "Тепло и поддержка близких"),
    LifeArea("creativity", "Творчество", "Свобода выражать себя"),
    LifeArea("health", "Здоровье", "Больше энергии каждый день"),
    LifeArea("freedom", "Независимость", "Свобода выбирать свой путь"),
    LifeArea("love", "Любовь", "Близость и взаимность"),
    LifeArea("beauty", "Красота", "Забота о себе"),
    LifeArea("work", "Работа", "Смысл в том, что я делаю"),
    LifeArea("friends", "Друзья", "Время друг для друга"),
    LifeArea("activity", "Активная жизнь", "Движение и впечатления"),
)
private val example = listOf(8, 4, 7, 8, 6, 4, 7, 8, 6, 7, 7, 5)

data class AreaRating(val areaId: String, val score: Int)
data class RatingPoint(val atMillis: Long, val score: Int)
data class AuditProgress(val previousScore: Int?, val changeLabel: String?, val averageLabel: String?)

data class AreaScore(val area: LifeArea, val score: Int, val previous: Int?) {
    val changeLabel: String get() = previous?.let { delta(score - it) }.orEmpty()
}

private data class Audit(val atMillis: Long, val scores: Map<String, Int>)
private fun delta(value: Int) = when {
    value > 0 -> "+$value"
    value < 0 -> "−${-value}"
    else -> "0"
}

private fun averageLabel(scores: Collection<Int>): String {
    val tenths = (scores.sum() * 10 + scores.size / 2) / scores.size
    return "${tenths / 10},${tenths % 10}"
}

class LifeJournal private constructor(private val audits: List<Audit>) {
    constructor(stored: String) : this(stored.lineSequence().mapNotNull(::decode).toList())

    val isExample = audits.isEmpty()
    val lastAuditMillis: Long = audits.lastOrNull()?.atMillis ?: 0L
    val rows = lifeAreas.mapIndexed { index, area ->
        AreaScore(area, audits.lastOrNull()?.scores?.getValue(area.id) ?: example[index],
            audits.getOrNull(audits.size - 2)?.scores?.getValue(area.id))
    }
    val focus = rows.sortedBy { it.score }.take(2)
    val balanceLabel = averageLabel(rows.map { it.score })

    fun auditProgress(areaId: String, ratings: List<AreaRating>): AuditProgress {
        val scores = ratings.associate { it.areaId to it.score }.filterValues { it in 1..10 }
        val rated = lifeAreas.mapNotNull { scores[it.id] }
        val previous = audits.lastOrNull()?.scores?.get(areaId)
        val current = scores[areaId]
        return AuditProgress(
            previousScore = previous,
            changeLabel = if (previous != null && current != null) delta(current - previous) else null,
            averageLabel = if (rated.isEmpty()) null else averageLabel(rated),
        )
    }

    fun history(areaId: String): List<RatingPoint> = audits.asReversed().mapNotNull { audit ->
        audit.scores[areaId]?.let { RatingPoint(audit.atMillis, it) }
    }

    fun record(atMillis: Long, ratings: List<AreaRating>): LifeJournal {
        val scores = ratings.associate { it.areaId to it.score }
        require(atMillis > 0 && ratings.size == lifeAreas.size && valid(scores))
        return LifeJournal(audits + Audit(atMillis, scores))
    }

    fun encode(): String = audits.joinToString("\n") { audit ->
        audit.atMillis.toString() + "|" + lifeAreas.joinToString(",") { area ->
            "${area.id}=${audit.scores.getValue(area.id)}"
        }
    }

    private companion object {
        fun valid(scores: Map<String, Int>) =
            scores.size == lifeAreas.size && lifeAreas.all { scores[it.id] in 1..10 }

        fun decode(line: String): Audit? {
            val timestamp = line.substringBefore('|').toLongOrNull() ?: return null
            val entries = line.substringAfter('|', "").split(',')
            if (timestamp <= 0 || entries.size != lifeAreas.size) return null
            val scores = entries.associate { entry ->
                val score = entry.substringAfter('=', "").toIntOrNull() ?: return null
                entry.substringBefore('=') to score
            }
            return if (valid(scores)) Audit(timestamp, scores) else null
        }
    }
}
