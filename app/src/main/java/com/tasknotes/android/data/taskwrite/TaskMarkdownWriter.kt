package com.tasknotes.android.data.taskwrite

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.Yaml
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TaskMarkdownWriter(
    private val context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    private val yaml = Yaml(DumperOptions().apply {
        defaultFlowStyle = DumperOptions.FlowStyle.BLOCK
        indent = 2
    })

    suspend fun createTaskFile(
        vaultUri: Uri,
        basePathSegments: List<String>,
        suggestedFileName: String,
        body: String?,
        frontmatterBuilder: (relativePath: String) -> Map<String, Any?>
    ): String = withContext(dispatcher) {
        val root = DocumentFile.fromTreeUri(context, vaultUri)
            ?: throw IllegalArgumentException("Invalid vault URI: $vaultUri")

        val parent = ensureDirectories(root, basePathSegments, allowCreate = true)
            ?: throw IllegalStateException("Unable to create folder structure at ${basePathSegments.joinToString("/")}")

        val uniqueFileName = resolveUniqueFileName(parent, suggestedFileName)
        val relativePath = (basePathSegments + uniqueFileName).joinToString("/")
        val frontmatter = frontmatterBuilder(relativePath)

        val file = parent.createFile(MIME_MARKDOWN, uniqueFileName)
            ?: throw IllegalStateException("Unable to create file $uniqueFileName")

        writeMarkdown(file, frontmatter, body)
        relativePath
    }

    suspend fun updateTaskFile(
        vaultUri: Uri,
        relativePath: String,
        frontmatter: Map<String, Any?>,
        body: String?
    ) = withContext(dispatcher) {
        val root = DocumentFile.fromTreeUri(context, vaultUri)
            ?: throw IllegalArgumentException("Invalid vault URI: $vaultUri")
        val segments = relativePath.split('/').filter { it.isNotBlank() }
        require(segments.isNotEmpty()) { "Task path cannot be empty" }

        val parent = ensureDirectories(root, segments.dropLast(1), allowCreate = false)
            ?: throw IllegalStateException("Task folder not found for $relativePath")

        val fileName = segments.last()
        val file = parent.findFile(fileName)
            ?: throw IllegalStateException("Task file $relativePath not found")

        writeMarkdown(file, frontmatter, body)
    }

    private fun writeMarkdown(file: DocumentFile, frontmatter: Map<String, Any?>, body: String?) {
        val yamlContent = yaml.dump(frontmatter).trimEnd()
        val content = buildString {
            appendLine("---")
            appendLine(yamlContent)
            appendLine("---")
            if (!body.isNullOrBlank()) {
                appendLine(body)
            }
        }

        context.contentResolver.openOutputStream(file.uri, "w")?.use { outputStream ->
            outputStream.writer(Charsets.UTF_8).use { writer ->
                writer.write(content)
            }
        } ?: throw IllegalStateException("Unable to open output stream for ${file.uri}")
    }

    private fun ensureDirectories(
        root: DocumentFile,
        segments: List<String>,
        allowCreate: Boolean
    ): DocumentFile? {
        var current: DocumentFile? = root
        for (segment in segments) {
            current = current?.findFile(segment)
                ?: if (allowCreate) current?.createDirectory(segment) else null
            if (current == null || !current.isDirectory) return null
        }
        return current
    }

    private fun resolveUniqueFileName(parent: DocumentFile, suggested: String): String {
        val base = sanitizeFileName(suggested.removeSuffix(".md"))
        var attempt = "$base.md"
        var counter = 1
        while (parent.findFile(attempt) != null) {
            attempt = "$base-$counter.md"
            counter += 1
        }
        return attempt
    }

    private fun sanitizeFileName(raw: String): String {
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        val cleaned = normalized.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9-_]+"), "-")
            .trim('-')
        return cleaned.ifBlank { timeStamp() }
    }

    private fun timeStamp(): String = formatter.format(Date())

    companion object {
        private const val MIME_MARKDOWN = "text/markdown"
        private val ILLEGAL_FILENAME_CHARS = Regex("[\\\\/:*?\"<>|]")
        private val formatter = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
    }
}
