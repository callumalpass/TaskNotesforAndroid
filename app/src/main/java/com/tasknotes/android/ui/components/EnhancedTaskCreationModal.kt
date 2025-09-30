package com.tasknotes.android.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.data.taskwrite.TaskCreationRequest
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnhancedTaskCreationModal(
    settings: TaskNotesSettings,
    onDismiss: () -> Unit,
    onConfirm: (TaskCreationRequest) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember {
        val template = if (settings.taskCreationDefaults.useBodyTemplate) {
            settings.taskCreationDefaults.bodyTemplate ?: ""
        } else {
            ""
        }
        mutableStateOf(template)
    }
    var titleError by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }

    // Dates
    var dueDate by remember { mutableStateOf(parseDateDefault(settings.taskCreationDefaults.defaultDueDate)) }
    var scheduledDate by remember { mutableStateOf(parseDateDefault(settings.taskCreationDefaults.defaultScheduledDate)) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showScheduledDatePicker by remember { mutableStateOf(false) }

    // Collections
    var contexts by remember { mutableStateOf(settings.taskCreationDefaults.defaultContexts.joinToString(", ")) }
    var projects by remember { mutableStateOf(settings.taskCreationDefaults.defaultProjects.joinToString(", ")) }
    var tags by remember { mutableStateOf(settings.taskCreationDefaults.defaultTags.joinToString(", ")) }

    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Task title input
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null && it.isNotBlank()) {
                            titleError = null
                        }
                    },
                    label = { Text("Task") },
                    placeholder = { Text("What needs to be done?") },
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3
                )

                // Quick actions row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Due date button
                    TextButton(
                        onClick = { showDueDatePicker = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (dueDate != null)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("Due")
                    }

                    // Scheduled date button
                    TextButton(
                        onClick = { showScheduledDatePicker = true },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = if (scheduledDate != null)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    ) {
                        Text("Scheduled")
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Expand/collapse button
                    TextButton(
                        onClick = { expanded = !expanded }
                    ) {
                        Text(if (expanded) "Less" else "More")
                    }
                }

                // Date chips (when set)
                val activeDates = buildList {
                    dueDate?.let { add("Due: ${formatDateShort(it)}") }
                    scheduledDate?.let { add("Sched: ${formatDateShort(it)}") }
                }

                if (activeDates.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeDates.forEach { dateText ->
                            AssistChip(
                                onClick = { },
                                label = { Text(dateText, style = MaterialTheme.typography.bodySmall) }
                            )
                        }
                    }
                }

                // Expanded details section
                if (expanded) {
                    HorizontalDivider()

                    OutlinedTextField(
                        value = contexts,
                        onValueChange = { contexts = it },
                        label = { Text("Contexts") },
                        placeholder = { Text("@home, @work") },
                        leadingIcon = { Text("@", style = MaterialTheme.typography.bodyLarge) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = projects,
                        onValueChange = { projects = it },
                        label = { Text("Projects") },
                        placeholder = { Text("Project A, Project B") },
                        leadingIcon = { Text("+", style = MaterialTheme.typography.bodyLarge) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Tags") },
                        placeholder = { Text("#urgent, #review") },
                        leadingIcon = { Text("#", style = MaterialTheme.typography.bodyLarge) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Details") },
                        placeholder = { Text("Additional notes...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        titleError = "Task title is required"
                        return@Button
                    }

                    val request = TaskCreationRequest(
                        title = title.trim(),
                        body = body.takeIf { it.isNotBlank() },
                        due = dueDate?.toString(),
                        scheduled = scheduledDate?.toString(),
                        status = settings.defaultTaskStatus,
                        priority = settings.defaultTaskPriority,
                        contexts = contexts.split(',').map { it.trim() }.filter { it.isNotBlank() },
                        projects = projects.split(',').map { it.trim() }.filter { it.isNotBlank() },
                        tags = tags.split(',').map { it.trim() }.filter { it.isNotBlank() },
                        targetFolder = settings.taskCreationDefaults.defaultFolder
                    )

                    onConfirm(request)
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    // Date pickers
    if (showDueDatePicker) {
        SimpleDatePickerDialog(
            currentDate = dueDate,
            onDateSelected = { dueDate = it },
            onDismiss = { showDueDatePicker = false }
        )
    }

    if (showScheduledDatePicker) {
        SimpleDatePickerDialog(
            currentDate = scheduledDate,
            onDateSelected = { scheduledDate = it },
            onDismiss = { showScheduledDatePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleDatePickerDialog(
    currentDate: LocalDate?,
    onDateSelected: (LocalDate?) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = currentDate?.atStartOfDay(java.time.ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val date = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.systemDefault())
                            .toLocalDate()
                        onDateSelected(date)
                    }
                    onDismiss()
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            Row {
                if (currentDate != null) {
                    TextButton(
                        onClick = {
                            onDateSelected(null)
                            onDismiss()
                        }
                    ) {
                        Text("Clear")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

private fun formatDateShort(date: LocalDate): String {
    val today = LocalDate.now()
    val tomorrow = today.plusDays(1)

    return when (date) {
        today -> "Today"
        tomorrow -> "Tomorrow"
        else -> date.format(DateTimeFormatter.ofPattern("MMM d"))
    }
}

private fun parseDateDefault(dateStr: String?): LocalDate? {
    return when (dateStr?.lowercase()) {
        "today" -> LocalDate.now()
        "tomorrow" -> LocalDate.now().plusDays(1)
        "none", null, "" -> null
        else -> try {
            LocalDate.parse(dateStr)
        } catch (e: Exception) {
            null
        }
    }
}