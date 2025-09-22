package com.tasknotes.android.data.settings

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.core.sample.SampleData
import com.tasknotes.android.data.SettingsRepository
import com.tasknotes.android.data.parser.VaultSettingsLoader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException

class VaultSettingsRepository(
    private val context: Context,
    private val loader: VaultSettingsLoader = VaultSettingsLoader(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : SettingsRepository {

    override suspend fun loadSampleSettings(): TaskNotesSettings = SampleData.sampleSettings()

    override suspend fun loadVaultSettings(vaultUri: Uri): TaskNotesSettings = withContext(ioDispatcher) {
        val tree = DocumentFile.fromTreeUri(context, vaultUri)
            ?: throw IllegalArgumentException("Invalid vault URI: $vaultUri")

        val dataFile = locateDataJson(tree)
            ?: throw FileNotFoundException("Unable to find data.json inside $vaultUri")

        context.contentResolver.openInputStream(dataFile.uri)?.use { stream ->
            loader.loadFromStream(stream)
        } ?: throw IOException("Failed to open data.json for reading")
    }

    private fun locateDataJson(root: DocumentFile): DocumentFile? {
        val obsidian = root.findFile(".obsidian") ?: return null
        val plugins = obsidian.findFile("plugins") ?: return null
        val tasknotes = plugins.findFile("tasknotes") ?: return null
        return tasknotes.findFile("data.json")
    }
}
