package com.habittracker.bitra.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveHoursTest {
    private val hour = 3_600_000L

    @Test
    fun theFirstEntryCounts() {
        assertTrue(ActiveHours.isNewHour(null, 5 * hour))
    }

    @Test
    fun openingAgainInTheSameHourDoesNotCount() {
        val last = ActiveHours.hourOf(5 * hour + 10)
        assertFalse(ActiveHours.isNewHour(last, 5 * hour + hour - 1))
    }

    @Test
    fun openingInTheNextHourCounts() {
        val last = ActiveHours.hourOf(5 * hour + 10)
        assertTrue(ActiveHours.isNewHour(last, 6 * hour))
    }

    @Test
    fun timesBeforeTheEpochStillFallInTheirOwnHour() {
        assertFalse(ActiveHours.hourOf(-1) == ActiveHours.hourOf(0))
    }
}
