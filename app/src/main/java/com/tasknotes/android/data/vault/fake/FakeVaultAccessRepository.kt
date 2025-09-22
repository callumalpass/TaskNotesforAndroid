package com.tasknotes.android.data.vault.fake

import android.net.Uri
import com.tasknotes.android.data.vault.VaultAccessRepository
import com.tasknotes.android.data.vault.VaultSelection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Simple in-memory implementation that lets the view model exercise the vault
 * selection flow without persisting anything yet.
 */
class FakeVaultAccessRepository : VaultAccessRepository {

    private val _selection = MutableStateFlow<VaultSelection>(VaultSelection.None)
    override val selection: StateFlow<VaultSelection> = _selection.asStateFlow()

    override suspend fun useSample() {
        _selection.value = VaultSelection.Sample
    }

    override suspend fun persistVault(uri: Uri) {
        _selection.value = VaultSelection.Persisted(uri)
    }

    override suspend fun clearSelection() {
        _selection.value = VaultSelection.None
    }
}
