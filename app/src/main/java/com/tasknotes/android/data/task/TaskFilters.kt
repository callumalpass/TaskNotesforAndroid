package com.tasknotes.android.data.task

import com.tasknotes.android.core.model.TaskInfo
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object TaskFilters {

    fun filterTodaysTasks(tasks: List<TaskInfo>): List<TaskInfo> {
        val today = LocalDate.now()
        return tasks.filter { task ->
            isTaskForToday(task, today)
        }
    }

    private fun isTaskForToday(task: TaskInfo, today: LocalDate): Boolean {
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