package com.runanywhere.startup_hackathon20

import java.time.LocalDate
import java.time.format.DateTimeFormatter

object DateHelper {

    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun getTodayIso(): String = LocalDate.now().format(formatter)

    fun getTomorrowIso(): String = LocalDate.now().plusDays(1).format(formatter)

    fun getNextWeekIso(): String = LocalDate.now().plusWeeks(1).format(formatter)

    fun getDayAfterTomorrowIso(): String {
        return LocalDate.now().plusDays(2).format(formatter)
    }


    fun getNextMondayIso(): String {
        val today = LocalDate.now()
        var nextMonday = today.plusDays(1)
        while (nextMonday.dayOfWeek.value != 1) { // 1 = Monday
            nextMonday = nextMonday.plusDays(1)
        }
        return nextMonday.format(formatter)
    }

    fun formatDateForDisplay(isoDate: String?): String {
        if (isoDate == null) return "No date"
        return try {
            val date = LocalDate.parse(isoDate, formatter)
            val display = DateTimeFormatter.ofPattern("MMM dd, yyyy")
            date.format(display)
        } catch (e: Exception) {
            isoDate
        }
    }

    fun isPastDate(isoDate: String?): Boolean {
        if (isoDate.isNullOrBlank()) return false
        return try {
            val taskDate = java.time.LocalDate.parse(isoDate)
            taskDate.isBefore(java.time.LocalDate.now())
        } catch (e: Exception) {
            false
        }
    }

}
