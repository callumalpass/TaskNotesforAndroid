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
import com.tasknotes.android.data.notification.TaskReminderManager
import com.tasknotes.android.data.task.TaskFilters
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
    private val taskWriteManager: TaskWriteManager,
    private val reminderManager: TaskReminderManager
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
                Log.d(TAG, "observeTaskStream: Received ${tasks.size} tasks from repository")
                tasks.forEach { task ->
                    Log.d(TAG, "Task: ${task.title}, recurrence: ${task.recurrence}, scheduled: ${task.scheduled}")
                }

                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) {
                        val todaysTasks = TaskFilters.filterTodaysTasks(tasks)

                        // Schedule reminders for tasks if notifications are enabled
                        if (state.settings.enableNotifications) {
                            todaysTasks.forEach { task ->
                                reminderManager.scheduleRemindersForTask(task, state.settings)
                            }
                        }

                        state.copy(tasks = todaysTasks)
                    } else state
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
                // Handle sample data mode
                val defaults = currentState.settings
                val contexts = request.contexts.ifEmpty { defaults.taskCreationDefaults.defaultContexts }
                val projects = request.projects.ifEmpty { defaults.taskCreationDefaults.defaultProjects }
                val tagsFromDefaults = defaults.taskCreationDefaults.defaultTags
                val tags = (request.tags + tagsFromDefaults).distinct().toMutableList()
                if (defaults.taskTag.isNotBlank() && !tags.contains(defaults.taskTag)) {
                    tags.add(0, defaults.taskTag)
                }
                val targetFolder = request.targetFolder ?: defaults.taskCreationDefaults.defaultFolder ?: "/"
                val newTask = TaskInfo(
                    path = "$targetFolder/${System.currentTimeMillis()}.md",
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

            // Handle real vault mode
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

    fun onVaultUriSelectionFailed() {
        _uiState.value = AppUiState.Onboarding(
            errorMessage = "Failed to get permissions to access the selected folder. Please try again."
        )
    }

    fun refreshTasks() {
        val vaultUri = currentVaultUri ?: return
        viewModelScope.launch {
            loadVaultDashboard(vaultUri)
        }
    }

    fun onResetRequested() {
        viewModelScope.launch {
            taskRepository.clear()
            vaultAccessRepository.clearSelection()
        }
    }

    fun updateTaskStatus(task: TaskInfo, newStatus: String) {
        val currentState = _uiState.value
        if (currentState !is AppUiState.Dashboard) return

        viewModelScope.launch {
            if (currentState.isSampleData) {
                // Handle sample data mode
                val updatedTask = handleStatusChange(task, newStatus, currentState.settings)
                val updated = currentState.tasks.map {
                    if (it.path == task.path) updatedTask else it
                }
                taskRepository.replaceAll(updated)
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(tasks = updated) else state
                }
                return@launch
            }

            // Handle real vault mode
            val vaultUri = currentVaultUri ?: return@launch
            _uiState.update { state ->
                if (state is AppUiState.Dashboard) state.copy(isSyncing = true, syncError = null) else state
            }
            try {
                val updatedTask = handleStatusChange(task, newStatus, currentState.settings)
                taskWriteManager.updateTask(currentState.settings, vaultUri, updatedTask)
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(isSyncing = false, syncError = null) else state
                }
            } catch (error: Exception) {
                Log.e(TAG, "Failed to update task status", error)
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(
                        isSyncing = false,
                        syncError = error.localizedMessage ?: "Unable to update task"
                    ) else state
                }
            }
        }
    }

    private fun handleStatusChange(task: TaskInfo, newStatus: String, settings: TaskNotesSettings): TaskInfo {
        // Check if task is recurring and being marked complete
        if (!task.recurrence.isNullOrBlank()) {
            // Get the status configuration
            val statusConfig = settings.customStatuses.find { it.value == newStatus }
            val isCompletingTask = statusConfig?.isCompleted == true

            if (isCompletingTask) {
                // For recurring tasks: add today to completeInstances and update scheduled/due dates
                val today = java.time.LocalDate.now().toString()
                val updatedCompleteInstances = (task.completeInstances + today).distinct()

                // Calculate next occurrence
                val (nextScheduled, nextDue) = com.tasknotes.android.data.recurrence.RecurrenceUtils
                    .updateToNextScheduledOccurrence(
                        task.copy(completeInstances = updatedCompleteInstances),
                        maintainDueOffset = true
                    )

                // Ensure DTSTART is present in recurrence rule
                val updatedRecurrence = com.tasknotes.android.data.recurrence.RecurrenceUtils
                    .addDTSTARTToRecurrenceRule(task) ?: task.recurrence

                return task.copy(
                    completeInstances = updatedCompleteInstances,
                    scheduled = nextScheduled,
                    due = nextDue,
                    recurrence = updatedRecurrence
                )
            } else {
                // Unmarking - just update status, keep recurrence data
                return task.copy(status = newStatus)
            }
        } else {
            // Non-recurring task: just update status
            return task.copy(status = newStatus)
        }
    }

    fun updateTask(updatedTask: TaskInfo) {
        val currentState = _uiState.value
        if (currentState !is AppUiState.Dashboard) return

        viewModelScope.launch {
            if (currentState.isSampleData) {
                // Handle sample data mode
                val updated = currentState.tasks.map {
                    if (it.path == updatedTask.path) updatedTask else it
                }
                taskRepository.replaceAll(updated)
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(tasks = updated) else state
                }
                return@launch
            }

            // Handle real vault mode
            val vaultUri = currentVaultUri ?: return@launch
            _uiState.update { state ->
                if (state is AppUiState.Dashboard) state.copy(isSyncing = true, syncError = null) else state
            }
            try {
                taskWriteManager.updateTask(currentState.settings, vaultUri, updatedTask)
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(isSyncing = false, syncError = null) else state
                }
            } catch (error: Exception) {
                Log.e(TAG, "Failed to update task", error)
                _uiState.update { state ->
                    if (state is AppUiState.Dashboard) state.copy(
                        isSyncing = false,
                        syncError = error.localizedMessage ?: "Unable to update task"
                    ) else state
                }
            }
        }
    }
}

private const val TAG = "MainViewModel"
