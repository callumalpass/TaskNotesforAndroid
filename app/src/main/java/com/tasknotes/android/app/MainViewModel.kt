package com.tasknotes.android.app

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import com.tasknotes.android.core.sample.SampleData
import androidx.lifecycle.viewModelScope
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.data.SettingsRepository
import com.tasknotes.android.data.task.TaskRepository
import com.tasknotes.android.data.tasksync.TaskSyncManager
import com.tasknotes.android.data.vault.VaultAccessRepository
import com.tasknotes.android.data.vault.VaultSelection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AppUiState {
    data object Loading : AppUiState
    data class Onboarding(val errorMessage: String? = null) : AppUiState
    data class Dashboard(
        val settings: TaskNotesSettings,
        val tasks: List<TaskInfo>,
        val vaultLabel: String? = null,
        val isSampleData: Boolean = false,
        val isSyncing: Boolean = false,
        val syncError: String? = null
    ) : AppUiState
}

class MainViewModel(
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository,
    private val vaultAccessRepository: VaultAccessRepository,
    private val taskSyncManager: TaskSyncManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<AppUiState>(AppUiState.Loading)
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        observeVaultSelection()
        observeTaskStream()
    }

    private fun observeVaultSelection() {
        viewModelScope.launch {
            vaultAccessRepository.selection.collect { selection ->
                when (selection) {
                    VaultSelection.None -> _uiState.value = AppUiState.Onboarding()
                    VaultSelection.Sample -> loadSampleDashboard()
                    is VaultSelection.Persisted -> loadVaultDashboard(selection.uri)
                }
            }
        }
    }

    private fun observeTaskStream() {
        viewModelScope.launch {
            taskRepository.observeTasks().collect { tasks ->
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(tasks = tasks) else state
                }
            }
        }
    }

    private suspend fun loadSampleDashboard() {
        _uiState.value = AppUiState.Loading
        val settings = settingsRepository.loadSampleSettings()
        val tasks = taskSyncManager.seedSampleTasks(SampleData.sampleTasks())
        _uiState.value = AppUiState.Dashboard(
            settings = settings,
            tasks = tasks,
            vaultLabel = "Sample preview",
            isSampleData = true,
            isSyncing = false,
            syncError = null
        )
    }

    private suspend fun loadVaultDashboard(uri: Uri) {
        _uiState.value = AppUiState.Loading
        val settings = try {
            settingsRepository.loadVaultSettings(uri)
        } catch (error: Exception) {
            Log.e(TAG, "Failed to load vault settings", error)
            vaultAccessRepository.clearSelection()
            _uiState.value = AppUiState.Onboarding(
                errorMessage = "Could not read TaskNotes settings from the selected vault. Please choose a different folder."
            )
            return
        }

        val label = uri.lastPathSegment ?: uri.toString()
        _uiState.value = AppUiState.Dashboard(
            settings = settings,
            tasks = emptyList(),
            vaultLabel = label,
            isSampleData = false,
            isSyncing = true,
            syncError = null
        )

        try {
            Log.d(TAG, "Syncing vault tasks from $uri")
            val tasks = taskSyncManager.syncVaultTasks(uri, settings)
            Log.d(TAG, "Synced ${tasks.size} tasks from vault")
            _uiState.update { state ->
                if (state is AppUiState.Dashboard) state.copy(
                    tasks = tasks,
                    isSyncing = false,
                    syncError = null
                ) else state
            }
        } catch (error: Exception) {
            Log.e(TAG, "Failed to sync tasks", error)
            _uiState.update { state ->
                if (state is AppUiState.Dashboard) state.copy(
                    isSyncing = false,
                    syncError = "Unable to read tasks from the selected vault. Check that your TaskNotes notes include valid frontmatter."
                ) else state
            }
        }
    }

    fun onExploreSampleRequested() {
        viewModelScope.launch {
            vaultAccessRepository.useSample()
        }
    }

    fun onVaultUriSelected(uri: Uri) {
        viewModelScope.launch {
            vaultAccessRepository.persistVault(uri)
        }
    }

    fun onResetRequested() {
        viewModelScope.launch {
            taskRepository.clear()
            vaultAccessRepository.clearSelection()
        }
    }
}

private const val TAG = "MainViewModel"
