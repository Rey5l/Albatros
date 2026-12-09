package org.reysl.albatros

import kotlin.io.encoding.Base64
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

data class Goal(val id: String, val areaId: String, val title: String, val descriptionText: String)

fun isValidGoalTitle(title: String): Boolean = title.isNotBlank()

class GoalStore private constructor(private val goals: List<Goal>) {
    constructor(stored: String) : this(stored.lineSequence().mapNotNull(::decode).toList())

    fun goalsIn(areaId: String): List<Goal> = goals.filter { it.areaId == areaId }

    @OptIn(ExperimentalUuidApi::class)
    fun add(area: LifeArea, title: String, description: String): GoalStore {
        require(isValidGoalTitle(title))
        val goal = Goal(Uuid.random().toString(), area.id, title.trim(), description.trim())
        return GoalStore(goals + goal)
    }

    fun encode(): String = goals.joinToString("\n") { goal ->
        listOf(goal.id, goal.areaId, goal.title, goal.descriptionText).joinToString("|") {
            Base64.encode(it.encodeToByteArray())
        }
    }

    private companion object {
        fun decode(line: String): Goal? {
            val parts = line.split('|')
            if (parts.size != 4) return null
            val (id, areaId, title, description) = try {
                parts.map { Base64.decode(it).decodeToString() }
            } catch (_: IllegalArgumentException) {
                return null
            }
            return Goal(id, areaId, title, description)
        }
    }
}
