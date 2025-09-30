package com.tasknotes.android.data.settings

import android.util.Log

import com.tasknotes.android.core.model.FieldMapping
import com.tasknotes.android.core.model.ReminderAnchor
import com.tasknotes.android.core.model.ReminderType
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.core.model.TaskReminder
import kotlin.collections.linkedMapOf

class FieldMappers(private val settings: TaskNotesSettings) {
    private val tag = "FieldMappers"
    private val mapping: FieldMapping = settings.fieldMapping

    fun mapFrontmatter(frontmatter: Map<String, Any?>, path: String): TaskInfo? {
        val status = frontmatter[mapping.status]?.toString() ?: settings.defaultTaskStatus
        if (status.isBlank()) {
            Log.d(tag, "Skipping $path - missing status field")
            return null
        }
        val title = extractTitle(frontmatter, path)
        val priority = frontmatter[mapping.priority]?.toString() ?: settings.defaultTaskPriority
        val due = frontmatter[mapping.due]?.toString()
        val scheduled = frontmatter[mapping.scheduled]?.toString()
        val contexts = extractStringList(frontmatter[mapping.contexts])
        val projects = extractStringList(frontmatter[mapping.projects])
        val tags = extractStringList(frontmatter["tags"])
        val archived = tags.contains(mapping.archiveTag)
        val reminders = extractReminders(frontmatter[mapping.reminders])
        val recurrence = frontmatter[mapping.recurrence]?.toString()
        val timeEstimate = frontmatter[mapping.timeEstimate]?.toString()?.toIntOrNull()
        val completeInstances = extractStringList(frontmatter[mapping.completeInstances])

        return TaskInfo(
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
            reminders = reminders,
            recurrence = recurrence,
            timeEstimate = timeEstimate,
            completeInstances = completeInstances
        )
    }

    fun toFrontmatter(task: TaskInfo): Map<String, Any?> {
        val map = linkedMapOf<String, Any?>()
        map[mapping.title] = task.title
        map[mapping.status] = task.status
        map[mapping.priority] = task.priority
        task.due?.let { map[mapping.due] = it }
        task.scheduled?.let { map[mapping.scheduled] = it }
        if (task.contexts.isNotEmpty()) map[mapping.contexts] = task.contexts
        if (task.projects.isNotEmpty()) map[mapping.projects] = task.projects
        if (task.reminders.isNotEmpty()) {
            map[mapping.reminders] = task.reminders.map { reminder ->
                mapOf(
                    "id" to reminder.id,
                    "type" to reminder.type.name.lowercase(),
                    "relatedTo" to reminder.relatedTo?.name?.lowercase(),
                    "offset" to reminder.offset,
                    "absoluteTime" to reminder.absoluteTime,
                    "description" to reminder.description
                ).filterValues { it != null }
            }
        }
        task.recurrence?.let { recurrence ->
            // Ensure DTSTART is present in recurrence rule
            val recurrenceWithDtstart = if (!recurrence.contains("DTSTART:")) {
                val dateForDtstart = task.scheduled ?: java.time.LocalDate.now().toString()
                try {
                    val date = java.time.LocalDate.parse(dateForDtstart)
                    val year = date.year
                    val month = String.format("%02d", date.monthValue)
                    val day = String.format("%02d", date.dayOfMonth)
                    "DTSTART:$year$month$day;$recurrence"
                } catch (e: Exception) {
                    recurrence // If parsing fails, use recurrence as-is
                }
            } else {
                recurrence // Already has DTSTART
            }
            map[mapping.recurrence] = recurrenceWithDtstart
        }
        task.timeEstimate?.let { map[mapping.timeEstimate] = it }
        if (task.completeInstances.isNotEmpty()) {
            map[mapping.completeInstances] = task.completeInstances
        }
        val tags = task.tags.toMutableList()
        if (settings.taskTag.isNotBlank() && !tags.contains(settings.taskTag)) {
            tags.add(0, settings.taskTag)
        }
        if (task.archived && !tags.contains(mapping.archiveTag)) {
            tags.add(mapping.archiveTag)
        }
        if (!task.archived) {
            tags.remove(mapping.archiveTag)
        }
        if (tags.isNotEmpty()) {
            map["tags"] = tags.distinct()
        }
        return map
    }

    private fun extractTitle(frontmatter: Map<String, Any?>, path: String): String {
        val raw = frontmatter[mapping.title]
        if (raw != null) {
            return when (raw) {
                is String -> raw
                is Number, is Boolean -> raw.toString()
                is Collection<*> -> raw.joinToString(", ") { it?.toString().orEmpty() }
                else -> raw.toString()
            }
        }
        val fallback = path.substringAfterLast("/")
        return fallback.removeSuffix(".md")
    }

    private fun extractStringList(value: Any?): List<String> = when (value) {
        null -> emptyList()
        is String -> if (value.isBlank()) emptyList() else listOf(value)
        is Collection<*> -> value.mapNotNull { it?.toString() }.filter { it.isNotBlank() }
        else -> listOf(value.toString())
    }

    private fun extractReminders(value: Any?): List<TaskReminder> {
        if (value !is Collection<*>) return emptyList()
        return value.mapNotNull { entry ->
            if (entry !is Map<*, *>) return@mapNotNull null
            val id = entry["id"]?.toString() ?: return@mapNotNull null
            val type = when (entry["type"]?.toString()?.lowercase()) {
                "absolute" -> ReminderType.ABSOLUTE
                else -> ReminderType.RELATIVE
            }
            val relatedTo = when (entry["relatedTo"]?.toString()?.lowercase()) {
                "due" -> ReminderAnchor.DUE
                "scheduled" -> ReminderAnchor.SCHEDULED
                else -> null
            }
            val offset = entry["offset"]?.toString()
            val absolute = entry["absoluteTime"]?.toString()
            val description = entry["description"]?.toString()
            TaskReminder(
                id = id,
                type = type,
                relatedTo = relatedTo,
                offset = offset,
                absoluteTime = absolute,
                description = description
            )
        }
    }
}
