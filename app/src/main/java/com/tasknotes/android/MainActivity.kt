package com.tasknotes.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tasknotes.android.app.MainViewModel
import com.tasknotes.android.app.MainViewModelFactory
import com.tasknotes.android.ui.TaskNotesApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appContainer = (application as TaskNotesApplication).appContainer
            val factory = remember {
                MainViewModelFactory(
                    settingsRepository = appContainer.settingsRepository,
                    taskRepository = appContainer.taskRepository,
                    vaultAccessRepository = appContainer.vaultAccessRepository,
                    taskSyncManager = appContainer.taskSyncManager,
                    taskWriteManager = appContainer.taskWriteManager,
                    reminderManager = appContainer.reminderManager
                )
            }
            val mainViewModel: MainViewModel = viewModel(factory = factory)
            TaskNotesApp(viewModel = mainViewModel)
        }
    }
}
