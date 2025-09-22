package com.tasknotes.android.data.vault

import android.net.Uri
import kotlinx.coroutines.flow.StateFlow

interface VaultAccessRepository {
    val selection: StateFlow<VaultSelection>
    suspend fun useSample()
    suspend fun persistVault(uri: Uri)
    suspend fun clearSelection()
}

sealed interface VaultSelection {
    data object None : VaultSelection
    data object Sample : VaultSelection
    data class Persisted(val uri: Uri) : VaultSelection
}
