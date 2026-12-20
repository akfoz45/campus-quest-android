package com.campusquest.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.Scenario
import com.campusquest.app.domain.model.TaskDefinition
import com.campusquest.app.domain.model.TaskProgress
import com.campusquest.app.domain.model.TaskStatus
import com.campusquest.app.domain.pattern.composite.TaskGroup

@Composable
fun QuestMapScreen(
    scenario: Scenario,
    session: GameSession,
    onOpenTask: (String) -> Unit,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progressMap = session.taskProgressMap
    val totalTasks = scenario.rootGroup.getTotalTaskCount()
    val completedTasks = scenario.rootGroup.getCompletedTaskCount(progressMap)
    val ratio = scenario.rootGroup.getCompletionRatio(progressMap)
    val maxScore = totalTasks * 100
    val groups = remember(scenario) {
        scenario.rootGroup.children.filterIsInstance<TaskGroup>()
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = scenario.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "$completedTasks / $totalTasks görev tamamlandı",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${session.totalScore} / $maxScore",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${session.discoveredClues.size} ipucu",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            item {
                SchematicProgressionCard(
                    tasks = scenario.allTasks,
                    progressMap = progressMap,
                    onOpenTask = onOpenTask
                )
            }

            items(groups, key = { it.id }) { group ->
                CompositeGroupSection(
                    group = group,
                    progressMap = progressMap,
                    onOpenTask = onOpenTask
                )
            }
        }

        FloatingActionButton(
            onClick = onOpenScanner,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.QrCodeScanner,
                contentDescription = "QR Tara"
            )
        }
    }
}

@Composable
private fun SchematicProgressionCard(
    tasks: List<TaskDefinition>,
    progressMap: Map<String, TaskProgress>,
    onOpenTask: (String) -> Unit
) {
    val byId = tasks.associateBy { it.id }
    val hasStandardDag = listOf("T1", "T2", "T3", "T4", "T5").all { byId.containsKey(it) }
    if (!hasStandardDag) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Şematik Kampüs Akışı",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "T2 ve T3 herhangi bir sırada çözülebilir; T4 ikisi tamamlanmadan açılmaz.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DagNode("T1", byId["T1"]?.stationName.orEmpty(), progressMap["T1"]?.status ?: TaskStatus.LOCKED) { onOpenTask("T1") }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DagNode("T2", byId["T2"]?.stationName.orEmpty(), progressMap["T2"]?.status ?: TaskStatus.LOCKED) { onOpenTask("T2") }
                    DagNode("T3", byId["T3"]?.stationName.orEmpty(), progressMap["T3"]?.status ?: TaskStatus.LOCKED) { onOpenTask("T3") }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                DagNode("T4", byId["T4"]?.stationName.orEmpty(), progressMap["T4"]?.status ?: TaskStatus.LOCKED) { onOpenTask("T4") }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                DagNode("T5", byId["T5"]?.stationName.orEmpty(), progressMap["T5"]?.status ?: TaskStatus.LOCKED) { onOpenTask("T5") }
            }
        }
    }
}

@Composable
private fun DagNode(
    taskId: String,
    stationName: String,
    status: TaskStatus,
    onClick: () -> Unit
) {
    val style = taskStatusStyle(status)
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(style.containerColor)
            .semantics {
                contentDescription = "$taskId, $stationName, ${style.label}"
            }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = taskId,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = style.contentColor
        )
    }
}

@Composable
private fun CompositeGroupSection(
    group: TaskGroup,
    progressMap: Map<String, TaskProgress>,
    onOpenTask: (String) -> Unit
) {
    val completed = group.getCompletedTaskCount(progressMap)
    val total = group.getTotalTaskCount()
    val ratio = group.getCompletionRatio(progressMap)
    val earnedScore = group.getEarnedScore(progressMap)
    val groupCompleted = group.isCompleted(progressMap)

    val completedStyle = taskStatusStyle(TaskStatus.COMPLETED)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (groupCompleted) {
                    completedStyle.containerColor
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (groupCompleted) completedStyle.contentColor else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$completed/$total • $earnedScore puan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (groupCompleted) completedStyle.contentColor else MaterialTheme.colorScheme.secondary
                    )
                }
                if (group.description.isNotBlank()) {
                    Text(
                        text = group.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (groupCompleted) completedStyle.contentColor else MaterialTheme.colorScheme.secondary
                )
            }
        }

        val groupTasks = remember(group) { group.flattenTasks() }
        groupTasks.forEach { task ->
            val progress = progressMap[task.id] ?: TaskProgress(taskId = task.id, status = TaskStatus.LOCKED)
            TaskCard(
                task = task,
                progress = progress,
                progressMap = progressMap,
                onClick = { onOpenTask(task.id) }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TaskCard(
    task: TaskDefinition,
    progress: TaskProgress,
    progressMap: Map<String, TaskProgress>,
    onClick: () -> Unit
) {
    val style = taskStatusStyle(progress.status)
    val completedStyle = taskStatusStyle(TaskStatus.COMPLETED)
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, style.contentColor.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = task.id,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                TaskStatusBadge(status = progress.status)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Place,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = task.stationName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (progress.status == TaskStatus.COMPLETED) {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "+${progress.earnedScore} puan",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = completedStyle.contentColor
                    )
                }
            }

            if (task.prerequisiteIds.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    task.prerequisiteIds.sorted().forEach { prereqId ->
                        val isMet = progressMap[prereqId]?.status == TaskStatus.COMPLETED
                        Surface(
                            color = if (isMet) {
                                completedStyle.containerColor
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMet) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = if (isMet) completedStyle.contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Önkoşul: $prereqId",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMet) completedStyle.contentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
