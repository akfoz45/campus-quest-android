package com.campusquest.app.domain.pattern.builder

import com.campusquest.app.domain.model.AnswerType
import com.campusquest.app.domain.model.Scenario
import com.campusquest.app.domain.model.TaskDefinition
import com.campusquest.app.domain.pattern.composite.TaskGroup
import com.campusquest.app.domain.pattern.composite.TaskLeaf

class ScenarioValidationException(message: String) : IllegalArgumentException(message)

/**
 * Builder Deseni: Senaryoyu, görev gruplarını ve görevleri adım adım oluşturur;
 * build() aşamasında tüm yapısal ve grafik (DAG) kurallarını doğrular.
 */
class ScenarioBuilder {

    private data class GroupSpec(
        val id: String,
        val title: String,
        val description: String,
        val parentGroupId: String?
    )

    private var scenarioId: String = ""
    private var title: String = ""
    private var description: String = ""
    private val groupSpecs = mutableListOf<GroupSpec>()
    private val taskDefs = mutableListOf<TaskDefinition>()

    fun setMetadata(id: String, title: String, description: String): ScenarioBuilder = apply {
        this.scenarioId = id.trim()
        this.title = title.trim()
        this.description = description.trim()
    }

    fun addGroup(
        id: String,
        title: String,
        description: String = "",
        parentGroupId: String? = null
    ): ScenarioBuilder = apply {
        groupSpecs.add(
            GroupSpec(
                id = id.trim(),
                title = title.trim(),
                description = description.trim(),
                parentGroupId = parentGroupId?.trim()
            )
        )
    }

    fun addTask(task: TaskDefinition): ScenarioBuilder = apply {
        taskDefs.add(task)
    }

    fun build(): Scenario {
        validateMetadata()
        val groupsById = validateAndBuildGroups()
        val tasksById = validateTasks(groupsById.keys)
        validatePrerequisitesAndCycles(tasksById)

        // Composite ağacını oluştur: Görevleri ait oldukları gruplara ekle
        taskDefs.forEach { task ->
            val group = groupsById.getValue(task.groupId)
            group.add(TaskLeaf(task))
        }

        val rootGroup = TaskGroup(
            id = "${scenarioId}_ROOT",
            title = title,
            description = description
        )

        groupSpecs.forEach { spec ->
            val group = groupsById.getValue(spec.id)
            if (spec.parentGroupId == null) {
                rootGroup.add(group)
            } else {
                groupsById.getValue(spec.parentGroupId).add(group)
            }
        }

        return Scenario(
            id = scenarioId,
            title = title,
            description = description,
            rootGroup = rootGroup,
            tasksById = tasksById
        )
    }

    private fun validateMetadata() {
        if (scenarioId.isBlank()) {
            throw ScenarioValidationException("Senaryo kimliği (id) boş olamaz.")
        }
        if (title.isBlank()) {
            throw ScenarioValidationException("Senaryo başlığı boş olamaz.")
        }
        if (groupSpecs.isEmpty()) {
            throw ScenarioValidationException("Senaryoda en az bir görev grubu bulunmalıdır.")
        }
        if (taskDefs.isEmpty()) {
            throw ScenarioValidationException("Senaryoda en az bir görev bulunmalıdır.")
        }
    }

    private fun validateAndBuildGroups(): Map<String, TaskGroup> {
        val seenGroupIds = mutableSetOf<String>()
        val groupsMap = linkedMapOf<String, TaskGroup>()

        for (spec in groupSpecs) {
            if (spec.id.isBlank()) {
                throw ScenarioValidationException("Grup kimliği boş olamaz.")
            }
            if (!seenGroupIds.add(spec.id)) {
                throw ScenarioValidationException("Yinelenen grup kimliği tespit edildi: '${spec.id}'.")
            }
            groupsMap[spec.id] = TaskGroup(
                id = spec.id,
                title = spec.title,
                description = spec.description
            )
        }

        val parentByGroupId = groupSpecs.associate { it.id to it.parentGroupId }
        for (spec in groupSpecs) {
            val parentId = spec.parentGroupId
            if (parentId != null) {
                if (parentId == spec.id) {
                    throw ScenarioValidationException("Grup kendi üst grubu olamaz: '${spec.id}'.")
                }
                if (parentId !in groupsMap) {
                    throw ScenarioValidationException(
                        "Grup '${spec.id}' için bilinmeyen üst grup referansı: '$parentId'."
                    )
                }
            }
        }

        // Grup hiyerarşisinde döngü (G1 -> G2 -> G1) olup olmadığını doğrula
        val groupState = mutableMapOf<String, Int>()
        fun checkGroupCycle(groupId: String) {
            groupState[groupId] = 1
            val parentId = parentByGroupId[groupId]
            if (parentId != null) {
                when (groupState[parentId] ?: 0) {
                    1 -> throw ScenarioValidationException(
                        "Döngüsel görev grubu hiyerarşisi tespit edildi: '$groupId' -> '$parentId'."
                    )
                    0 -> checkGroupCycle(parentId)
                }
            }
            groupState[groupId] = 2
        }
        for (groupId in groupsMap.keys) {
            if ((groupState[groupId] ?: 0) == 0) {
                checkGroupCycle(groupId)
            }
        }

        return groupsMap
    }

