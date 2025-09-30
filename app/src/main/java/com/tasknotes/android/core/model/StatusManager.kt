package com.tasknotes.android.core.model

/**
 * Manages status cycling logic based on custom statuses configuration
 */
class StatusManager(private val settings: TaskNotesSettings) {

    /**
     * Get the next status in the cycle
     */
    fun getNextStatus(currentStatus: String): String {
        val statuses = settings.customStatuses.map { it.value }
        if (statuses.isEmpty()) return currentStatus

        val currentIndex = statuses.indexOf(currentStatus)
        if (currentIndex == -1) {
            // Current status not found, return first status
            return statuses.first()
        }

        // Cycle to next status (wrap around to beginning)
        val nextIndex = (currentIndex + 1) % statuses.size
        return statuses[nextIndex]
    }

    /**
     * Check if a status is considered "completed"
     */
    fun isCompletedStatus(status: String): Boolean {
        return settings.customStatuses
            .find { it.value == status }
            ?.isCompleted == true
    }

    /**
     * Get the status configuration for a given status value
     */
    fun getStatusConfig(status: String): StatusConfig? {
        return settings.customStatuses.find { it.value == status }
    }

    /**
     * Get all available statuses
     */
    fun getAllStatuses(): List<StatusConfig> {
        return settings.customStatuses
    }
}