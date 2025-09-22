package com.tasknotes.android.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tasknotes.android.core.model.StatusConfig
import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.core.model.TaskNotesSettings

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    settings: TaskNotesSettings,
    tasks: List<TaskInfo>,
    vaultLabel: String?,
    isSampleData: Boolean,
    isSyncing: Boolean,
    syncError: String?,
    onQuickAddClick: () -> Unit,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "Agenda")
                        vaultLabel?.let { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    TextButton(onClick = onResetClick) {
                        Text(text = "Change Vault")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onQuickAddClick) {
                Text(text = "+", style = MaterialTheme.typography.titleLarge)
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSampleData) {
                item(key = "sample-banner") {
                    SampleDataBanner()
                }
            }
            if (!syncError.isNullOrBlank()) {
                item(key = "sync-error") {
                    SyncErrorBanner(message = syncError)
                }
            }
            if (isSyncing) {
                item(key = "sync-indicator") {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                    )
                }
            }
            if (tasks.isEmpty() && !isSyncing) {
                item(key = "empty-state") {
                    DashboardEmptyState(isSampleData = isSampleData)
                }
            } else {
                items(tasks) { task ->
                    TaskCard(task = task, statusPalette = settings.customStatuses)
                }
            }
        }
    }
}

@Composable
private fun TaskCard(
    task: TaskInfo,
    statusPalette: List<StatusConfig>,
    modifier: Modifier = Modifier
) {
    val statusConfig = remember(task.status, statusPalette) {
        statusPalette.firstOrNull { it.value == task.status }
    }
    val statusColor = statusConfig?.color?.toComposeColor() ?: MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.weight(1f))
                StatusChip(text = statusConfig?.label ?: task.status, color = statusColor)
            }

            if (task.due != null || task.scheduled != null) {
                Row(modifier = Modifier.padding(top = 8.dp)) {
                    task.due?.let {
                        Text(
                            text = "Due $it",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (task.due != null && task.scheduled != null) {
                        Spacer(modifier = Modifier.size(12.dp))
                    }
                    task.scheduled?.let {
                        Text(
                            text = "Scheduled $it",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (task.projects.isNotEmpty() || task.contexts.isNotEmpty()) {
                Text(
                    text = buildString {
                        if (task.projects.isNotEmpty()) {
                            append(task.projects.joinToString(prefix = "Projects: "))
                        }
                        if (task.contexts.isNotEmpty()) {
                            if (isNotEmpty()) append(" • ")
                            append(task.contexts.joinToString(prefix = "Contexts: "))
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier
            .background(color = color, shape = RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    )
}

private fun String.toComposeColor(): Color? = try {
    Color(android.graphics.Color.parseColor(this))
} catch (ignored: IllegalArgumentException) {
    null
}

@Composable
private fun SampleDataBanner() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Sample data",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Connect a vault to see your Obsidian tasks.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SyncErrorBanner(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Sync issue",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun DashboardEmptyState(isSampleData: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val message = if (isSampleData) {
                "Sample workspace loaded, but no example tasks are available."
            } else {
                "No tasks found in the selected vault. Create a task in Obsidian to see it here."
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
