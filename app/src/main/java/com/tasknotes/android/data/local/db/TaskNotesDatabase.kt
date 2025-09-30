package com.tasknotes.android.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(entities = [TaskEntity::class], version = 2, exportSchema = false)
@TypeConverters(TaskConverters::class)
abstract class TaskNotesDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
}
