package com.habittracker.bitra.feature.diary

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CeramicTagTest {

    private val day = LocalDate.parse("2027-01-05")

    @Test
    fun onlyTheEntryWrittenSinceTheLastLookIsHungNow() {
        val hung = longArrayOf(day.minusDays(1).toEpochDay())

        assertEquals(day, newlyWritten(hung, setOf(day.minusDays(1), day)))
        assertNull(newlyWritten(hung, setOf(day.minusDays(1))))
    }

    @Test
    fun nothingMovesOnTheFirstLookOrWhenManyEntriesArriveAtOnce() {
        assertNull(newlyWritten(hung = null, written = setOf(day)))
        assertNull(newlyWritten(longArrayOf(), setOf(day, day.minusDays(1))))
    }

    @Test
    fun theTagEndsHangingStraight() {
        val end = hangingPose(1f)

        assertEquals(0f, end.degrees, 0f)
        assertEquals(1f, end.scale, 0f)
        assertEquals(1f, end.alpha, 0f)
        // 멎기 직전에도 거의 곧아서, 끝에서 툭 끊기지 않는다
        assertTrue(kotlin.math.abs(hangingPose(0.98f).degrees) < 0.05f)
        assertEquals(0f, hangingPose(0f).alpha, 0f)
    }

    @Test
    fun neighbouringDaysHangDifferentTags() {
        repeat(DAYS) { offset ->
            val date = day.plusDays(offset.toLong())
            assertNotEquals(variantOf(date).mod(VARIANTS), variantOf(date.plusDays(1)).mod(VARIANTS))
            assertNotEquals(variantOf(date).mod(VARIANTS), variantOf(date.plusWeeks(1)).mod(VARIANTS))
        }
    }

    private companion object {
        const val DAYS = 400
        const val VARIANTS = 4
    }
}
