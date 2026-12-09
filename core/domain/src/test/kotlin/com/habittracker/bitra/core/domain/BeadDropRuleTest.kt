package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.BeadDrop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class BeadDropRuleTest {

    private val seoul = ZoneId.of("Asia/Seoul")

    @Test
    fun countsOnlyActiveBeadsOfThatLocalDay() {
        val drops = listOf(
            // 서울 12월 6일 00:30 (UTC 로는 5일)
            BeadDrop("a", "h", Instant.parse("2026-12-05T15:30:00Z")),
            BeadDrop("b", "h", Instant.parse("2026-12-06T03:00:00Z")),
            BeadDrop(
                "c",
                "h",
                Instant.parse("2026-12-06T04:00:00Z"),
                deletedAt = Instant.parse("2026-12-06T04:01:00Z"),
            ),
            BeadDrop("d", "h", Instant.parse("2026-12-05T14:59:00Z")),
        )
        assertEquals(2, BeadDropRule.countOn(drops, LocalDate.of(2026, 12, 6), seoul))
    }

    @Test
    fun belowTheLimitAndRoomInTheJarAllowsDropping() {
        assertNull(BeadDropRule.blockReason(totalBeads = 37, todayBeads = 9, capacity = 100, dailyLimit = 10))
    }

    @Test
    fun dailyLimitBlocksUntilTomorrow() {
        assertEquals(
            DropBlock.DAILY_LIMIT,
            BeadDropRule.blockReason(totalBeads = 37, todayBeads = 3, capacity = 100, dailyLimit = 3),
        )
        assertNull(BeadDropRule.blockReason(totalBeads = 37, todayBeads = 2, capacity = 100, dailyLimit = 3))
    }

    @Test
    fun fullJarBlocksUntilItIsSealed() {
        assertEquals(
            DropBlock.JAR_FULL,
            BeadDropRule.blockReason(totalBeads = 30, todayBeads = 1, capacity = 30, dailyLimit = 10),
        )
        assertNull(
            BeadDropRule.blockReason(
                totalBeads = 30,
                todayBeads = 1,
                capacity = 30,
                dailyLimit = 10,
                fullAcknowledged = true,
            ),
        )
    }

    @Test
    fun emptyJarIsNotFull() {
        assertNull(BeadDropRule.blockReason(totalBeads = 0, todayBeads = 0, capacity = 100, dailyLimit = 1))
    }

    @Test
    fun inASharedJarTodayIsCountedPerPerson() {
        val noon = Instant.parse("2026-12-06T03:00:00Z")
        val drops = listOf(
            BeadDrop("a", "h", noon, ownerUid = "me"),
            BeadDrop("b", "h", noon, ownerUid = "mina"),
            BeadDrop("c", "h", noon, ownerUid = "mina"),
        )
        val today = LocalDate.of(2026, 12, 6)
        assertEquals(1, BeadDropRule.countOn(drops, today, seoul, ownerUid = "me"))
        assertEquals(2, BeadDropRule.countOn(drops, today, seoul, ownerUid = "mina"))
        assertEquals(3, BeadDropRule.countOn(drops, today, seoul))
    }
}
