package org.reysl.albatros

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LifeJournalTest {
    @Test
    fun firstAuditAveragesOnlyRatedAreasAndIgnoresExampleScores() {
        val journal = LifeJournal("")
        val ratings = journal.rows.map { AreaRating(it.area.id, 0) }.toMutableList()
        val firstArea = ratings.first().areaId
        assertEquals(AuditProgress(null, null, null), journal.auditProgress(firstArea, ratings))

        ratings[0] = ratings[0].copy(score = 8)
        assertEquals(AuditProgress(null, null, "8,0"), journal.auditProgress(firstArea, ratings))
        ratings[1] = ratings[1].copy(score = 5)
        assertEquals("6,5", journal.auditProgress(firstArea, ratings).averageLabel)
        ratings[0] = ratings[0].copy(score = 6)
        assertEquals("5,5", journal.auditProgress(firstArea, ratings).averageLabel)
        assertTrue(journal.history(firstArea).isEmpty())
    }

    @Test
    fun auditComparesWithLastSavedScoreAndMatchesTheFinalWheelAverage() {
        val journal = LifeJournal("")
        val first = journal.record(1000, journal.rows.map { AreaRating(it.area.id, 3) })
        val last = first.record(2000, first.rows.map { AreaRating(it.area.id, if (it.area.id == "health") 6 else 5) })
        val restored = LifeJournal(last.encode())
        val otherAreas = restored.rows.filter { it.area.id != "health" }.map { AreaRating(it.area.id, 7) }
        fun progress(score: Int) = restored.auditProgress("health", otherAreas + AreaRating("health", score))

        assertEquals(AuditProgress(6, null, "7,0"), progress(0))
        assertEquals(AuditProgress(6, "+3", "7,2"), progress(9))
        assertEquals(AuditProgress(6, "0", "6,9"), progress(6))
        assertEquals(AuditProgress(6, "−2", "6,8"), progress(4))

        val saved = restored.record(3000, otherAreas + AreaRating("health", 4))
        assertEquals(saved.balanceLabel, progress(4).averageLabel)
        assertEquals(saved.rows.first { it.area.id == "health" }.changeLabel, progress(4).changeLabel)
    }

    @Test
    fun exampleNeverBecomesAPreviousRating() {
        val empty = LifeJournal("")
        assertEquals(12, empty.rows.map { it.area.id }.distinct().size)
        assertTrue(empty.isExample)
        assertTrue(empty.history("money").isEmpty())
        val first = empty.record(1000, empty.rows.map { AreaRating(it.area.id, 5) })
        assertFalse(first.isExample)
        assertEquals("5,0", first.balanceLabel)
        assertTrue(first.rows.all { it.previous == null })
    }

    @Test
    fun storedAuditsRetainDatesDeltasAndFocusInWheelOrderOnTies() {
        val journal = LifeJournal("")
        val first = journal.record(1000, journal.rows.map { AreaRating(it.area.id, 5) })
        val next = first.record(2000, first.rows.reversed().map {
            AreaRating(it.area.id, if (it.area.id == "health") 3 else 7)
        })
        val restored = LifeJournal(next.encode())
        assertEquals(listOf("health", "confidence"), restored.focus.map { it.area.id })
        assertEquals("−2", restored.focus.first().changeLabel)
        assertEquals("+2", restored.focus.last().changeLabel)
        assertEquals("6,7", restored.balanceLabel)
        assertEquals(listOf(RatingPoint(2000, 3), RatingPoint(1000, 5)), restored.history("health"))
        assertFailsWith<IllegalArgumentException> { restored.record(3000, emptyList()) }
        assertFailsWith<IllegalArgumentException> {
            restored.record(3000, restored.rows.map { AreaRating(it.area.id, 11) })
        }
    }
}
