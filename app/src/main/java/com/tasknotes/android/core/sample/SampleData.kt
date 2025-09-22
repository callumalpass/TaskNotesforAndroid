package com.tasknotes.android.core.sample

import com.tasknotes.android.core.model.FieldMapping
import com.tasknotes.android.core.model.NotificationType
import com.tasknotes.android.core.model.PriorityConfig
import com.tasknotes.android.core.model.ReminderAnchor
import com.tasknotes.android.core.model.ReminderDirection
import com.tasknotes.android.core.model.ReminderOffset
import com.tasknotes.android.core.model.ReminderPreset
import com.tasknotes.android.core.model.ReminderType
import com.tasknotes.android.core.model.ReminderUnit
import com.tasknotes.android.core.model.StatusConfig
import com.tasknotes.android.core.model.TaskCreationDefaults
import com.tasknotes.android.core.model.TaskFilenameFormat
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.core.model.TaskReminder

object SampleData {

    fun sampleSettings(): TaskNotesSettings = TaskNotesSettings(
        tasksFolder = "ChronoSync/Tasks",
        taskTag = "task",
        taskFilenameFormat = TaskFilenameFormat.TITLE,
        storeTitleInFilename = false,
        defaultTaskStatus = "in-progress",
        defaultTaskPriority = "normal",
        taskCreationDefaults = TaskCreationDefaults(
            defaultContexts = listOf("default"),
            defaultTags = listOf("default"),
            defaultProjects = emptyList(),
            useParentNoteAsProject = false,
            defaultTimeEstimateMinutes = 15,
            defaultRecurrence = null,
            defaultDueDate = null,
            defaultScheduledDate = "today",
            bodyTemplate = "templates/Task Template.md",
            useBodyTemplate = true,
            defaultReminders = listOf(
                ReminderPreset(
                    id = "def_rem_sample",
                    type = ReminderType.RELATIVE,
                    relatedTo = ReminderAnchor.SCHEDULED,
                    offset = ReminderOffset(
                        value = 15,
                        unit = ReminderUnit.MINUTES,
                        direction = ReminderDirection.BEFORE
                    )
                )
            ),
            defaultFolder = "ChronoSync/Tasks"
        ),
        fieldMapping = FieldMapping(
            title = "title",
            status = "status",
            priority = "priority",
            due = "due",
            scheduled = "scheduled",
            contexts = "contexts",
            projects = "projects",
            timeEstimate = "timeEstimate",
            completedDate = "completedDate",
            dateCreated = "dateCreated",
            dateModified = "dateModified",
            recurrence = "recurrence",
            archiveTag = "archived",
            timeEntries = "timeEntries",
            completeInstances = "complete_instances",
            pomodoros = "pomodoros",
            icsEventId = "icsEventId",
            icsEventTag = "ics_event",
            reminders = "reminders"
        ),
        customStatuses = listOf(
            StatusConfig(
                id = "in-progress",
                value = "in-progress",
                label = "In progress",
                color = "#417ab4",
                isCompleted = false,
                order = 0
            ),
            StatusConfig(
                id = "done",
                value = "done",
                label = "Done",
                color = "#6f2697",
                isCompleted = true,
                order = 1
            )
        ),
        customPriorities = listOf(
            PriorityConfig(
                id = "urgent",
                value = "urgent",
                label = "Urgent",
                color = "#c62828",
                order = 0
            ),
            PriorityConfig(
                id = "high",
                value = "high",
                label = "High",
                color = "#ef6c00",
                order = 1
            ),
            PriorityConfig(
                id = "normal",
                value = "normal",
                label = "Normal",
                color = "#1976d2",
                order = 2
            )
        ),
        enableNotifications = true,
        notificationType = NotificationType.SYSTEM
    )

    fun sampleTasks(): List<TaskInfo> = listOf(
        TaskInfo(
            path = "ChronoSync/Tasks/review-proposal.md",
            title = "Review proposal",
            status = "in-progress",
            priority = "high",
            due = "2025-02-12",
            scheduled = "2025-02-11T09:00:00",
            reminders = listOf(
                TaskReminder(
                    id = "rem-1",
                    type = ReminderType.RELATIVE,
                    relatedTo = ReminderAnchor.SCHEDULED,
                    offset = "-PT15M",
                    absoluteTime = null,
                    description = "Review proposal starts soon"
                )
            ),
            contexts = listOf("work"),
            projects = listOf("ProjectX"),
            tags = listOf("task", "work"),
            archived = false
        ),
        TaskInfo(
            path = "ChronoSync/Tasks/buy-groceries.md",
            title = "Buy groceries",
            status = "in-progress",
            priority = "normal",
            due = "2025-02-10",
            scheduled = null,
            reminders = emptyList(),
            contexts = listOf("personal"),
            projects = listOf("Home"),
            tags = listOf("task", "errand"),
            archived = false
        )
    )
}
