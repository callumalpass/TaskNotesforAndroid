package com.tasknotes.android.data.parser

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

/**
 * Convenience loader that reads the TaskNotes configuration JSON from an
 * input stream and delegates parsing to [TaskNotesSettingsParser]. The stream
 * is expected to point at the plugin's `data.json` file inside the user's
 * Obsidian vault.
 */
class VaultSettingsLoader(
    private val parser: TaskNotesSettingsParser = TaskNotesSettingsParser()
) {
    suspend fun loadFromStream(stream: InputStream) = withContext(Dispatchers.IO) {
        stream.bufferedReader().use { reader ->
            parser.parse(reader.readText())
        }
    }
}
