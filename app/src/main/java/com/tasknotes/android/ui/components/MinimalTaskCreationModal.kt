package com.tasknotes.android.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.data.taskwrite.TaskCreationRequest
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MinimalTaskCreationModal(
    settings: TaskNotesSettings,
    onDismiss: () -> Unit,
    onConfirm: (TaskCreationRequest) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var scheduledDate by remember { mutableStateOf(parseDateDefault(settings.taskCreationDefaults.defaultScheduledDate)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null
            )
        },
        title = {
            Text("New Task")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                    label = { Text("What do you need to do?") },
                    placeholder = { Text("Task description") },
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 3
                )

                // Date picker chip
                FilterChip(
                    selected = scheduledDate != null,
                    onClick = { showDatePicker = true },
                    label = {
                        Text(
                            if (scheduledDate != null)
                                formatDateShort(scheduledDate!!)
                            else "Add date"
                        )
                    }
                )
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
                        scheduled = scheduledDate?.toString(),
                        status = settings.defaultTaskStatus,
                        priority = settings.defaultTaskPriority,
                        contexts = settings.taskCreationDefaults.defaultContexts,
                        projects = settings.taskCreationDefaults.defaultProjects,
                        tags = settings.taskCreationDefaults.defaultTags,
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

    if (showDatePicker) {
        SimpleDatePickerDialog(
            currentDate = scheduledDate,
            onDateSelected = { scheduledDate = it },
            onDismiss = { showDatePicker = false }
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