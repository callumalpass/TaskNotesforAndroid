package com.tasknotes.android.data.taskwrite

import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
        val baseFolderSegments = resolveFolderSegments(settings, taskTemplate)
        var createdTask: TaskInfo? = null

        val fileNameSuggestion = generateFileName(request.title, settings)
        val relativePath = markdownWriter.createTaskFile(
            vaultUri = vaultUri,
            basePathSegments = baseFolderSegments,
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
        val contexts = request.contexts.ifEmpty { defaults.defaultContexts }
        val projects = request.projects.ifEmpty { defaults.defaultProjects }
        val tagsFromSettings = defaults.defaultTags
        val tags = (request.tags + tagsFromSettings).distinct().toMutableList()
        if (settings.taskTag.isNotBlank() && !tags.contains(settings.taskTag)) {
            tags.add(0, settings.taskTag)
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
            reminders = request.reminders
        )
    }

    private fun generateFileName(title: String, settings: TaskNotesSettings): String {
        val fallback = System.currentTimeMillis().toString()
        val sanitized = sanitizeSegment(title)
        return if (settings.storeTitleInFilename) sanitized.ifBlank { fallback } else fallback
    }

    private fun resolveFolderSegments(settings: TaskNotesSettings, task: TaskInfo): List<String> {
        val paths = mutableListOf<String>()
        settings.tasksFolder.takeIf { !it.isNullOrBlank() && it != "/" }?.let {
            paths += applyTemplate(it, task)
        }
        settings.taskCreationDefaults.defaultFolder?.takeIf { !it.isNullOrBlank() }?.let {
            paths += applyTemplate(it, task)
        }
        return paths.flatMap { it.split('/') }.filter { it.isNotBlank() }
    }

    private fun applyTemplate(template: String, task: TaskInfo): String {
        var result = template
        val now = Date()
        val replacements = mapOf(
            "title" to task.title,
            "status" to task.status,
            "priority" to task.priority,
            "context" to task.contexts.firstOrNull().orEmpty(),
            "contexts" to task.contexts.joinToString("/"),
            "project" to task.projects.firstOrNull().orEmpty(),
            "projects" to task.projects.joinToString("/"),
            "year" to SimpleDateFormat("yyyy", Locale.US).format(now),
            "y" to SimpleDateFormat("yy", Locale.US).format(now),
            "month" to SimpleDateFormat("MM", Locale.US).format(now),
            "day" to SimpleDateFormat("dd", Locale.US).format(now),
            "date" to SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
        )
        replacements.forEach { (key, value) ->
            result = result.replace("{{${key}}}", sanitizeSegment(value))
        }
        return result.replace(TEMPLATE_REGEX, "").trim('/')
    }

    private fun sanitizeSegment(value: String): String {
        return value
            .replace('/', '-')
            .replace(Regex("[\\:*?\"<>|]"), "-")
            .trim()
    }

    companion object {
        private val TEMPLATE_REGEX = Regex("""\{\{[^}]+\}\}""")
    }
}
