package com.tasknotes.android.data.task

import com.tasknotes.android.core.model.TaskInfo
import com.tasknotes.android.data.recurrence.RecurrenceUtils
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object TaskFilters {

    fun filterTodaysTasks(tasks: List<TaskInfo>): List<TaskInfo> {
        val today = LocalDate.now()
        android.util.Log.d("TaskFilters", "Filtering ${tasks.size} tasks for today ($today)")

        val recurringTasks = tasks.filter { !it.recurrence.isNullOrBlank() }
        android.util.Log.d("TaskFilters", "Found ${recurringTasks.size} recurring tasks: ${recurringTasks.map { it.title }}")

        val result = tasks.filter { task ->
            isTaskForToday(task, today)
        }

        android.util.Log.d("TaskFilters", "Filtered to ${result.size} tasks for today")
        return result
    }

    private fun isTaskForToday(task: TaskInfo, today: LocalDate): Boolean {
        // For recurring tasks, check if today is an occurrence that hasn't been completed
        if (!task.recurrence.isNullOrBlank()) {
            return isRecurringTaskDueToday(task, today)
        }

        // Non-recurring tasks: use normal logic
        // Check if task is scheduled for today
        task.scheduled?.let { scheduled ->
            if (parseDate(scheduled) == today) return true
        }

        // Check if task is due today
        task.due?.let { due ->
            if (parseDate(due) == today) return true
        }

        // Check if task is due/scheduled before today and not completed
        task.due?.let { due ->
            val dueDate = parseDate(due)
            if (dueDate != null && dueDate.isBefore(today)) {
                return true // Overdue tasks should show up
            }
        }

        task.scheduled?.let { scheduled ->
            val scheduledDate = parseDate(scheduled)
            if (scheduledDate != null && scheduledDate.isBefore(today)) {
                return true // Past scheduled tasks should show up
            }
        }

        return false
    }

    private fun isRecurringTaskDueToday(task: TaskInfo, today: LocalDate): Boolean {
        android.util.Log.d("TaskFilters", "Checking recurring task: ${task.title}, recurrence: ${task.recurrence}")

        // Check if today is already completed for this recurring task
        if (task.completeInstances.contains(today.toString())) {
            android.util.Log.d("TaskFilters", "Task ${task.title} already completed today")
            return false // Already completed today
        }

        // Generate occurrences for a window around today
        val startDate = today.minusDays(7) // Look back 7 days for overdue instances
        val endDate = today

        val occurrences = RecurrenceUtils.generateRecurringInstances(task, startDate, endDate)
        android.util.Log.d("TaskFilters", "Generated ${occurrences.size} occurrences for ${task.title}: $occurrences")

        // Check if today (or any past uncompleted date) is an occurrence
        val shouldShow = occurrences.any { occurrence ->
            val isCompleted = task.completeInstances.contains(occurrence.toString())
            !isCompleted && (occurrence == today || occurrence.isBefore(today))
        }

        android.util.Log.d("TaskFilters", "Task ${task.title} should show: $shouldShow")
        return shouldShow
    }

    private fun parseDate(dateStr: String): LocalDate? {
        return try {
            LocalDate.parse(dateStr, DateTimeFormatter.ISO_DATE)
        } catch (e: Exception) {
            try {
                LocalDate.parse(dateStr, DateTimeFormatter.ISO_DATE_TIME)
            } catch (e2: Exception) {
                null
            }
        }
    }
}