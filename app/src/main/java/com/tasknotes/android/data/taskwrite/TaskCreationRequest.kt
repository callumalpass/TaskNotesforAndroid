package com.tasknotes.android.data.taskwrite

import com.tasknotes.android.core.model.TaskReminder

data class TaskCreationRequest(
    val title: String,
    val body: String? = null,
    val status: String? = null,
    val priority: String? = null,
    val due: String? = null,
    val scheduled: String? = null,
    val contexts: List<String> = emptyList(),
    val projects: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val reminders: List<TaskReminder> = emptyList(),
    val recurrence: String? = null,
    val timeEstimate: Int? = null,
    val targetFolder: String? = null
)
