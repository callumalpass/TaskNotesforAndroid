package com.tasknotes.android.data.taskwrite

import android.net.Uri
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.data.settings.FieldMappers
import com.tasknotes.android.data.tasksync.TaskSyncManager
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TaskWriteManager(
    private val markdownWriter: TaskMarkdownWriter,
    private val taskSyncManager: TaskSyncManager,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    suspend fun createTask(
        settings: TaskNotesSettings,
        vaultUri: Uri,
        request: TaskCreationRequest
    ): TaskInfo = withContext(dispatcher) {
        val mapper = FieldMappers(settings)
        val taskTemplate = buildTaskFromRequest(settings, request)
        var createdTask: TaskInfo? = null

        // Determine target folder path
        val targetFolder = request.targetFolder
            ?: settings.taskCreationDefaults.defaultFolder
            ?: settings.tasksFolder
        val folderSegments = targetFolder.split('/')
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "." }

        val fileNameSuggestion = generateFileName(request.title, settings)
        val relativePath = markdownWriter.createTaskFile(
            vaultUri = vaultUri,
            basePathSegments = folderSegments,
            suggestedFileName = fileNameSuggestion,
            body = request.body
        ) { path ->
            val taskWithPath = taskTemplate.copy(path = path)
            createdTask = taskWithPath
            mapper.toFrontmatter(taskWithPath)
        }

        val refreshed = taskSyncManager.syncVaultTasks(vaultUri, settings)
        refreshed.find { it.path == relativePath } ?: createdTask ?: taskTemplate.copy(path = relativePath)
    }

    suspend fun updateTask(
        settings: TaskNotesSettings,
        vaultUri: Uri,
        task: TaskInfo,
        body: String? = null
    ): TaskInfo = withContext(dispatcher) {
        val mapper = FieldMappers(settings)
        markdownWriter.updateTaskFile(
            vaultUri = vaultUri,
            relativePath = task.path,
            frontmatter = mapper.toFrontmatter(task),
            body = body
        )
        val refreshed = taskSyncManager.syncVaultTasks(vaultUri, settings)
        refreshed.find { it.path == task.path } ?: task
    }

    private fun buildTaskFromRequest(settings: TaskNotesSettings, request: TaskCreationRequest): TaskInfo {
        val defaults = settings.taskCreationDefaults

        // Apply contexts
        val contexts = request.contexts.ifEmpty { defaults.defaultContexts }

        // Apply projects
        val projects = request.projects.ifEmpty { defaults.defaultProjects }

        // Apply tags
        val tagsFromSettings = defaults.defaultTags
        val tags = (request.tags + tagsFromSettings).distinct().toMutableList()
        if (settings.taskTag.isNotBlank() && !tags.contains(settings.taskTag)) {
            tags.add(0, settings.taskTag)
        }

        // Apply reminders - convert from ReminderPreset to TaskReminder if no reminders provided
        val reminders = if (request.reminders.isEmpty() && defaults.defaultReminders.isNotEmpty()) {
            defaults.defaultReminders.map { preset ->
                com.tasknotes.android.core.model.TaskReminder(
                    id = preset.id,
                    type = preset.type,
                    relatedTo = preset.relatedTo,
                    offset = preset.offset?.value?.toString(),
                    absoluteTime = null,
                    description = null
                )
            }
        } else {
            request.reminders
        }

        return TaskInfo(
            path = "",
            title = request.title.ifBlank { "Untitled" },
            status = request.status ?: settings.defaultTaskStatus,
            priority = request.priority ?: settings.defaultTaskPriority,
            due = request.due,
            scheduled = request.scheduled,
            contexts = contexts,
            projects = projects,
            tags = tags,
            archived = false,
            reminders = reminders,
            recurrence = request.recurrence ?: defaults.defaultRecurrence,
            timeEstimate = request.timeEstimate ?: defaults.defaultTimeEstimateMinutes,
            completeInstances = emptyList()
        )
    }

    private fun generateFileName(title: String, settings: TaskNotesSettings): String {
        val fallback = System.currentTimeMillis().toString()
        val sanitized = sanitizeSegment(title)
        return if (settings.storeTitleInFilename) sanitized.ifBlank { fallback } else fallback
    }

    private fun sanitizeSegment(value: String): String {
        return value
            .replace(Regex("[\\/:*?\"<>|]"), "-")
            .trim()
    }
}
