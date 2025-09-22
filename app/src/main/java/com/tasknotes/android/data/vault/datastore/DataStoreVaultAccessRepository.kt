package com.tasknotes.android.data.vault.datastore

import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.tasknotes.android.data.vault.VaultAccessRepository
import com.tasknotes.android.data.vault.VaultSelection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class DataStoreVaultAccessRepository(
    private val dataStore: DataStore<Preferences>
) : VaultAccessRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _selection = MutableStateFlow<VaultSelection>(VaultSelection.None)
    override val selection: StateFlow<VaultSelection> = _selection.asStateFlow()

    init {
        scope.launch {
            dataStore.data
                .map { prefs ->
                    val isSample = prefs[SAMPLE_MODE] ?: false
                    val uriValue = prefs[VAULT_URI]
                    when {
                        isSample -> VaultSelection.Sample
                        !uriValue.isNullOrBlank() -> VaultSelection.Persisted(Uri.parse(uriValue))
                        else -> VaultSelection.None
                    }
                }
                .collect { choice -> _selection.value = choice }
        }
    }

    override suspend fun useSample() {
        dataStore.edit { prefs ->
            prefs[SAMPLE_MODE] = true
            prefs.remove(VAULT_URI)
        }
    }

    override suspend fun persistVault(uri: Uri) {
        dataStore.edit { prefs ->
            prefs[SAMPLE_MODE] = false
            prefs[VAULT_URI] = uri.toString()
        }
    }

    override suspend fun clearSelection() {
        dataStore.edit { prefs ->
            prefs.remove(SAMPLE_MODE)
            prefs.remove(VAULT_URI)
        }
    }

    private companion object {
        val SAMPLE_MODE = booleanPreferencesKey("sample_mode")
        val VAULT_URI = stringPreferencesKey("vault_uri")
    }
}
