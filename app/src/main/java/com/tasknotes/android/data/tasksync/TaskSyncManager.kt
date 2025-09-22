package com.tasknotes.android.data.tasksync

import android.net.Uri
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.core.model.TaskNotesSettings
import com.tasknotes.android.data.task.TaskRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TaskSyncManager(
    private val repository: TaskRepository,
    private val scanner: VaultTaskScanner,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    suspend fun seedSampleTasks(sampleTasks: List<TaskInfo>): List<TaskInfo> = withContext(dispatcher) {
        repository.replaceAll(sampleTasks)
        sampleTasks
    }

    suspend fun syncVaultTasks(uri: Uri, settings: TaskNotesSettings): List<TaskInfo> = withContext(dispatcher) {
        val tasks = scanner.scanTasks(uri, settings)
        repository.replaceAll(tasks)
        tasks
    }
}
