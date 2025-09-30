package com.tasknotes.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.core.model.TaskNotesSettings
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditModal(
    task: TaskInfo,
    settings: TaskNotesSettings,
    onDismiss: () -> Unit,
    onSave: (TaskInfo) -> Unit
) {
    var title by remember { mutableStateOf(task.title) }
    var titleError by remember { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }

    // Dates
    var dueDate by remember { mutableStateOf(parseDate(task.due)) }
    var scheduledDate by remember { mutableStateOf(parseDate(task.scheduled)) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showScheduledDatePicker by remember { mutableStateOf(false) }

    // Status and Priority
    var status by remember { mutableStateOf(task.status) }
    var priority by remember { mutableStateOf(task.priority) }
    var showStatusPicker by remember { mutableStateOf(false) }
    var showPriorityPicker by remember { mutableStateOf(false) }

    // Time estimate
    var timeEstimate by remember { mutableStateOf(task.timeEstimate?.toString() ?: "") }

    // Recurrence
    var recurrence by remember { mutableStateOf(task.recurrence ?: "") }

    // Collections
    var contexts by remember { mutableStateOf(task.contexts.joinToString(", ")) }
    var projects by remember { mutableStateOf(task.projects.joinToString(", ")) }
    var tags by remember { mutableStateOf(task.tags.joinToString(", ")) }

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

                // Quick actions row 1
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

                // Quick actions row 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Status button
                    TextButton(
                        onClick = { showStatusPicker = true }
                    ) {
                        Text("Status: $status")
                    }

                    // Priority button
                    TextButton(
                        onClick = { showPriorityPicker = true }
                    ) {
                        Text("Priority: $priority")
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
                        value = timeEstimate,
                        onValueChange = { timeEstimate = it },
                        label = { Text("Time estimate (minutes)") },
                        placeholder = { Text("30") },
                        modifier = Modifier.fillMaxWidth()
                    )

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
                        value = recurrence,
                        onValueChange = { recurrence = it },
                        label = { Text("Recurrence (rrule)") },
                        placeholder = { Text("FREQ=DAILY") },
                        modifier = Modifier.fillMaxWidth(),
                        supportingText = { Text("Optional: FREQ=DAILY, FREQ=WEEKLY, etc.", style = MaterialTheme.typography.bodySmall) }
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

                    val updatedTask = task.copy(
                        title = title.trim(),
                        due = dueDate?.toString(),
                        scheduled = scheduledDate?.toString(),
                        status = status,
                        priority = priority,
                        timeEstimate = timeEstimate.toIntOrNull(),
                        recurrence = recurrence.takeIf { it.isNotBlank() },
                        contexts = contexts.split(',').map { it.trim() }.filter { it.isNotBlank() },
                        projects = projects.split(',').map { it.trim() }.filter { it.isNotBlank() },
                        tags = tags.split(',').map { it.trim() }.filter { it.isNotBlank() }
                    )

                    onSave(updatedTask)
                }
            ) {
                Text("Save")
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

    // Status picker
    if (showStatusPicker) {
        SimplePickerDialog(
            title = "Select Status",
            options = settings.customStatuses.map { it.value to it.label },
            currentValue = status,
            onSelected = { status = it },
            onDismiss = { showStatusPicker = false }
        )
    }

    // Priority picker
    if (showPriorityPicker) {
        SimplePickerDialog(
            title = "Select Priority",
            options = settings.customPriorities.map { it.value to it.label },
            currentValue = priority,
            onSelected = { priority = it },
            onDismiss = { showPriorityPicker = false }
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

private fun parseDate(dateStr: String?): LocalDate? {
    if (dateStr == null) return null
    return try {
        LocalDate.parse(dateStr, DateTimeFormatter.ISO_DATE)
    } catch (e: Exception) {
        try {
            LocalDate.parse(dateStr, DateTimeFormatter.ISO_DATE_TIME)
        } catch (e2: Exception) {
            null
        }
    }
}

@Composable
private fun SimplePickerDialog(
    title: String,
    options: List<Pair<String, String>>,
    currentValue: String,
    onSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelected(value)
                                onDismiss()
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == currentValue,
                            onClick = {
                                onSelected(value)
                                onDismiss()
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}