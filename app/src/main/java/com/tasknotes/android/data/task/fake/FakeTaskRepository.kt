package com.tasknotes.android.data.task.fake

import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.data.task.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Temporary in-memory task repository. Future iterations will replace this
 * with a Room-backed cache populated from the user's Obsidian vault.
 */
class FakeTaskRepository : TaskRepository {

    private val tasksState = MutableStateFlow<List<TaskInfo>>(emptyList())

    override fun observeTasks(): Flow<List<TaskInfo>> = tasksState.asStateFlow()

    override suspend fun clear() {
        tasksState.value = emptyList()
    }

    override suspend fun replaceAll(tasks: List<TaskInfo>) {
        tasksState.value = tasks
    }
}