    private fun validateTasks(validGroupIds: Set<String>): Map<String, TaskDefinition> {
        val tasksMap = linkedMapOf<String, TaskDefinition>()
        val seenStationCodes = mutableSetOf<String>()

        for (task in taskDefs) {
            if (task.id.isBlank()) {
                throw ScenarioValidationException("Görev kimliği boş olamaz.")
            }
            if (task.id in tasksMap) {
                throw ScenarioValidationException("Yinelenen görev kimliği tespit edildi: '${task.id}'.")
            }
            if (task.scenarioId != scenarioId) {
                throw ScenarioValidationException(
                    "Görev '${task.id}' yanlış senaryo kimliğine sahip: '${task.scenarioId}'."
                )
            }
            if (task.groupId !in validGroupIds) {
                throw ScenarioValidationException(
                    "Görev '${task.id}' bilinmeyen bir gruba bağlı: '${task.groupId}'."
                )
            }
            if (task.stationCode.isBlank()) {
                throw ScenarioValidationException("Görev '${task.id}' için istasyon QR kodu boş olamaz.")
            }
            if (!seenStationCodes.add(task.stationCode)) {
                throw ScenarioValidationException(
                    "Yinelenen istasyon kodu tespit edildi: '${task.stationCode}'."
                )
            }
            if (task.hints.isEmpty() || task.hints.size > 2) {
                throw ScenarioValidationException(
                    "Görev '${task.id}' en az 1, en fazla 2 ipucu içermelidir (mevcut: ${task.hints.size})."
                )
            }
            val uniqueHintIndices = task.hints.map { it.index }.toSet()
            if (uniqueHintIndices.size != task.hints.size) {
                throw ScenarioValidationException(
                    "Görev '${task.id}' içinde yinelenen ipucu numarası tespit edildi."
                )
            }
            if (task.answerType == AnswerType.MULTIPLE_CHOICE && task.options.size < 2) {
                throw ScenarioValidationException(
                    "Çoktan seçmeli görev '${task.id}' en az 2 seçenek içermelidir."
                )
            }
            tasksMap[task.id] = task
        }

        return tasksMap
    }

    private fun validatePrerequisitesAndCycles(tasksById: Map<String, TaskDefinition>) {
        // 1. Bilinmeyen önkoşul ve kendine bağımlılık kontrolü
        for ((taskId, task) in tasksById) {
            for (prereqId in task.prerequisiteIds) {
                if (prereqId == taskId) {
                    throw ScenarioValidationException(
                        "Döngüsel önkoşul bağımlılığı: Görev '$taskId' kendisine bağlı olamaz."
                    )
                }
                if (prereqId !in tasksById) {
                    throw ScenarioValidationException(
                        "Görev '$taskId' için bilinmeyen önkoşul referansı: '$prereqId'."
                    )
                }
            }
        }

        // 2. 3-renkli DFS ile önkoşul döngüsü tespiti (0 = ziyaret edilmedi, 1 = işleniyor, 2 = tamamlandı)
        val color = mutableMapOf<String, Int>()
        val path = mutableListOf<String>()

        fun dfs(nodeId: String) {
            color[nodeId] = 1
            path.add(nodeId)

            val prerequisites = tasksById.getValue(nodeId).prerequisiteIds
            for (prereqId in prerequisites) {
                when (color[prereqId] ?: 0) {
                    1 -> {
                        val cycleStart = path.indexOf(prereqId)
                        val cycleChain = (path.subList(cycleStart, path.size) + prereqId).joinToString(" -> ")
                        throw ScenarioValidationException(
                            "Döngüsel önkoşul bağımlılığı tespit edildi: $cycleChain"
                        )
                    }
                    0 -> dfs(prereqId)
                }
            }

            path.removeAt(path.lastIndex)
            color[nodeId] = 2
        }

        for (taskId in tasksById.keys) {
            if ((color[taskId] ?: 0) == 0) {
                dfs(taskId)
            }
        }
    }
}