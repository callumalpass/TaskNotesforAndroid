package com.tasknotes.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tasknotes.android.core.model.StatusManager
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.core.model.TaskNotesSettings
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun MinimalTaskCard(
    task: TaskInfo,
    settings: TaskNotesSettings,
    onTaskClick: (TaskInfo) -> Unit,
    onStatusChange: (TaskInfo, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val statusManager = StatusManager(settings)
    val statusConfig = statusManager.getStatusConfig(task.status)
    val isCompleted = statusManager.isCompletedStatus(task.status)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onTaskClick(task) },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status cycling checkbox
            StatusCheckbox(
                status = task.status,
                statusConfig = statusConfig,
                isCompleted = isCompleted,
                onClick = {
                    val nextStatus = statusManager.getNextStatus(task.status)
                    onStatusChange(task, nextStatus)
                }
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Priority indicator
            if (task.priority.isNotEmpty()) {
                val priorityConfig = settings.customPriorities.find { it.value == task.priority }
                if (priorityConfig != null) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(parseColor(priorityConfig.color)))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
            }

            // Task content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Task title with recurring indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (isCompleted) TextDecoration.LineThrough else null,
                        color = if (isCompleted)
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        else
                            MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    // Recurring indicator
                    if (!task.recurrence.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Recurring task",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                    }
                }

                // Metadata row
                val metadataParts = buildList {
                    task.scheduled?.let {
                        add(formatDate(it, "scheduled"))
                    }
                    task.due?.let {
                        add(formatDate(it, "due"))
                    }
                    if (task.contexts.isNotEmpty()) {
                        add(task.contexts.joinToString(" ") { "@$it" })
                    }
                    if (task.projects.isNotEmpty()) {
                        add(task.projects.joinToString(" ") { "+$it" })
                    }
                }

                if (metadataParts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = metadataParts.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusCheckbox(
    status: String,
    statusConfig: com.tasknotes.android.core.model.StatusConfig?,
    isCompleted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (statusConfig != null) {
        Color(parseColor(statusConfig.color))
    } else {
        MaterialTheme.colorScheme.outline
    }

    val backgroundColor = if (isCompleted && statusConfig != null) {
        Color(parseColor(statusConfig.color))
    } else {
        Color.Transparent
    }

    Box(
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(
                width = 2.dp,
                color = borderColor,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (isCompleted) {
            // Checkmark for completed status
            Text(
                text = "✓",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}

private fun formatDate(dateStr: String, type: String): String {
    return try {
        val date = LocalDate.parse(dateStr, DateTimeFormatter.ISO_DATE)
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val yesterday = today.minusDays(1)

        val label = when (type) {
            "due" -> "Due"
            "scheduled" -> "Sched"
            else -> ""
        }

        val dateText = when (date) {
            today -> "Today"
            tomorrow -> "Tomorrow"
            yesterday -> "Yesterday"
            else -> date.format(DateTimeFormatter.ofPattern("MMM d"))
        }

        "$label: $dateText"
    } catch (e: Exception) {
        try {
            // Try parsing with time
            val dateTime = java.time.LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_DATE_TIME)
            val date = dateTime.toLocalDate()
            val today = LocalDate.now()

            val label = when (type) {
                "due" -> "Due"
                "scheduled" -> "Sched"
                else -> ""
            }

            val dateText = if (date == today) {
                "Today ${dateTime.format(DateTimeFormatter.ofPattern("h:mm a"))}"
            } else {
                date.format(DateTimeFormatter.ofPattern("MMM d"))
            }

            "$label: $dateText"
        } catch (e2: Exception) {
            dateStr
        }
    }
}

private fun parseColor(hexColor: String): Long {
    return try {
        val cleanHex = hexColor.removePrefix("#")
        when (cleanHex.length) {
            6 -> "FF$cleanHex".toLong(16) // RGB -> ARGB
            8 -> cleanHex.toLong(16) // Already ARGB
            else -> 0xFF808080 // Default gray
        }
    } catch (e: Exception) {
        0xFF808080 // Default gray on parse error
    }
}