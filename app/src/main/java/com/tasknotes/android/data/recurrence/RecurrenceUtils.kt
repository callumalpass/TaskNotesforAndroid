package com.tasknotes.android.data.recurrence

import android.util.Log
import com.tasknotes.android.core.model.TaskInfo
import org.dmfs.rfc5545.DateTime
import org.dmfs.rfc5545.recur.InvalidRecurrenceRuleException
import org.dmfs.rfc5545.recur.RecurrenceRule
import org.dmfs.rfc5545.recur.RecurrenceRuleIterator
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.TimeZone

object RecurrenceUtils {
    private const val TAG = "RecurrenceUtils"

    /**
     * Parse an rrule string (with optional DTSTART) and return RecurrenceRule and start date
     */
    fun parseRecurrenceRule(rruleString: String): Pair<RecurrenceRule, DateTime>? {
        try {
            // Extract DTSTART if present
            val dtstartMatch = Regex("DTSTART:(\\d{8}(?:T\\d{6}Z?)?)").find(rruleString)
            val dtstart = if (dtstartMatch != null) {
                parseDTSTART(dtstartMatch.groupValues[1])
            } else {
                // Default to today at midnight UTC
                val today = LocalDate.now()
                DateTime(today.year, today.monthValue - 1, today.dayOfMonth)
            }

            // Remove DTSTART from the string before parsing
            val cleanRRule = rruleString.replace(Regex("DTSTART:[^;]+;?"), "")
            val rule = RecurrenceRule(cleanRRule)

            return Pair(rule, dtstart)
        } catch (e: InvalidRecurrenceRuleException) {
            Log.e(TAG, "Invalid recurrence rule: $rruleString", e)
            return null
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing recurrence rule: $rruleString", e)
            return null
        }
    }

    /**
     * Parse DTSTART value from rrule string
     * Supports YYYYMMDD and YYYYMMDDTHHMMSSZ formats
     */
    private fun parseDTSTART(dtstartStr: String): DateTime {
        return if (dtstartStr.length == 8) {
            // YYYYMMDD format
            val year = dtstartStr.substring(0, 4).toInt()
            val month = dtstartStr.substring(4, 6).toInt() - 1 // DateTime uses 0-indexed months
            val day = dtstartStr.substring(6, 8).toInt()
            DateTime(year, month, day)
        } else {
            // YYYYMMDDTHHMMSSZ format
            val year = dtstartStr.substring(0, 4).toInt()
            val month = dtstartStr.substring(4, 6).toInt() - 1
            val day = dtstartStr.substring(6, 8).toInt()
            val hour = dtstartStr.substring(9, 11).toIntOrNull() ?: 0
            val minute = dtstartStr.substring(11, 13).toIntOrNull() ?: 0
            val second = dtstartStr.substring(13, 15).toIntOrNull() ?: 0
            DateTime(TimeZone.getTimeZone("UTC"), year, month, day, hour, minute, second)
        }
    }

