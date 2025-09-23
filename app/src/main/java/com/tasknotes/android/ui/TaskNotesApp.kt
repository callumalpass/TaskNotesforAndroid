package com.tasknotes.android.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.tasknotes.android.data.taskwrite.TaskCreationRequest
import com.tasknotes.android.feature.dashboard.DashboardScreen
import com.tasknotes.android.feature.onboarding.OnboardingScreen
import com.tasknotes.android.ui.theme.TaskNotesTheme

@Composable
fun TaskNotesApp(viewModel: MainViewModel) {
    TaskNotesTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val activity = LocalContext.current as? Activity
        val showQuickAddState = remember { mutableStateOf(false) }
        val quickAddTitleState = remember { mutableStateOf("") }
        val titleErrorState = remember { mutableStateOf<String?>(null) }
        val showQuickAdd = showQuickAddState.value
        val quickAddTitle = quickAddTitleState.value
        val titleError = titleErrorState.value

        val vaultPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocumentTree()
        ) { uri: Uri? ->
            if (uri != null && activity != null) {
                takePersistableAccess(activity, uri)
                viewModel.onVaultUriSelected(uri)
            }
        }

        when (val state = uiState) {
            is AppUiState.Onboarding -> OnboardingScreen(
                onExploreSampleClick = viewModel::onExploreSampleRequested,
                onChooseVaultClick = { vaultPickerLauncher.launch(null) },
                errorMessage = state.errorMessage
            )
            is AppUiState.Dashboard -> DashboardScreen(
                settings = state.settings,
                tasks = state.tasks,
                vaultLabel = state.vaultLabel,
                isSampleData = state.isSampleData,
                isSyncing = state.isSyncing,
                syncError = state.syncError,
                onQuickAddClick = { showQuickAddState.value = true },
                onResetClick = viewModel::onResetRequested
            )
            AppUiState.Loading -> LoadingScreen()
        }

        if (showQuickAdd) {
            QuickAddDialog(
                title = quickAddTitle,
                errorMessage = titleError,
                onTitleChange = { newValue ->
                    quickAddTitleState.value = newValue
                    if (titleErrorState.value != null && newValue.isNotBlank()) {
                        titleErrorState.value = null
                    }
                },
                onDismiss = {
                    showQuickAddState.value = false
                    quickAddTitleState.value = ""
                    titleErrorState.value = null
                },
                onConfirm = {
                    if (quickAddTitleState.value.isBlank()) {
                        titleErrorState.value = "Title cannot be empty"
                        return@QuickAddDialog
                    }
                    viewModel.createTask(TaskCreationRequest(title = quickAddTitleState.value.trim()))
                    showQuickAddState.value = false
                    quickAddTitleState.value = ""
                    titleErrorState.value = null
                }
            )
        }
    }
}

private fun takePersistableAccess(activity: Activity, uri: Uri) {
    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    try {
        activity.contentResolver.takePersistableUriPermission(uri, flags)
    } catch (ignored: SecurityException) {
        // If the permission cannot be persisted (e.g., user revoked previous grants),
        // continue without crashing. Future write attempts will handle the error path.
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

@Composable
private fun QuickAddDialog(
    title: String,
    errorMessage: String?,
    onTitleChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Quick task") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = onTitleChange,
                    label = { Text("Title") },
                    isError = errorMessage != null
                )
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}
