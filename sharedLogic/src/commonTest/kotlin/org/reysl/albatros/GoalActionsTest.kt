package org.reysl.albatros

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GoalActionsTest {
    private val health = LifeJournal("").rows.first { it.area.id == "health" }.area
    // A goal saved before actions and achievement status were added.
    private val legacyGoal = "Z29hbC0x|aGVhbHRo|MTAgS00=|"
    private val goalId = "goal-1"

    @Test
    fun opensPreviouslySavedGoalsWithNoActionsAndZeroProgress() {
        val goal = GoalStore(legacyGoal).goalsIn(health.id).single()

        assertEquals(goalId, goal.id)
        assertEquals("10 KM", goal.title)
        assertTrue(goal.actions.isEmpty())
        assertFalse(goal.isAchieved)
        assertEquals(GoalProgress(0, 0), goal.progress)
        assertEquals(0.0, goal.progress.fraction)
        assertEquals(0, goal.progress.percent)
    }

    @Test
    fun editsAndDeletesOnlyTheSelectedActionAndPersistsChanges() {
        val store = GoalStore(legacyGoal)
            .add(health, "Другая цель", "")
            .addAction(goalId, "  Пробежка  ", "")
            .addAction(goalId, "Пробежка", "")
        val otherGoalId = store.goalsIn(health.id).last().id
        val (first, second) = store.goal(goalId)!!.actions
        val description = "По парку | в своём темпе\nВзять воду 🏃"
        val updated = store.setActionCompleted(goalId, first.id, true)
            .editAction(goalId, first.id, "  Лёгкая пробежка  ", description)
            .removeAction(otherGoalId, first.id)
            .removeAction(goalId, second.id)
        val restored = GoalStore(updated.encode())

        assertEquals(first.copy(title = "Лёгкая пробежка", descriptionText = description, isCompleted = true),
            restored.goal(goalId)!!.actions.single())
        assertTrue(restored.goal(otherGoalId)!!.actions.isEmpty())
        assertEquals(100, restored.goal(goalId)!!.progress.percent)
        assertFailsWith<IllegalArgumentException> { restored.addAction(goalId, " \n ", "") }
        assertFailsWith<IllegalArgumentException> { restored.editAction(goalId, first.id, " ", description) }
    }

    @Test
    fun updatesProgressIndependentlyOfManualAchievement() {
        val store = GoalStore(legacyGoal)
            .addAction(goalId, "Пробежка", "")
            .addAction(goalId, "Растяжка", "")
        val (first, second) = store.goal(goalId)!!.actions
        val halfway = store.setActionCompleted(goalId, first.id, true)
        val finished = halfway.setActionCompleted(goalId, second.id, true)

        assertEquals(GoalProgress(1, 2), halfway.goal(goalId)!!.progress)
        assertEquals(50, halfway.goal(goalId)!!.progress.percent)
        assertEquals(GoalProgress(2, 2), finished.goal(goalId)!!.progress)
        assertEquals(100, finished.goal(goalId)!!.progress.percent)
        assertFalse(finished.goal(goalId)!!.isAchieved)

        val achieved = finished.setGoalAchieved(goalId, true)
            .setActionCompleted(goalId, first.id, false)
        val restored = GoalStore(achieved.encode())

        assertTrue(restored.goal(goalId)!!.isAchieved)
        assertEquals(50, restored.goal(goalId)!!.progress.percent)
        assertFalse(restored.setGoalAchieved(goalId, false).goal(goalId)!!.isAchieved)
        val emptied = restored.removeAction(goalId, first.id).removeAction(goalId, second.id)
        assertEquals(0, emptied.goal(goalId)!!.progress.percent)
        assertTrue(emptied.goal(goalId)!!.isAchieved)
    }

    @Test
    fun roundsProgressButReservesOneHundredPercentForAllActionsCompleted() {
        assertEquals(38, GoalProgress(12, 32).percent)
        assertEquals(99, GoalProgress(299, 300).percent)
        assertEquals(100, GoalProgress(300, 300).percent)
    }
}
