package com.tasknotes.android.app

import android.content.Context
import com.tasknotes.android.data.SettingsRepository
import androidx.room.Room
import com.tasknotes.android.data.notification.TaskReminderManager
import com.tasknotes.android.data.task.TaskRepository
import com.tasknotes.android.data.task.room.RoomTaskRepository
import com.tasknotes.android.data.vault.VaultAccessRepository
import com.tasknotes.android.data.vault.datastore.DataStoreVaultAccessRepository
import com.tasknotes.android.data.settings.VaultSettingsRepository
import com.tasknotes.android.data.tasksync.TaskSyncManager
import com.tasknotes.android.data.tasksync.VaultTaskScanner
import com.tasknotes.android.data.taskwrite.TaskMarkdownWriter
import com.tasknotes.android.data.taskwrite.TaskWriteManager
import com.tasknotes.android.data.local.db.TaskNotesDatabase
import com.tasknotes.android.vaultPreferencesDataStore

class AppContainer(context: Context) {
    private val database: TaskNotesDatabase = Room.databaseBuilder(
        context.applicationContext,
        TaskNotesDatabase::class.java,
        "tasknotes.db"
    ).fallbackToDestructiveMigration().build()

    val settingsRepository: SettingsRepository = VaultSettingsRepository(context)
    val taskRepository: TaskRepository = RoomTaskRepository(database.taskDao())
    private val taskScanner = VaultTaskScanner(context)
    private val markdownWriter = TaskMarkdownWriter(context)
    val taskSyncManager: TaskSyncManager = TaskSyncManager(taskRepository, taskScanner)
    val taskWriteManager: TaskWriteManager = TaskWriteManager(markdownWriter, taskSyncManager)
    val reminderManager: TaskReminderManager = TaskReminderManager(context)
    val vaultAccessRepository: VaultAccessRepository =
        DataStoreVaultAccessRepository(context.vaultPreferencesDataStore)
}
