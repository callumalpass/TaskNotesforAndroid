package com.tasknotes.android.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import com.tasknotes.android.MainActivity
import com.tasknotes.android.R
import com.tasknotes.android.core.model.*
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class TaskReminderManager(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "task_reminders"
        private const val CHANNEL_NAME = "Task Reminders"
        private const val WORK_TAG = "task_reminder_sync"
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for task reminders"
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun scheduleRemindersForTask(task: TaskInfo, settings: TaskNotesSettings) {
        if (!settings.enableNotifications) return

        task.reminders.forEach { reminder ->
            scheduleReminder(task, reminder)
        }
    }

    private fun scheduleReminder(task: TaskInfo, reminder: TaskReminder) {
        val triggerTime = calculateTriggerTime(task, reminder) ?: return
        val now = System.currentTimeMillis()

        if (triggerTime <= now) return // Don't schedule past reminders

        val delay = triggerTime - now
        val workRequest = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    "task_title" to task.title,
                    "task_path" to task.path,
                    "reminder_id" to reminder.id
                )
            )
            .addTag("reminder_${task.path}_${reminder.id}")
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)
    }

    private fun calculateTriggerTime(task: TaskInfo, reminder: TaskReminder): Long? {
        return when (reminder.type) {
            ReminderType.ABSOLUTE -> {
                reminder.absoluteTime?.let { parseDateTime(it) }
            }
            ReminderType.RELATIVE -> {
                val anchorDate = when (reminder.relatedTo) {
                    ReminderAnchor.DUE -> task.due
                    ReminderAnchor.SCHEDULED -> task.scheduled
                    null -> task.scheduled ?: task.due
                }
                anchorDate?.let { date ->
                    reminder.offset?.let { offset ->
                        calculateRelativeTime(date, offset)
                    }
                }
            }
        }
    }

    private fun parseDateTime(dateTimeStr: String): Long? {
        return try {
            // Try parsing ISO datetime
            val dateTime = LocalDateTime.parse(dateTimeStr, DateTimeFormatter.ISO_DATE_TIME)
            dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        } catch (e: Exception) {
            try {
                // Try parsing date only (use 9 AM as default time)
                val date = LocalDate.parse(dateTimeStr, DateTimeFormatter.ISO_DATE)
                val dateTime = LocalDateTime.of(date, LocalTime.of(9, 0))
                dateTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            } catch (e2: Exception) {
                null
            }
        }
    }

    private fun calculateRelativeTime(baseDate: String, offsetStr: String): Long? {
        try {
            val baseMillis = parseDateTime(baseDate) ?: return null

            // Parse offset string like "15 minutes", "1 hour", "2 days"
            val parts = offsetStr.trim().split(" ")
            if (parts.size < 2) return null

            val value = parts[0].toIntOrNull() ?: return null
            val unit = parts[1].lowercase()

            val offsetMillis = when {
                unit.startsWith("minute") -> value * 60 * 1000L
                unit.startsWith("hour") -> value * 60 * 60 * 1000L
                unit.startsWith("day") -> value * 24 * 60 * 60 * 1000L
                unit.startsWith("week") -> value * 7 * 24 * 60 * 60 * 1000L
                else -> return null
            }

            return baseMillis - offsetMillis // Reminders are typically before the event
        } catch (e: Exception) {
            return null
        }
    }

    fun schedulePeriodicSync() {
        val workRequest = PeriodicWorkRequestBuilder<ReminderSyncWorker>(
            15, TimeUnit.MINUTES,
            5, TimeUnit.MINUTES
        )
            .addTag(WORK_TAG)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                WORK_TAG,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
    }

    fun cancelAllReminders() {
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_TAG)
    }

    fun showNotification(title: String, message: String, notificationId: Int = System.currentTimeMillis().toInt()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}

class ReminderWorker(
    context: Context,
    params: WorkerParameters
) : Worker(context, params) {

    override fun doWork(): Result {
        val taskTitle = inputData.getString("task_title") ?: return Result.failure()
        val taskPath = inputData.getString("task_path") ?: return Result.failure()
        val reminderId = inputData.getString("reminder_id") ?: return Result.failure()

        val reminderManager = TaskReminderManager(applicationContext)
        reminderManager.showNotification(
            title = "Task Reminder",
            message = taskTitle
        )

        return Result.success()
    }
}

class ReminderSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // This worker periodically checks for tasks that need reminders scheduled
        // Implementation would sync with the task repository and schedule reminders
        return Result.success()
    }
}