package org.reysl.albatros

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GoalStoreTest {
    private val areas = LifeJournal("").rows.map { it.area }
    private val health = areas.first { it.id == "health" }
    private val money = areas.first { it.id == "money" }

    @Test
    fun restoresGoalsByAreaAndPreservesMultilineDescriptions() {
        val goals = GoalStore("")
            .add(health, "  Пробежать 10 км  ", "Тренироваться с другом | по выходным\nБежать в своём темпе 🏃")
            .add(health, "Пробежать 10 км", "")
            .add(money, "Создать резерв", "")
        val restored = GoalStore(goals.encode())

        assertEquals(goals.goalsIn(health.id), restored.goalsIn(health.id))
        assertEquals(2, restored.goalsIn(health.id).map { it.id }.distinct().size)
        assertEquals("Пробежать 10 км", restored.goalsIn(health.id).first().title)
        assertEquals("Тренироваться с другом | по выходным\nБежать в своём темпе 🏃",
            restored.goalsIn(health.id).first().descriptionText)
        assertEquals("", restored.goalsIn(health.id).last().descriptionText)
        assertEquals("Создать резерв", restored.goalsIn(money.id).single().title)
    }

    @Test
    fun acceptsAnEmptyStoreAndRejectsBlankTitles() {
        val empty = GoalStore("")
        assertTrue(empty.goalsIn(health.id).isEmpty())
        assertFailsWith<IllegalArgumentException> { empty.add(health, " \n ", "Описание") }
    }
}
