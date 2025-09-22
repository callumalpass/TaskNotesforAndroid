package com.tasknotes.android.data.fake

import android.net.Uri
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.core.sample.SampleData
import com.tasknotes.android.data.SettingsRepository

/**
 * Temporary repository that returns in-memory sample data. This lets us wire
 * the Compose UI and data model plumbing before integrating with the
 * Storage Access Framework and the real Obsidian vault.
 */
class FakeSettingsRepository : SettingsRepository {
    override suspend fun loadSampleSettings(): TaskNotesSettings = SampleData.sampleSettings()
    override suspend fun loadVaultSettings(vaultUri: Uri): TaskNotesSettings = SampleData.sampleSettings()
}
