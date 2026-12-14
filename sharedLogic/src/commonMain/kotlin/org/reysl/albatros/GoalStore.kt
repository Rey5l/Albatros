package org.reysl.albatros

import kotlin.io.encoding.Base64
import kotlin.math.roundToInt
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

data class GoalAction(
    val id: String,
    val title: String,
    val descriptionText: String,
    val isCompleted: Boolean = false,
)

data class GoalActionItem(
    val action: GoalAction,
    val goalId: String,
    val goalTitle: String,
    val area: LifeArea,
)

data class GoalProgress(val completed: Int, val total: Int) {
    val fraction: Double get() = if (total == 0) 0.0 else completed.toDouble() / total
    val percent: Int get() = if (fraction == 1.0) 100 else (fraction * 100).roundToInt().coerceAtMost(99)
}

data class Goal(
    val id: String,
    val areaId: String,
    val title: String,
    val descriptionText: String,
    val isAchieved: Boolean = false,
    val actions: List<GoalAction> = emptyList(),
) {
    val progress: GoalProgress get() = GoalProgress(actions.count { it.isCompleted }, actions.size)
}

fun isValidGoalTitle(title: String): Boolean = title.isNotBlank()

fun isValidActionTitle(title: String): Boolean = title.isNotBlank()

class GoalStore private constructor(private val goals: List<Goal>) {
    constructor(stored: String) : this(stored.lineSequence().mapNotNull(::decode).toList())

    fun goalsIn(areaId: String): List<Goal> = goals.filter { it.areaId == areaId }

    fun goal(id: String): Goal? = goals.firstOrNull { it.id == id }

    fun actionsForActiveGoals(completed: Boolean): List<GoalActionItem> = buildList {
        for (goal in goals) {
            if (goal.isAchieved) continue
            val area = lifeAreas.firstOrNull { it.id == goal.areaId } ?: continue
            for (action in goal.actions) {
                if (action.isCompleted == completed) {
                    add(GoalActionItem(action, goal.id, goal.title, area))
                }
            }
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    fun add(area: LifeArea, title: String, description: String): GoalStore {
        require(isValidGoalTitle(title))
        val goal = Goal(Uuid.random().toString(), area.id, title.trim(), description.trim())
        return GoalStore(goals + goal)
    }

    fun editGoal(goalId: String, title: String, description: String): GoalStore {
        require(isValidGoalTitle(title))
        return updateGoal(goalId) { goal ->
            goal.copy(title = title.trim(), descriptionText = description.trim())
        }
    }

    fun removeGoal(goalId: String): GoalStore = GoalStore(goals.filterNot { it.id == goalId })

    @OptIn(ExperimentalUuidApi::class)
    fun addAction(goalId: String, title: String, description: String): GoalStore {
        require(isValidActionTitle(title))
        val action = GoalAction(Uuid.random().toString(), title.trim(), description.trim())
        return updateGoal(goalId) { goal -> goal.copy(actions = goal.actions + action) }
    }

    fun editAction(goalId: String, actionId: String, title: String, description: String): GoalStore {
        require(isValidActionTitle(title))
        return updateAction(goalId, actionId) { action ->
            action.copy(title = title.trim(), descriptionText = description.trim())
        }
    }

    fun removeAction(goalId: String, actionId: String): GoalStore = updateGoal(goalId) { goal ->
        goal.copy(actions = goal.actions.filterNot { it.id == actionId })
    }

    fun setActionCompleted(goalId: String, actionId: String, completed: Boolean): GoalStore =
        updateAction(goalId, actionId) { it.copy(isCompleted = completed) }

    fun setGoalAchieved(goalId: String, achieved: Boolean): GoalStore =
        updateGoal(goalId) { it.copy(isAchieved = achieved) }

    private fun updateGoal(goalId: String, update: (Goal) -> Goal): GoalStore =
        GoalStore(goals.map { if (it.id == goalId) update(it) else it })

    private fun updateAction(goalId: String, actionId: String, update: (GoalAction) -> GoalAction): GoalStore =
        updateGoal(goalId) { goal ->
            goal.copy(actions = goal.actions.map { if (it.id == actionId) update(it) else it })
        }

    fun encode(): String = goals.joinToString("\n") { goal ->
        val actions = goal.actions.joinToString("\n") { action ->
            encodeFields(action.id, action.title, action.descriptionText, action.isCompleted.toString())
        }
        encodeFields(goal.id, goal.areaId, goal.title, goal.descriptionText, goal.isAchieved.toString(), actions)
    }

    private companion object {
        fun encodeFields(vararg fields: String): String =
            fields.joinToString("|") { Base64.encode(it.encodeToByteArray()) }

        fun decodeFields(line: String): List<String>? = try {
            line.split('|').map { Base64.decode(it).decodeToString() }
        } catch (_: IllegalArgumentException) {
            null
        }

        fun decode(line: String): Goal? {
            val fields = decodeFields(line) ?: return null
            if (fields.size != 4 && fields.size != 6) return null
            val (id, areaId, title, description) = fields
            val achieved = fields.getOrNull(4) == "true"
            val actions = fields.getOrNull(5).orEmpty().lineSequence().mapNotNull(::decodeAction).toList()
            return Goal(id, areaId, title, description, achieved, actions)
        }

        fun decodeAction(line: String): GoalAction? {
            val fields = decodeFields(line) ?: return null
            if (fields.size != 4) return null
            val (id, title, description, completed) = fields
            return GoalAction(id, title, description, completed == "true")
        }
    }
}