    /**
     * Generate recurring instances between startDate and endDate
     */
    fun generateRecurringInstances(
        task: TaskInfo,
        startDate: LocalDate,
        endDate: LocalDate
    ): List<LocalDate> {
        val recurrence = task.recurrence ?: return emptyList()

        val (rule, dtstart) = parseRecurrenceRule(recurrence) ?: return emptyList()

        val instances = mutableListOf<LocalDate>()

        try {
            val iterator: RecurrenceRuleIterator = rule.iterator(dtstart)

            // Convert LocalDate to DateTime for comparison
            val startDateTime = DateTime(startDate.year, startDate.monthValue - 1, startDate.dayOfMonth)
            val endDateTime = DateTime(endDate.year, endDate.monthValue - 1, endDate.dayOfMonth, 23, 59, 59)

            var count = 0
            val maxIterations = 1000 // Safety limit

            while (iterator.hasNext() && count < maxIterations) {
                val occurrence = iterator.nextDateTime()

                // Stop if we've gone past the end date
                if (occurrence.timestamp > endDateTime.timestamp) {
                    break
                }

                // Only include occurrences within the range
                if (occurrence.timestamp >= startDateTime.timestamp) {
                    val occurrenceDate = LocalDate.of(
                        occurrence.year,
                        occurrence.month + 1, // DateTime uses 0-indexed months
                        occurrence.dayOfMonth
                    )
                    instances.add(occurrenceDate)
                }

                count++
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating recurring instances for task: ${task.title}", e)
        }

        return instances
    }

    /**
     * Get the next uncompleted occurrence for a recurring task
     */
    fun getNextUncompletedOccurrence(task: TaskInfo): LocalDate? {
        val recurrence = task.recurrence ?: return null

        val today = LocalDate.now()
        val oneYearLater = today.plusYears(1)

        val occurrences = generateRecurringInstances(task, today, oneYearLater)
        val completedInstances = (task.completeInstances ?: emptyList()).toSet()

        return occurrences.firstOrNull { occurrence ->
            !completedInstances.contains(occurrence.toString())
        }
    }

    /**
     * Update task to next scheduled occurrence
     * Returns updated scheduled and due dates
     */
    fun updateToNextScheduledOccurrence(
        task: TaskInfo,
        maintainDueOffset: Boolean = true
    ): Pair<String?, String?> {
        val nextOccurrence = getNextUncompletedOccurrence(task) ?: return Pair(null, null)

        var nextScheduleStr: String? = null
        var nextDueStr: String? = null

        // Calculate due date offset if needed
        if (maintainDueOffset && task.scheduled != null && task.due != null) {
            try {
                val originalScheduled = LocalDate.parse(task.scheduled)
                val originalDue = LocalDate.parse(task.due)
                val offsetDays = originalDue.toEpochDay() - originalScheduled.toEpochDay()

                val nextDueDate = nextOccurrence.plusDays(offsetDays)
                nextDueStr = nextDueDate.toString()
            } catch (e: Exception) {
                Log.e(TAG, "Error calculating next due date with offset", e)
            }
        }

        nextScheduleStr = nextOccurrence.toString()

        return Pair(nextScheduleStr, nextDueStr)
    }

    /**
     * Add DTSTART to recurrence rule if not already present
     * Uses scheduled date or current date as the start
     */
    fun addDTSTARTToRecurrenceRule(task: TaskInfo): String? {
        val recurrence = task.recurrence ?: return null
        if (recurrence.contains("DTSTART:")) {
            return recurrence // Already has DTSTART
        }

        val sourceDateString = task.scheduled ?: LocalDate.now().toString()

        return try {
            val date = LocalDate.parse(sourceDateString)
            val year = date.year
            val month = String.format("%02d", date.monthValue)
            val day = String.format("%02d", date.dayOfMonth)
            val dtstartValue = "$year$month$day"

            "DTSTART:$dtstartValue;$recurrence"
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing date for DTSTART: $sourceDateString", e)
            null
        }
    }

    /**
     * Get human-readable text for recurrence rule
     */
    fun getRecurrenceDisplayText(recurrence: String?): String {
        if (recurrence.isNullOrBlank()) return ""

        return try {
            val (rule, _) = parseRecurrenceRule(recurrence) ?: return ""

            // Simple display text based on frequency
            when {
                rule.toString().contains("FREQ=DAILY") -> "Daily"
                rule.toString().contains("FREQ=WEEKLY") -> "Weekly"
                rule.toString().contains("FREQ=MONTHLY") -> "Monthly"
                rule.toString().contains("FREQ=YEARLY") -> "Yearly"
                else -> "Recurring"
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error converting recurrence to display text", e)
            "Recurring"
        }
    }

    /**
     * Check if a task is recurring
     */
    fun isRecurring(task: TaskInfo): Boolean {
        return !task.recurrence.isNullOrBlank()
    }

    /**
     * Check if a specific date instance is completed for a recurring task
     */
    fun isInstanceCompleted(task: TaskInfo, date: LocalDate): Boolean {
        val completedInstances = task.completeInstances ?: return false
        return completedInstances.contains(date.toString())
    }
}