package com.example.ui.viewmodel

object CalendarHelper {
    val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    val DAY_NAMES = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }

    fun getDaysInMonth(year: Int, month: Int): Int {
        return when (month) {
            1 -> 31
            2 -> if (isLeapYear(year)) 29 else 28
            3 -> 31
            4 -> 30
            5 -> 31
            6 -> 30
            7 -> 31
            8 -> 31
            9 -> 30
            10 -> 31
            11 -> 30
            12 -> 31
            else -> 30
        }
    }

    /**
     * Calculates the day of the week for the 1st of a given month and year.
     * Returns: 0 for Sunday, 1 for Monday, ..., 6 for Saturday.
     */
    fun getDayOfWeekOfFirst(year: Int, month: Int): Int {
        var y = year
        val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
        if (month < 3) {
            y -= 1
        }
        return (y + y / 4 - y / 100 + y / 400 + t[month - 1] + 1) % 7
    }

    /**
     * Helper to get a nicely formatted calendar grid representing days from previous month,
     * current month, and next month to fill a perfect grid (typically 35 or 42 grid cells).
     */
    fun getCalendarGrid(year: Int, month: Int): List<GridCell> {
        val grid = mutableListOf<GridCell>()
        val totalDays = getDaysInMonth(year, month)
        val firstDayOffset = getDayOfWeekOfFirst(year, month)

        // Previous month filler days
        val prevYear = if (month == 1) year - 1 else year
        val prevMonth = if (month == 1) 12 else month - 1
        val prevMonthDays = getDaysInMonth(prevYear, prevMonth)
        for (i in firstDayOffset - 1 downTo 0) {
            grid.add(
                GridCell(
                    day = prevMonthDays - i,
                    month = prevMonth,
                    year = prevYear,
                    isCurrentMonth = false
                )
            )
        }

        // Current month days
        for (day in 1..totalDays) {
            grid.add(
                GridCell(
                    day = day,
                    month = month,
                    year = year,
                    isCurrentMonth = true
                )
            )
        }

        // Next month filler days to complete grid multiplier of 7
        val nextYear = if (month == 12) year + 1 else year
        val nextMonth = if (month == 12) 1 else month + 1
        val remaining = 42 - grid.size // Standard 6-row calendar view
        for (day in 1..remaining) {
            grid.add(
                GridCell(
                    day = day,
                    month = nextMonth,
                    year = nextYear,
                    isCurrentMonth = false
                )
            )
        }

        return grid
    }

    fun getWeekGrid(year: Int, month: Int, day: Int): List<GridCell> {
        val grid = mutableListOf<GridCell>()
        val currentDays = getDaysInMonth(year, month)

        // Find standard day-of-week index for selected day
        // Let's first-day of week calculate
        val firstDayOfMonthOffset = getDayOfWeekOfFirst(year, month)
        val dayOfWeekSelected = (firstDayOfMonthOffset + day - 1) % 7

        // Get starting Sunday
        var startDay = day - dayOfWeekSelected
        var startMonth = month
        var startYear = year

        if (startDay < 1) {
            val prevMonth = if (month == 1) 12 else month - 1
            val prevYear = if (month == 1) year - 1 else year
            val daysInPrev = getDaysInMonth(prevYear, prevMonth)
            startDay += daysInPrev
            startMonth = prevMonth
            startYear = prevYear
        }

        var currentDayCounter = startDay
        var currentMonthCounter = startMonth
        var currentYearCounter = startYear

        for (i in 0..6) {
            val maxDays = getDaysInMonth(currentYearCounter, currentMonthCounter)
            if (currentDayCounter > maxDays) {
                currentDayCounter = 1
                if (currentMonthCounter == 12) {
                    currentMonthCounter = 1
                    currentYearCounter += 1
                } else {
                    currentMonthCounter += 1
                }
            }

            grid.add(
                GridCell(
                    day = currentDayCounter,
                    month = currentMonthCounter,
                    year = currentYearCounter,
                    isCurrentMonth = (currentMonthCounter == month && currentYearCounter == year)
                )
            )
            currentDayCounter++
        }

        return grid
    }
}

data class GridCell(
    val day: Int,
    val month: Int,
    val year: Int,
    val isCurrentMonth: Boolean
)
