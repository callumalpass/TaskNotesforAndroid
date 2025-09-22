package com.tasknotes.android.data.task

import com.tasknotes.android.core.model.TaskInfo
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    fun observeTasks(): Flow<List<TaskInfo>>
    suspend fun clear()
    suspend fun replaceAll(tasks: List<TaskInfo>)
}
