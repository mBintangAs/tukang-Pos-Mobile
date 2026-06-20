package com.bintang.tukangposmobile.util

import java.util.Calendar

object ScheduleUtils {
    
    /**
     * Calculates the delay in milliseconds from the current time to the next 
     * matching scheduled time based on the given hour, minute, and days of week.
     * 
     * @param hour The hour of the day (0-23)
     * @param minute The minute of the hour (0-59)
     * @param daysOfWeekCommaSeparated Comma-separated string of days (1=Sunday, 2=Monday, ... 7=Saturday)
     */
    fun calculateDelayToNextSchedule(
        hour: Int, 
        minute: Int, 
        daysOfWeekCommaSeparated: String?
    ): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // If no days specified, just run today at the specified time, 
        // or tomorrow if the time has already passed today.
        if (daysOfWeekCommaSeparated.isNullOrBlank()) {
            if (target.before(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis - now.timeInMillis
        }

        val selectedDays = daysOfWeekCommaSeparated.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..7 }

        if (selectedDays.isEmpty()) {
            // Fallback if parsing fails
            if (target.before(now)) {
                target.add(Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis - now.timeInMillis
        }

        // Find the next day that matches
        for (i in 0..7) {
            val checkCal = target.clone() as Calendar
            checkCal.add(Calendar.DAY_OF_YEAR, i)
            val dayOfWeek = checkCal.get(Calendar.DAY_OF_WEEK)
            
            if (selectedDays.contains(dayOfWeek)) {
                if (i == 0 && checkCal.before(now)) {
                    // It's today, but the time has passed. Skip to the next matching day.
                    continue
                }
                return checkCal.timeInMillis - now.timeInMillis
            }
        }

        // Fallback (should not be reached if selectedDays is valid)
        if (target.before(now)) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis - now.timeInMillis
    }
}
