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
import com.tasknotes.android.data.taskwrite.TaskCreationRequest
import com.tasknotes.android.data.taskwrite.TaskWriteManager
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
    private val taskSyncManager: TaskSyncManager,
    private val taskWriteManager: TaskWriteManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<AppUiState>(AppUiState.Loading)
    private var currentVaultUri: Uri? = null
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        observeVaultSelection()
        observeTaskStream()
    }

    private fun observeVaultSelection() {
        viewModelScope.launch {
            vaultAccessRepository.selection.collect { selection ->
                when (selection) {
                    VaultSelection.None -> {
                        currentVaultUri = null
                        _uiState.value = AppUiState.Onboarding()
                    }
                    VaultSelection.Sample -> {
                        currentVaultUri = null
                        loadSampleDashboard()
                    }
                    is VaultSelection.Persisted -> {
                        currentVaultUri = selection.uri
                        loadVaultDashboard(selection.uri)
                    }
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

    fun createTask(request: TaskCreationRequest) {
        val currentState = _uiState.value
        if (currentState !is AppUiState.Dashboard) return
        viewModelScope.launch {
            if (currentState.isSampleData) {
                val defaults = currentState.settings
                val contexts = if (request.contexts.isEmpty()) defaults.taskCreationDefaults.defaultContexts else request.contexts
                val projects = if (request.projects.isEmpty()) defaults.taskCreationDefaults.defaultProjects else request.projects
                val tagsFromDefaults = defaults.taskCreationDefaults.defaultTags
                val tags = (request.tags + tagsFromDefaults).distinct().toMutableList()
                if (defaults.taskTag.isNotBlank() && !tags.contains(defaults.taskTag)) {
                    tags.add(0, defaults.taskTag)
                }
                val newTask = TaskInfo(
                    path = "sample/${System.currentTimeMillis()}.md",
                    title = request.title.ifBlank { "Untitled" },
                    status = request.status ?: defaults.defaultTaskStatus,
                    priority = request.priority ?: defaults.defaultTaskPriority,
                    due = request.due,
                    scheduled = request.scheduled,
                    contexts = contexts,
                    projects = projects,
                    tags = tags,
                    archived = false,
                    reminders = request.reminders
                )
                val updated = currentState.tasks + newTask
                taskRepository.replaceAll(updated)
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(tasks = updated) else state
                }
                return@launch
            }

            val vaultUri = currentVaultUri ?: return@launch
            _uiState.update { state ->
                if (state is AppUiState.Dashboard) state.copy(isSyncing = true, syncError = null) else state
            }
            try {
                taskWriteManager.createTask(currentState.settings, vaultUri, request)
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(isSyncing = false, syncError = null) else state
                }
            } catch (error: Exception) {
                Log.e(TAG, "Failed to create task", error)
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(
                        isSyncing = false,
                        syncError = error.localizedMessage ?: "Unable to create task"
                    ) else state
                }
            }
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
