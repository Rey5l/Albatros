package org.reysl.albatros

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LifeJournalTest {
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
