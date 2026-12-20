package com.campusquest.app.ui.screens

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.campusquest.app.domain.model.TaskStatus
import com.campusquest.app.ui.theme.StatusCompleted
import com.campusquest.app.ui.theme.StatusCompletedContainer
import com.campusquest.app.ui.theme.StatusCompletedContainerDark
import com.campusquest.app.ui.theme.StatusCompletedDark
import com.campusquest.app.ui.theme.StatusInProgress
import com.campusquest.app.ui.theme.StatusInProgressContainer
import com.campusquest.app.ui.theme.StatusInProgressContainerDark
import com.campusquest.app.ui.theme.StatusInProgressDark
import com.campusquest.app.ui.theme.StatusLocked
import com.campusquest.app.ui.theme.StatusLockedContainer
import com.campusquest.app.ui.theme.StatusLockedContainerDark
import com.campusquest.app.ui.theme.StatusLockedDark
import com.campusquest.app.ui.theme.StatusReady
import com.campusquest.app.ui.theme.StatusReadyContainer
import com.campusquest.app.ui.theme.StatusReadyContainerDark
import com.campusquest.app.ui.theme.StatusReadyDark
import com.campusquest.app.ui.viewmodel.BannerType
import com.campusquest.app.ui.viewmodel.UiBanner
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class TaskStatusStyle(
    val label: String,
    val contentColor: Color,
    val containerColor: Color,
    val icon: ImageVector
)

@Composable
fun taskStatusStyle(
    status: TaskStatus,
    darkTheme: Boolean = isSystemInDarkTheme()
): TaskStatusStyle = when (status) {
    TaskStatus.LOCKED -> TaskStatusStyle(
        label = "Kilitli",
        contentColor = if (darkTheme) StatusLockedDark else StatusLocked,
        containerColor = if (darkTheme) StatusLockedContainerDark else StatusLockedContainer,
        icon = Icons.Outlined.Lock
    )

    TaskStatus.READY -> TaskStatusStyle(
        label = "Hazır",
        contentColor = if (darkTheme) StatusReadyDark else StatusReady,
        containerColor = if (darkTheme) StatusReadyContainerDark else StatusReadyContainer,
        icon = Icons.Outlined.QrCodeScanner
    )

    TaskStatus.IN_PROGRESS -> TaskStatusStyle(
        label = "Devam Ediyor",
        contentColor = if (darkTheme) StatusInProgressDark else StatusInProgress,
        containerColor = if (darkTheme) StatusInProgressContainerDark else StatusInProgressContainer,
        icon = Icons.Outlined.PlayCircleOutline
    )

    TaskStatus.COMPLETED -> TaskStatusStyle(
        label = "Tamamlandı",
        contentColor = if (darkTheme) StatusCompletedDark else StatusCompleted,
        containerColor = if (darkTheme) StatusCompletedContainerDark else StatusCompletedContainer,
        icon = Icons.Outlined.CheckCircle
    )
}

@Composable
fun TaskStatusBadge(
    status: TaskStatus,
    modifier: Modifier = Modifier
) {
    val style = taskStatusStyle(status)
    Surface(
        modifier = modifier,
        color = style.containerColor,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = style.label,
                tint = style.contentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = style.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = style.contentColor
            )
        }
    }
}

@Composable
fun UiBannerCard(
    banner: UiBanner,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val completedStyle = taskStatusStyle(TaskStatus.COMPLETED)
    val (containerColor, contentColor, icon) = when (banner.type) {
        BannerType.SUCCESS -> Triple(
            completedStyle.containerColor,
            completedStyle.contentColor,
            Icons.Outlined.CheckCircle
        )

        BannerType.ERROR -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Outlined.ErrorOutline
        )

        BannerType.INFO -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Outlined.Info
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = banner.message,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Bildirimi kapat",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")
private val DATE_TIME_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", TR_LOCALE)
private val TIME_ONLY_FORMATTER: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss", TR_LOCALE)

fun formatTimestamp(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(DATE_TIME_FORMATTER)

fun formatTimeOnly(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(TIME_ONLY_FORMATTER)
