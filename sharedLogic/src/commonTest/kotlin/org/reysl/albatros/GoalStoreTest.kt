package org.reysl.albatros

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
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

    @Test
    fun editsGoalTextWithoutChangingItsAreaProgressOrAchievement() {
        val goals = GoalStore("")
            .add(health, "Пробежать 10 км", "Исходное описание")
            .add(health, "Пробежать 10 км", "")
        val (first, second) = goals.goalsIn(health.id)
        val withAction = goals.addAction(first.id, "Пробежка", "")
        val action = withAction.goal(first.id)!!.actions.single()
        val achieved = withAction.setActionCompleted(first.id, action.id, true)
            .setGoalAchieved(first.id, true)

        assertFailsWith<IllegalArgumentException> { achieved.editGoal(first.id, " \n ", "Описание") }
        val edited = achieved.editGoal(first.id, "  Пробежать 15 км  ", "  ")
        val restored = GoalStore(edited.encode())

        assertEquals(
            listOf(achieved.goal(first.id)!!.copy(title = "Пробежать 15 км", descriptionText = ""), second),
            restored.goalsIn(health.id),
        )
        assertEquals(100, restored.goal(first.id)!!.progress.percent)
    }

    @Test
    fun removingGoalRemovesItsActionsFromBothFiltersAndKeepsOtherGoals() {
        val goals = GoalStore("")
            .add(health, "План", "")
            .add(money, "План", "")
        val healthGoal = goals.goalsIn(health.id).single()
        val moneyGoal = goals.goalsIn(money.id).single()
        val withActions = goals.addAction(healthGoal.id, "Пробежка", "")
            .addAction(healthGoal.id, "Растяжка", "")
            .addAction(moneyGoal.id, "Пополнить резерв", "")
        val run = withActions.goal(healthGoal.id)!!.actions.first()
        val withProgress = withActions.setActionCompleted(healthGoal.id, run.id, true)
        val removed = withProgress.removeGoal(healthGoal.id)
        val restored = GoalStore(removed.encode())

        assertNull(restored.goal(healthGoal.id))
        assertEquals(listOf(withProgress.goal(moneyGoal.id)), restored.goalsIn(money.id))
        assertEquals(listOf(moneyGoal.id), restored.actionsForActiveGoals(completed = false).map { it.goalId })
        assertTrue(restored.actionsForActiveGoals(completed = true).isEmpty())
        assertEquals(restored.encode(), restored.removeGoal(healthGoal.id).encode())
    }
}
