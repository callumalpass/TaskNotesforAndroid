package com.tasknotes.android.data.tasksync

import android.util.Log

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.data.settings.FieldMappers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.yaml.snakeyaml.Yaml
import java.io.BufferedReader

class VaultTaskScanner(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    suspend fun scanTasks(vaultUri: Uri, settings: TaskNotesSettings): List<TaskInfo> = withContext(dispatcher) {
        val root = DocumentFile.fromTreeUri(context, vaultUri)
            ?: return@withContext emptyList<TaskInfo>().also { Log.w(TAG, "Tree URI invalid: $vaultUri") }
        val startFolder = resolveStartFolder(root, settings.tasksFolder)
            ?: return@withContext emptyList<TaskInfo>().also { Log.w(TAG, "Tasks folder not found for ${settings.tasksFolder}") }

        val mapper = FieldMappers(settings)
        val results = mutableListOf<TaskInfo>()
        traverseFolder(startFolder, initialSegments(settings.tasksFolder), mapper, results)
        Log.d(TAG, "scanTasks: found ${results.size} tasks in ${settings.tasksFolder}")
        results
    }

    private fun resolveStartFolder(root: DocumentFile, tasksFolder: String?): DocumentFile? {
        val segments = initialSegments(tasksFolder)
        if (segments.isEmpty()) return root
        var current: DocumentFile? = root
        for (segment in segments) {
            current = current?.findFile(segment)
            if (current == null || !current.isDirectory) return null
        }
        return current
    }

    private fun initialSegments(path: String?): List<String> {
        if (path.isNullOrBlank() || path == "/") return emptyList()
        return path.split('/').filter { it.isNotBlank() }
    }

    private fun traverseFolder(
        folder: DocumentFile,
        pathSegments: List<String>,
        mapper: FieldMappers,
        collector: MutableList<TaskInfo>
    ) {
        folder.listFiles().forEach { child ->
            val name = child.name ?: return@forEach
            val currentPath = pathSegments + name
            if (child.isDirectory) {
                Log.d(TAG, "Scanning directory: ${currentPath.joinToString("/")}")
                traverseFolder(child, currentPath, mapper, collector)
            } else if (child.isFile && name.endsWith(".md", ignoreCase = true)) {
                Log.d(TAG, "Scanning file: ${currentPath.joinToString("/")}")
                context.contentResolver.openInputStream(child.uri)?.use { inputStream ->
                    val reader = inputStream.bufferedReader()
                    val frontmatter = extractFrontmatter(reader)
                    if (frontmatter != null) {
                        val relativePath = currentPath.joinToString("/")
                        Log.d(TAG, "Frontmatter for $relativePath: $frontmatter")
                        val task = mapper.mapFrontmatter(frontmatter, relativePath)
                        if (task != null) {
                            Log.d(TAG, "Parsed task: ${task.title}, recurrence: ${task.recurrence}, scheduled: ${task.scheduled}")
                            collector.add(task)
                        } else {
                            Log.d(TAG, "Skipping note at $relativePath - missing required fields")
                        }
                    } else {
                        Log.d(TAG, "No frontmatter for note ${child.uri}")
                    }
                }
            }
        }
    }

    private fun extractFrontmatter(reader: BufferedReader): Map<String, Any?>? {
        reader.mark(4096)
        val first = reader.readLine() ?: return null
        if (first.trim() != "---") {
            reader.reset()
            return null
        }

        val yamlBuilder = StringBuilder()
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            if (line?.trim() == "---") break
            yamlBuilder.appendLine(line)
        }

        val yamlContent = yamlBuilder.toString()
        if (yamlContent.isBlank()) return null
        return try {
            @Suppress("UNCHECKED_CAST")
            Yaml().load<Map<String, Any?>>(yamlContent)
        } catch (_: Exception) {
            null
        }
    }
}

private const val TAG = "VaultTaskScanner"
