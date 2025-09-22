package com.tasknotes.android.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tasknotes.android.data.SettingsRepository
import com.tasknotes.android.data.task.TaskRepository
import com.tasknotes.android.data.vault.VaultAccessRepository
import com.tasknotes.android.data.tasksync.TaskSyncManager

class MainViewModelFactory(
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository,
    private val vaultAccessRepository: VaultAccessRepository,
    private val taskSyncManager: TaskSyncManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(settingsRepository, taskRepository, vaultAccessRepository, taskSyncManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
