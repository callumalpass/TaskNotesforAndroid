package com.tasknotes.android.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tasknotes.android.app.AppUiState
import com.tasknotes.android.app.MainViewModel
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.feature.dashboard.DashboardScreen
import com.tasknotes.android.feature.onboarding.OnboardingScreen
import com.tasknotes.android.ui.components.EnhancedTaskCreationModal
import com.tasknotes.android.ui.components.TaskEditModal
import com.tasknotes.android.ui.theme.TaskNotesTheme

@Composable
fun TaskNotesApp(viewModel: MainViewModel) {
    TaskNotesTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val activity = LocalContext.current as? Activity
        val showQuickAddState = remember { mutableStateOf(false) }
        val taskToEdit = remember { mutableStateOf<TaskInfo?>(null) }

        val vaultPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree()
        ) { uri: Uri? ->
            if (uri != null && activity != null) {
                if (takePersistableAccess(activity, uri)) {
                    viewModel.onVaultUriSelected(uri)
                } else {
                    viewModel.onVaultUriSelectionFailed()
                }
            }
        }

        when (val state = uiState) {
            is AppUiState.Onboarding -> OnboardingScreen(
                onExploreSampleClick = viewModel::onExploreSampleRequested,
                onChooseVaultClick = { vaultPickerLauncher.launch(null) },
                errorMessage = state.errorMessage
            )

            is AppUiState.Dashboard -> {
                DashboardScreen(
                    settings = state.settings,
                    tasks = state.tasks,
                    vaultLabel = state.vaultLabel,
                    isSampleData = state.isSampleData,
                    isSyncing = state.isSyncing,
                    syncError = state.syncError,
                    onQuickAddClick = { showQuickAddState.value = true },
                    onTaskClick = { task ->
                        taskToEdit.value = task
                    },
                    onStatusChange = { task, newStatus ->
                        viewModel.updateTaskStatus(task, newStatus)
                    },
                    onResetClick = viewModel::onResetRequested,
                    onRefreshClick = viewModel::refreshTasks
                )

                if (showQuickAddState.value) {
                    EnhancedTaskCreationModal(
                        settings = state.settings,
                        onDismiss = { showQuickAddState.value = false },
                        onConfirm = { request ->
                            viewModel.createTask(request)
                            showQuickAddState.value = false
                        }
                    )
                }

                taskToEdit.value?.let { task ->
                    TaskEditModal(
                        task = task,
                        settings = state.settings,
                        onDismiss = { taskToEdit.value = null },
                        onSave = { updatedTask ->
                            viewModel.updateTask(updatedTask)
                            taskToEdit.value = null
                        }
                    )
                }
            }

            AppUiState.Loading -> LoadingScreen()
        }
    }
}

private fun takePersistableAccess(activity: Activity, uri: Uri): Boolean {
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    try {
        activity.contentResolver.takePersistableUriPermission(uri, flags)
        return true
    } catch (e: SecurityException) {
        Log.e("TaskNotesApp", "Failed to take persistable URI permission", e)
        return false
    }
}

@Composable
private fun LoadingScreen(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        CircularProgressIndicator(
            modifier = Modifier.align(Alignment.Center),
            color = MaterialTheme.colorScheme.primary
        )
    }
}