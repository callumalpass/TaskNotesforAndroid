package com.tasknotes.android.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tasknotes.android.core.model.TaskInfo

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val path: String,
    val title: String,
    val status: String,
    val priority: String,
    val due: String?,
    val scheduled: String?,
    val contexts: List<String>,
    val projects: List<String>,
    val tags: List<String>,
    val archived: Boolean,
    val recurrence: String?,
    val timeEstimate: Int?,
    val completeInstances: List<String>,
    val lastModifiedEpochMillis: Long
)

fun TaskEntity.toTaskInfo(): TaskInfo = TaskInfo(
    path = path,
    title = title,
    status = status,
    priority = priority,
    due = due,
    scheduled = scheduled,
    contexts = contexts,
    projects = projects,
    tags = tags,
    archived = archived,
    recurrence = recurrence,
    timeEstimate = timeEstimate,
    completeInstances = completeInstances
)

fun TaskInfo.toEntity(lastModifiedEpochMillis: Long): TaskEntity = TaskEntity(
    path = path,
    title = title,
    status = status,
    priority = priority,
    due = due,
    scheduled = scheduled,
    contexts = contexts,
    projects = projects,
    tags = tags,
    archived = archived,
    recurrence = recurrence,
    timeEstimate = timeEstimate,
    completeInstances = completeInstances,
    lastModifiedEpochMillis = lastModifiedEpochMillis
)
