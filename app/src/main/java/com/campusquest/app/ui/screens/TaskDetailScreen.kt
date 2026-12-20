package com.campusquest.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.campusquest.app.domain.engine.ScoreCalculator
import com.campusquest.app.domain.model.AnswerType
import com.campusquest.app.domain.model.GameSession
import com.campusquest.app.domain.model.Scenario
import com.campusquest.app.domain.model.TaskStatus
import com.campusquest.app.ui.viewmodel.UiBanner

@Composable
fun TaskDetailScreen(
    scenario: Scenario,
    session: GameSession,
    taskId: String,
    banner: UiBanner?,
    isActionInProgress: Boolean = false,
    onSubmitAnswer: (String, String) -> Unit,
    onRequestHint: (String, Int) -> Unit,
    onOpenScanner: () -> Unit,
    onDismissBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val taskDef = scenario.tasksById[taskId]
    val progress = session.taskProgressMap[taskId]
    val focusManager = LocalFocusManager.current
    val completedStyle = taskStatusStyle(TaskStatus.COMPLETED)
    val inProgressStyle = taskStatusStyle(TaskStatus.IN_PROGRESS)
    var textAnswer by rememberSaveable(taskId) { mutableStateOf("") }
    var selectedOption by rememberSaveable(taskId) { mutableStateOf("") }

    if (taskDef == null || progress == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Görev bulunamadı: $taskId",
                style = MaterialTheme.typography.titleMedium
            )
        }
        return
    }

    val unmetPrereqs = remember(taskDef, session.taskProgressMap) {
        taskDef.prerequisiteIds
            .filter { session.taskProgressMap[it]?.status != TaskStatus.COMPLETED }
            .sorted()
    }
    val projectedScore = remember(progress) {
        if (progress.status == TaskStatus.COMPLETED) {
            progress.earnedScore
        } else {
            ScoreCalculator.calculate(
                distinctHintsUsed = progress.usedHintIndices.size,
                wrongAttempts = progress.wrongAttempts
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (banner != null) {
            UiBannerCard(banner = banner, onDismiss = onDismissBanner)
        }

        // Header Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = taskDef.id,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    TaskStatusBadge(status = progress.status)
                }

                Text(
                    text = taskDef.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = taskDef.stationName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Stats Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatChip(
                        label = "Yanlış",
                        value = progress.wrongAttempts.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatChip(
                        label = "İpucu",
                        value = "${progress.usedHintIndices.size}/${taskDef.hints.size}",
                        modifier = Modifier.weight(1f)
                    )
                    StatChip(
                        label = if (progress.status == TaskStatus.COMPLETED) "Kazanılan" else "Olası Puan",
                        value = "$projectedScore",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Story Prompt Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "İstasyon Notu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = taskDef.storyPrompt,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // State-specific Content
        when (progress.status) {
            TaskStatus.LOCKED -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bu Görev Kilitli",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        Text(
                            text = "Önce aşağıdaki önkoşul görevlerini tamamlamalısın. QR taransa veya cevap bilinse bile görev kilitli kalır.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        unmetPrereqs.forEach { prereqId ->
                            val prereqTask = scenario.tasksById[prereqId]
                            Text(
                                text = "• $prereqId — ${prereqTask?.stationName ?: "Bilinmeyen İstasyon"} (${prereqTask?.title ?: ""})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            TaskStatus.READY -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.QrCodeScanner,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Görev Başlatılmayı Bekliyor",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            text = "Tüm önkoşullar tamamlandı. Soruyu cevaplamak ve ipuçlarını görmek için bu istasyonun QR kodunu tara veya kodu elle gir.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Button(
                            onClick = onOpenScanner,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.Outlined.QrCodeScanner, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Başlatmak için QR Tara")
                        }
                    }
                }
            }

            TaskStatus.IN_PROGRESS -> {
                // Question + Answer Input Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Quiz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Bulmaca",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = taskDef.question,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )

                        when (taskDef.answerType) {
                            AnswerType.MULTIPLE_CHOICE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    taskDef.options.forEach { option ->
                                        val isSelected = selectedOption == option
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                            },
                                            border = BorderStroke(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .selectable(
                                                    selected = isSelected,
                                                    onClick = { selectedOption = option },
                                                    role = Role.RadioButton
                                                )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = null
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = option,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            AnswerType.NUMERIC -> {
                                Text(
                                    text = taskDef.validationStrategy.policyDescription(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = textAnswer,
                                    onValueChange = { textAnswer = it },
                                    label = { Text("Sayısal Cevabınız") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Decimal,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (textAnswer.isNotBlank() && !isActionInProgress) {
                                                focusManager.clearFocus()
                                                onSubmitAnswer(taskDef.id, textAnswer)
                                            }
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            AnswerType.SHORT_TEXT -> {
                                Text(
                                    text = taskDef.validationStrategy.policyDescription(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = textAnswer,
                                    onValueChange = { textAnswer = it },
                                    label = { Text("Cevabınız") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(
                                        onDone = {
                                            if (textAnswer.isNotBlank() && !isActionInProgress) {
                                                focusManager.clearFocus()
                                                onSubmitAnswer(taskDef.id, textAnswer)
                                            }
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        val candidateAnswer = if (taskDef.answerType == AnswerType.MULTIPLE_CHOICE) {
                            selectedOption
                        } else {
                            textAnswer
                        }

                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                onSubmitAnswer(taskDef.id, candidateAnswer)
                            },
                            enabled = candidateAnswer.isNotBlank() && !isActionInProgress,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Outlined.Send, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cevabı Gönder", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Hints Section (up to 2 hints)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Lightbulb,
                                contentDescription = null,
                                tint = inProgressStyle.contentColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "İpuçları",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Her farklı ipucu ilk açıldığında -10 puan uygular. Aynı ipucunu tekrar görüntülemek ek cezaya neden olmaz.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        taskDef.hints.forEach { hint ->
                            val isUnlocked = progress.usedHintIndices.contains(hint.index)
                            Surface(
                                color = if (isUnlocked) {
                                    inProgressStyle.containerColor
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isUnlocked) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "İpucu ${hint.index}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = inProgressStyle.contentColor
                                            )
                                            Text(
                                                text = "Açıldı (ek ceza yok)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = inProgressStyle.contentColor
                                            )
                                        }
                                        Text(
                                            text = hint.text,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    } else {
                                        OutlinedButton(
                                            onClick = { onRequestHint(taskDef.id, hint.index) },
                                            enabled = !isActionInProgress,
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Lightbulb,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("İpucu ${hint.index} Aç (-10 puan)")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TaskStatus.COMPLETED -> {
                val clue = session.discoveredClues.firstOrNull { it.taskId == taskDef.id }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = completedStyle.containerColor)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = completedStyle.contentColor
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Görev Tamamlandı!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = completedStyle.contentColor
                            )
                        }
                        Text(
                            text = "Bu görevde ${progress.earnedScore} puan kazandın. (${progress.wrongAttempts} yanlış deneme, ${progress.usedHintIndices.size} ipucu)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = completedStyle.contentColor
                        )
                        Text(
                            text = "Görev tekrar taransa veya yeniden gönderilse bile ek puan verilmez.",
                            style = MaterialTheme.typography.labelSmall,
                            color = completedStyle.contentColor.copy(alpha = 0.85f)
                        )
                    }
                }

                if (clue != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, completedStyle.contentColor.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Keşfedilen İpucu: ${clue.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = clue.content,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
