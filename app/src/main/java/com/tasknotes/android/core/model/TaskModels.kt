package com.tasknotes.android.core.model

import com.google.gson.annotations.SerializedName

data class TaskNotesSettings(
    val tasksFolder: String,
    val taskTag: String,
    val taskFilenameFormat: TaskFilenameFormat,
    val storeTitleInFilename: Boolean,
    val defaultTaskStatus: String,
    val defaultTaskPriority: String,
    val taskCreationDefaults: TaskCreationDefaults,
    val fieldMapping: FieldMapping,
    val customStatuses: List<StatusConfig>,
    val customPriorities: List<PriorityConfig>,
    val enableNotifications: Boolean,
    val notificationType: NotificationType
)

data class TaskCreationDefaults(
    val defaultContexts: List<String>,
    val defaultTags: List<String>,
    val defaultProjects: List<String>,
    val useParentNoteAsProject: Boolean,
    val defaultTimeEstimateMinutes: Int?,
    val defaultRecurrence: String?,
    val defaultDueDate: String?,
    val defaultScheduledDate: String?,
    val bodyTemplate: String?,
    val useBodyTemplate: Boolean,
    val defaultReminders: List<ReminderPreset>,
    val defaultFolder: String?
)

data class ReminderPreset(
    val id: String,
    val type: ReminderType,
    val relatedTo: ReminderAnchor?,
    val offset: ReminderOffset?
)

data class ReminderOffset(
    val value: Int,
    val unit: ReminderUnit,
    val direction: ReminderDirection
)

data class FieldMapping(
    val title: String,
    val status: String,
    val priority: String,
    val due: String,
    val scheduled: String,
    val contexts: String,
    val projects: String,
    val timeEstimate: String,
    val completedDate: String,
    val dateCreated: String,
    val dateModified: String,
    val recurrence: String,
    @SerializedName("archiveTag") val archiveTag: String,
    val timeEntries: String,
    @SerializedName("completeInstances") val completeInstances: String,
    val pomodoros: String,
    val icsEventId: String,
    val icsEventTag: String,
    val reminders: String
)

data class StatusConfig(
    val id: String,
    val value: String,
    val label: String,
    val color: String,
    val isCompleted: Boolean,
    val order: Int
)

data class PriorityConfig(
    val id: String,
    val value: String,
    val label: String,
    val color: String,
    val order: Int
)

data class TaskInfo(
    val path: String,
    val title: String,
    val status: String,
    val priority: String,
    val due: String?,
    val scheduled: String?,
    val reminders: List<TaskReminder> = emptyList(),
    val contexts: List<String> = emptyList(),
    val projects: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val archived: Boolean = false,
    val recurrence: String? = null,
    val timeEstimate: Int? = null,
    val completeInstances: List<String> = emptyList()
)

data class TaskReminder(
    val id: String,
    val type: ReminderType,
    val relatedTo: ReminderAnchor?,
    val offset: String?,
    val absoluteTime: String?,
    val description: String?
)

enum class TaskFilenameFormat {
    TITLE,
    ZETTEL,
    TIMESTAMP,
    CUSTOM;

    companion object {
        fun from(raw: String?): TaskFilenameFormat = when (raw?.lowercase()) {
            "title" -> TITLE
            "timestamp" -> TIMESTAMP
            "custom" -> CUSTOM
            else -> ZETTEL
        }
    }
}

enum class ReminderType {
    ABSOLUTE,
    RELATIVE;

    companion object {
        fun from(raw: String?): ReminderType = when (raw?.lowercase()) {
            "absolute" -> ABSOLUTE
            else -> RELATIVE
        }
    }
}

enum class ReminderAnchor {
    DUE,
    SCHEDULED;

    companion object {
        fun from(raw: String?): ReminderAnchor = when (raw?.lowercase()) {
            "scheduled" -> SCHEDULED
            else -> DUE
        }
    }
}

enum class ReminderDirection {
    BEFORE,
    AFTER;

    companion object {
        fun from(raw: String?): ReminderDirection = when (raw?.lowercase()) {
            "after" -> AFTER
            else -> BEFORE
        }
    }
}

enum class ReminderUnit {
    MINUTES,
    HOURS,
    DAYS,
    WEEKS;

    companion object {
        fun from(raw: String?): ReminderUnit = when (raw?.lowercase()) {
            "minutes" -> MINUTES
            "hours" -> HOURS
            "weeks" -> WEEKS
            else -> DAYS
        }
    }
}

enum class NotificationType {
    @SerializedName("system") SYSTEM,
    @SerializedName("in-app") IN_APP;

    companion object {
        fun from(raw: String?): NotificationType = when (raw?.lowercase()) {
            "system" -> SYSTEM
            "in-app" -> IN_APP
            else -> SYSTEM
        }
    }
}
