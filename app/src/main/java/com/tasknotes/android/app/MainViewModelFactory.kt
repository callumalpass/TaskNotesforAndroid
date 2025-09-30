package com.tasknotes.android.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tasknotes.android.data.SettingsRepository
import com.tasknotes.android.data.notification.TaskReminderManager
import com.tasknotes.android.data.task.TaskRepository
import com.tasknotes.android.data.vault.VaultAccessRepository
import com.tasknotes.android.data.tasksync.TaskSyncManager
import com.tasknotes.android.data.taskwrite.TaskWriteManager

class MainViewModelFactory(
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository,
    private val vaultAccessRepository: VaultAccessRepository,
    private val taskSyncManager: TaskSyncManager,
    private val taskWriteManager: TaskWriteManager,
    private val reminderManager: TaskReminderManager
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(settingsRepository, taskRepository, vaultAccessRepository, taskSyncManager, taskWriteManager, reminderManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
