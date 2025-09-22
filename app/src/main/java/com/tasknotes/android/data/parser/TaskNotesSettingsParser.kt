package com.tasknotes.android.data.parser

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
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
import com.tasknotes.android.core.model.TaskNotesSettings

/**
 * Parses the TaskNotes plugin configuration stored in
 * `[vault]/.obsidian/plugins/tasknotes/data.json` into the strongly typed data
 * classes used by the Android companion app.
 */
class TaskNotesSettingsParser(
    private val gson: Gson = Gson()
) {

    fun parse(json: String): TaskNotesSettings {
        val root = JsonParser.parseString(json).asJsonObject

        val tasksFolder = root["tasksFolder"].asStringOrNull() ?: "/"
        val taskTag = root["taskTag"].asStringOrNull() ?: "task"
        val format = TaskFilenameFormat.from(root["taskFilenameFormat"].asStringOrNull())
        val storeTitle = root["storeTitleInFilename"].asBooleanOrNull() ?: false
        val defaultStatus = root["defaultTaskStatus"].asStringOrNull() ?: "todo"
        val defaultPriority = root["defaultTaskPriority"].asStringOrNull() ?: "normal"

        val defaults = parseDefaults(
            defaultsObject = root.getAsJsonObject("taskCreationDefaults"),
            fallbackStatus = defaultStatus,
            fallbackPriority = defaultPriority,
            fallbackFolder = tasksFolder
        )

        val fieldMapping = root.getAsJsonObject("fieldMapping")
            ?.let { gson.fromJson(it, FieldMapping::class.java) }
            ?: defaultFieldMapping()

        val statuses = root.getAsJsonArray("customStatuses")
            ?.mapNotNull { element -> element.asJsonObjectOrNull()?.let { gson.fromJson(it, StatusConfig::class.java) } }
            ?.sortedBy { it.order }
            ?: emptyList()

        val priorities = root.getAsJsonArray("customPriorities")
            ?.mapNotNull { element -> element.asJsonObjectOrNull()?.let { gson.fromJson(it, PriorityConfig::class.java) } }
            ?.sortedBy { it.order }
            ?: emptyList()

        val notificationsEnabled = root["enableNotifications"].asBooleanOrNull() ?: false
        val notificationType = NotificationType.from(root["notificationType"].asStringOrNull())

        return TaskNotesSettings(
            tasksFolder = tasksFolder,
            taskTag = taskTag,
            taskFilenameFormat = format,
            storeTitleInFilename = storeTitle,
            defaultTaskStatus = defaultStatus,
            defaultTaskPriority = defaultPriority,
            taskCreationDefaults = defaults,
            fieldMapping = fieldMapping,
            customStatuses = statuses,
            customPriorities = priorities,
            enableNotifications = notificationsEnabled,
            notificationType = notificationType
        )
    }

    private fun parseDefaults(
        defaultsObject: JsonObject?,
        fallbackStatus: String,
        fallbackPriority: String,
        fallbackFolder: String
    ): TaskCreationDefaults {
        val defaultContexts = defaultsObject?.get("defaultContexts")?.toStringList() ?: emptyList()
        val defaultTags = defaultsObject?.get("defaultTags")?.toStringList() ?: emptyList()
        val defaultProjects = defaultsObject?.get("defaultProjects")?.toStringList() ?: emptyList()
        val useParentAsProject = defaultsObject?.get("useParentNoteAsProject")?.asBooleanOrNull() ?: false

        val timeEstimate = defaultsObject?.get("defaultTimeEstimate")?.asIntOrNull()
            ?: defaultsObject?.get("defaultTimeEstimateMinutes")?.asIntOrNull()
        val defaultRecurrence = defaultsObject?.get("defaultRecurrence")?.asStringOrNull()
        val defaultDueDate = defaultsObject?.get("defaultDueDate")?.asStringOrNull()
        val defaultScheduled = defaultsObject?.get("defaultScheduledDate")?.asStringOrNull()
        val bodyTemplate = defaultsObject?.get("bodyTemplate")?.asStringOrNull()
        val useBodyTemplate = defaultsObject?.get("useBodyTemplate")?.asBooleanOrNull() ?: false
        val defaultFolder = defaultsObject?.get("defaultFolder")?.asStringOrNull() ?: fallbackFolder

        val reminders = defaultsObject?.getAsJsonArray("defaultReminders")
            ?.mapNotNull { parseReminderPreset(it) }
            ?: emptyList()

        return TaskCreationDefaults(
            defaultContexts = defaultContexts.filter { it.isNotBlank() },
            defaultTags = defaultTags.filter { it.isNotBlank() },
            defaultProjects = defaultProjects.filter { it.isNotBlank() },
            useParentNoteAsProject = useParentAsProject,
            defaultTimeEstimateMinutes = timeEstimate,
            defaultRecurrence = defaultRecurrence,
            defaultDueDate = defaultDueDate,
            defaultScheduledDate = defaultScheduled,
            bodyTemplate = bodyTemplate,
            useBodyTemplate = useBodyTemplate,
            defaultReminders = reminders,
            defaultFolder = defaultFolder
        )
    }

    private fun parseReminderPreset(element: JsonElement): ReminderPreset? {
        val obj = element.asJsonObjectOrNull() ?: return null
        val id = obj["id"].asStringOrNull() ?: return null
        val type = ReminderType.from(obj["type"].asStringOrNull())
        val relatedTo = obj["relatedTo"].asStringOrNull()?.let { ReminderAnchor.from(it) }

        val offsetValue = obj["offset"].asIntOrNull()
        val offsetUnit = obj["unit"].asStringOrNull()?.let { ReminderUnit.from(it) }
        val direction = obj["direction"].asStringOrNull()?.let { ReminderDirection.from(it) }

        val offset = if (offsetValue != null && offsetUnit != null && direction != null) {
            ReminderOffset(value = offsetValue, unit = offsetUnit, direction = direction)
        } else null

        return ReminderPreset(
            id = id,
            type = type,
            relatedTo = relatedTo,
            offset = offset
        )
    }

    private fun JsonElement?.asStringOrNull(): String? = when {
        this == null || isJsonNull -> null
        else -> try { asString } catch (ignored: Throwable) { null }
    }

    private fun JsonElement?.asBooleanOrNull(): Boolean? = when {
        this == null || isJsonNull -> null
        else -> try { asBoolean } catch (ignored: Throwable) { null }
    }

    private fun JsonElement?.asIntOrNull(): Int? = when {
        this == null || isJsonNull -> null
        else -> try { asInt } catch (ignored: Throwable) { null }
    }

    private fun JsonElement?.toStringList(): List<String> = when {
        this == null || isJsonNull -> emptyList()
        isJsonArray -> asJsonArray.mapNotNull { it.asStringOrNull() }
        else -> asStringOrNull()?.split(',', ';')?.map { it.trim() } ?: emptyList()
    }

    private fun JsonElement?.asJsonObjectOrNull(): JsonObject? = when {
        this == null || isJsonNull -> null
        isJsonObject -> asJsonObject
        else -> null
    }

    private fun defaultFieldMapping(): FieldMapping = FieldMapping(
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
    )
}
