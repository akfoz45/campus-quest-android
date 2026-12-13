package com.campusquest.app.domain.pattern.composite

import com.campusquest.app.domain.model.TaskDefinition
import com.campusquest.app.domain.model.TaskProgress
import com.campusquest.app.domain.model.TaskStatus

/**
 * Composite Deseni (Component): Tekil görevler ve görev grupları için ortak sözleşme.
 */
interface QuestComponent {
    val id: String
    val title: String

    fun getTotalTaskCount(): Int
    fun getCompletedTaskCount(progressMap: Map<String, TaskProgress>): Int
    fun isCompleted(progressMap: Map<String, TaskProgress>): Boolean
    fun getEarnedScore(progressMap: Map<String, TaskProgress>): Int
    fun flattenTasks(): List<TaskDefinition>

    fun getCompletionRatio(progressMap: Map<String, TaskProgress>): Float {
        val total = getTotalTaskCount()
        return if (total == 0) 0f else getCompletedTaskCount(progressMap).toFloat() / total.toFloat()
    }
}

/**
 * Composite Deseni (Leaf): Tek bir görevi temsil eder.
 */
class TaskLeaf(
    val task: TaskDefinition
) : QuestComponent {

    override val id: String get() = task.id
    override val title: String get() = task.title

    override fun getTotalTaskCount(): Int = 1

    override fun getCompletedTaskCount(progressMap: Map<String, TaskProgress>): Int =
        if (isCompleted(progressMap)) 1 else 0

    override fun isCompleted(progressMap: Map<String, TaskProgress>): Boolean =
        progressMap[task.id]?.status == TaskStatus.COMPLETED

    override fun getEarnedScore(progressMap: Map<String, TaskProgress>): Int =
        progressMap[task.id]?.earnedScore ?: 0

    override fun flattenTasks(): List<TaskDefinition> = listOf(task)
}

/**
 * Composite Deseni (Composite): Adlandırılmış görev gruplarını ve iç içe alt grupları yönetir.
 * Aynı grupta bulunmak, görevler arasında örtük bir önkoşul bağımlılığı oluşturmaz.
 */
class TaskGroup(
    override val id: String,
    override val title: String,
    val description: String = "",
    children: List<QuestComponent> = emptyList()
) : QuestComponent {

    private val _children: MutableList<QuestComponent> = children.toMutableList()
    val children: List<QuestComponent> get() = _children.toList()

    fun add(component: QuestComponent) {
        _children.add(component)
    }

    override fun getTotalTaskCount(): Int =
        _children.sumOf { it.getTotalTaskCount() }

    override fun getCompletedTaskCount(progressMap: Map<String, TaskProgress>): Int =
        _children.sumOf { it.getCompletedTaskCount(progressMap) }

    override fun isCompleted(progressMap: Map<String, TaskProgress>): Boolean =
        _children.isNotEmpty() && _children.all { it.isCompleted(progressMap) }

    override fun getEarnedScore(progressMap: Map<String, TaskProgress>): Int =
        _children.sumOf { it.getEarnedScore(progressMap) }

    override fun flattenTasks(): List<TaskDefinition> =
        _children.flatMap { it.flattenTasks() }
}