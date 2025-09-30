package com.tasknotes.android.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.data.taskwrite.TaskCreationRequest
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ImprovedTaskCreationModal(
    settings: TaskNotesSettings,
    onDismiss: () -> Unit,
    onConfirm: (TaskCreationRequest, targetFolder: String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var body by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    // Basic fields with defaults
    var selectedStatus by remember { mutableStateOf(settings.defaultTaskStatus) }
    var selectedPriority by remember { mutableStateOf(settings.defaultTaskPriority) }

    // Collections
    var contexts by remember { mutableStateOf(settings.taskCreationDefaults.defaultContexts.joinToString(", ")) }
    var projects by remember { mutableStateOf(settings.taskCreationDefaults.defaultProjects.joinToString(", ")) }
    var tags by remember { mutableStateOf(settings.taskCreationDefaults.defaultTags.joinToString(", ")) }

    // Dates
    var dueDate by remember { mutableStateOf<LocalDate?>(null) }
    var scheduledDate by remember { mutableStateOf(parseDateDefault(settings.taskCreationDefaults.defaultScheduledDate)) }
    var showDueDatePicker by remember { mutableStateOf(false) }
    var showScheduledDatePicker by remember { mutableStateOf(false) }

    // Folder selection
    var targetFolder by remember { mutableStateOf(settings.taskCreationDefaults.defaultFolder ?: settings.tasksFolder) }
    var showFolderDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Create Task")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Title input
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (titleError != null && it.isNotBlank()) {
                            titleError = null
                        }
                    },
                    label = { Text("Task title") },
                    placeholder = { Text("Enter task description") },
                    isError = titleError != null,
                    supportingText = titleError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = false,
                    minLines = 2,
                    maxLines = 3
                )

                // Folder selection
                OutlinedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showFolderDialog = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Save to",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = targetFolder.ifBlank { "/" },
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = "Change folder",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Quick actions row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Due date chip
                    FilterChip(
                        selected = dueDate != null,
                        onClick = { showDueDatePicker = true },
                        label = {
                            Text(
                                if (dueDate != null)
                                    "Due: ${dueDate!!.format(DateTimeFormatter.ofPattern("MMM dd"))}"
                                else "Due date"
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )

                    // Scheduled date chip
                    FilterChip(
                        selected = scheduledDate != null,
                        onClick = { showScheduledDatePicker = true },
                        label = {
                            Text(
                                if (scheduledDate != null)
                                    "Scheduled: ${scheduledDate!!.format(DateTimeFormatter.ofPattern("MMM dd"))}"
                                else "Schedule"
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                // Status & Priority row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Status dropdown
                    StatusPriorityChip(
                        label = "Status: $selectedStatus",
                        options = settings.customStatuses.map { it.value },
                        selected = selectedStatus,
                        onSelect = { selectedStatus = it },
                        modifier = Modifier.weight(1f)
                    )

                    // Priority dropdown
                    StatusPriorityChip(
                        label = "Priority: $selectedPriority",
                        options = settings.customPriorities.map { it.value },
                        selected = selectedPriority,
                        onSelect = { selectedPriority = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Expand/collapse details
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (expanded) "Hide details" else "Show details")
                }

                // Expanded details
                if (expanded) {
                    OutlinedTextField(
                        value = contexts,
                        onValueChange = { contexts = it },
                        label = { Text("Contexts") },
                        placeholder = { Text("home, work, phone") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Icon(Icons.Default.List, contentDescription = null)
                        }
                    )

                    OutlinedTextField(
                        value = projects,
                        onValueChange = { projects = it },
                        label = { Text("Projects") },
                        placeholder = { Text("Project Alpha, Website Redesign") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Icon(Icons.Default.AccountBox, contentDescription = null)
                        }
                    )

                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Tags") },
                        placeholder = { Text("urgent, meeting, review") },
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Icon(Icons.Default.Star, contentDescription = null)
                        }
                    )

                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Notes") },
                        placeholder = { Text("Additional details...") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 5
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        titleError = "Title is required"
                        return@Button
                    }

                    val request = TaskCreationRequest(
                        title = title.trim(),
                        body = body.takeIf { it.isNotBlank() },
                        status = selectedStatus,
                        priority = selectedPriority,
                        due = dueDate?.toString(),
                        scheduled = scheduledDate?.toString(),
                        contexts = contexts.split(',').map { it.trim() }.filter { it.isNotBlank() },
                        projects = projects.split(',').map { it.trim() }.filter { it.isNotBlank() },
                        tags = tags.split(',').map { it.trim() }.filter { it.isNotBlank() }
                    )

                    onConfirm(request, targetFolder.takeIf { it.isNotBlank() })
                }
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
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

    // Folder selection dialog
    if (showFolderDialog) {
        FolderSelectionDialog(
            currentFolder = targetFolder,
            availableFolders = listOf(
                settings.tasksFolder,
                settings.taskCreationDefaults.defaultFolder
            ).filterNotNull().distinct().filter { it.isNotBlank() },
            onFolderSelected = { targetFolder = it },
            onDismiss = { showFolderDialog = false }
        )
    }
}

@Composable
private fun StatusPriorityChip(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    leadingIcon = if (option == selected) {
                        { Icon(Icons.Default.Check, contentDescription = null) }
                    } else null
                )
            }
        }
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
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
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
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
private fun FolderSelectionDialog(
    currentFolder: String,
    availableFolders: List<String>,
    onFolderSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var customPath by remember { mutableStateOf("") }
    var showCustomInput by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select folder") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Show available folders
                availableFolders.forEach { folder ->
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onFolderSelected(folder)
                                onDismiss()
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = folder.ifBlank { "/" },
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (folder == currentFolder) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                // Custom folder input toggle
                if (showCustomInput) {
                    OutlinedTextField(
                        value = customPath,
                        onValueChange = { customPath = it },
                        label = { Text("Custom path") },
                        placeholder = { Text("folder/subfolder") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                } else {
                    TextButton(
                        onClick = { showCustomInput = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Custom folder")
                    }
                }
            }
        },
        confirmButton = {
            if (showCustomInput) {
                Button(
                    onClick = {
                        onFolderSelected(customPath.trim())
                        onDismiss()
                    },
                    enabled = customPath.isNotBlank()
                ) {
                    Text("Select")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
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