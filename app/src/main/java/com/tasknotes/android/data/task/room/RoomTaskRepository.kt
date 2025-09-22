package com.tasknotes.android.data.task.room

import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.data.local.db.TaskDao
import com.tasknotes.android.data.local.db.toEntity
import com.tasknotes.android.data.local.db.toTaskInfo
import com.tasknotes.android.data.task.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

class RoomTaskRepository(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun observeTasks(): Flow<List<TaskInfo>> = taskDao.observeTasks()
        .onStart { emit(emptyList()) }
        .map { entities -> entities.map { it.toTaskInfo() } }

    override suspend fun replaceAll(tasks: List<TaskInfo>) {
        val now = System.currentTimeMillis()
        val entities = tasks.map { it.toEntity(now) }
        taskDao.replaceAll(entities)
    }

    override suspend fun clear() {
        taskDao.clear()
    }
}
