package com.tasknotes.android.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Transaction
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY lastModifiedEpochMillis DESC")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(tasks: List<TaskEntity>) {
        clear()
        upsertTasks(tasks)
    }
}
