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

    @Test
    fun listsActionsFromActiveGoalsWithTheirGoalAndArea() {
        val money = LifeJournal("").rows.first { it.area.id == "money" }.area
        val withGoals = GoalStore(legacyGoal)
            .add(money, "Финансовая подушка", "")
            .add(health, "Достигнутая цель", "")
        val moneyGoal = withGoals.goalsIn(money.id).single()
        val achievedGoal = withGoals.goalsIn(health.id).last()
        val withActions = withGoals
            .addAction(goalId, "Пробежка", "")
            .addAction(moneyGoal.id, "Отложить деньги", "")
            .addAction(achievedGoal.id, "Выполненное действие достигнутой цели", "")
            .addAction(achievedGoal.id, "Невыполненное действие достигнутой цели", "")
        val (completed, _) = withActions.goal(achievedGoal.id)!!.actions
        val store = withActions
            .setActionCompleted(achievedGoal.id, completed.id, true)
            .setGoalAchieved(achievedGoal.id, true)

        assertEquals(
            listOf(
                GoalActionItem(store.goal(goalId)!!.actions.single(), goalId, "10 KM", health),
                GoalActionItem(store.goal(moneyGoal.id)!!.actions.single(), moneyGoal.id, moneyGoal.title, money),
            ),
            store.actionsForActiveGoals(completed = false),
        )
        assertTrue(store.actionsForActiveGoals(completed = true).isEmpty())
    }

    @Test
    fun movesAnActionBetweenFiltersAndKeepsItsGoalActiveAtFullProgress() {
        val store = GoalStore(legacyGoal).addAction(goalId, "Пробежка", "")
        val item = store.actionsForActiveGoals(completed = false).single()
        val finished = store.setActionCompleted(item.goalId, item.action.id, true)
        val restored = GoalStore(finished.encode())

        assertTrue(restored.actionsForActiveGoals(completed = false).isEmpty())
        assertEquals(item.copy(action = item.action.copy(isCompleted = true)),
            restored.actionsForActiveGoals(completed = true).single())
        assertEquals(100, restored.goal(item.goalId)!!.progress.percent)

        val reopened = restored.setActionCompleted(item.goalId, item.action.id, false)
        assertEquals(item, reopened.actionsForActiveGoals(completed = false).single())
        assertTrue(reopened.actionsForActiveGoals(completed = true).isEmpty())
    }
}
