package com.tasknotes.android.data

import android.net.Uri
import com.tasknotes.android.core.model.TaskNotesSettings

interface SettingsRepository {
    suspend fun loadSampleSettings(): TaskNotesSettings
    suspend fun loadVaultSettings(vaultUri: Uri): TaskNotesSettings
}
