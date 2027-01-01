package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.designsystem.component.OliveStages
import com.habittracker.bitra.core.domain.OliveGrowth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OliveGrowthTest {
    @Test
    fun noHoursMeansTheFirstStage() {
        assertEquals(0, OliveGrowth.stage(0))
    }

    @Test
    fun theLastStageComesAtTheLimit() {
        assertEquals(OliveStages.COUNT - 1, OliveGrowth.stage(OliveGrowth.MAX_HOURS))
    }

    @Test
    fun growthStopsAtTheLimit() {
        assertEquals(OliveGrowth.stage(OliveGrowth.MAX_HOURS), OliveGrowth.stage(10_000))
    }

    @Test
    fun negativeCountsAreIgnored() {
        assertEquals(0, OliveGrowth.stage(-5))
    }

    @Test
    fun everyStageIsReachedAndNeverSkipped() {
        val stages = (0..OliveGrowth.MAX_HOURS).map { OliveGrowth.stage(it) }.toSet()
        assertEquals((0 until OliveStages.COUNT).toSet(), stages)
    }

    @Test
    fun stagesNeverShrinkAsHoursGrow() {
        val stages = (0..OliveGrowth.MAX_HOURS).map { OliveGrowth.stage(it) }
        assertTrue(stages.zipWithNext().all { (a, b) -> b >= a })
    }

    @Test
    fun everyPictureHasAStage() = assertEquals(OliveStages.COUNT, OliveGrowth.STAGES)

    /** 앞 단계일수록 빨리 자란다 (2027-01-01 사용자 결정). */
    @Test
    fun earlierStagesAreShorter() {
        val steps = (1 until OliveGrowth.STAGES).map { OliveGrowth.hoursAt(it) - OliveGrowth.hoursAt(it - 1) }
        assertEquals(steps.sorted().distinct(), steps)
    }

    /** 이미 키우던 나무가 작아지지 않는다. */
    @Test
    fun noTreeShrinksFromTheOldPace() {
        (0..OliveGrowth.MAX_HOURS).forEach { assertTrue(OliveGrowth.stage(it) >= it / OLD_STEP_HOURS) }
    }

    @Test
    fun eachStageIsNoticeablyBiggerThanTheLast() {
        val steps = (1 until OliveStages.COUNT).map { OliveStages.heightDp(it) / OliveStages.heightDp(it - 1) }
        assertTrue(steps.all { it > MIN_STEP_RATIO })
    }

    @Test
    fun theTreeOnTheFloorKeepsGettingTaller() {
        val floor = (0 until OliveStages.COUNT).map { oliveFloorHeight(it).value }
        assertEquals(floor.sorted().distinct(), floor)
    }

    @Test
    fun hoursToNextCountsTheHoursUntilTheNextStage() {
        repeat(OliveGrowth.MAX_HOURS) { hours ->
            val remaining = checkNotNull(OliveGrowth.hoursToNext(hours))
            assertTrue(remaining >= 1)
            assertEquals(OliveGrowth.stage(hours) + 1, OliveGrowth.stage(hours + remaining))
            assertEquals(OliveGrowth.stage(hours), OliveGrowth.stage(hours + remaining - 1))
        }
    }

    @Test
    fun progressStartsOverAtEveryStage() {
        assertEquals(0f, OliveGrowth.progressToNext(0), 0f)
        // 2단계(3시간대)에서 3단계(8시간대)로 가는 길
        assertEquals(0f, OliveGrowth.progressToNext(3), 0f)
        assertEquals(0.4f, OliveGrowth.progressToNext(5), TOLERANCE)
        assertEquals(0f, OliveGrowth.progressToNext(OliveGrowth.MAX_HOURS), 0f)
    }

    /** 다 자라기 전에는 늘 더 자란 모습의 그림자가 비치고, 그때마다 낌새 한 줄이 있다. */
    @Test
    fun somethingIsAlwaysAheadUntilTheEnd() {
        (0 until OliveGrowth.STAGES - 1).forEach { stage ->
            val ahead = checkNotNull(oliveAhead(stage))
            assertTrue(ahead > stage)
            assertTrue(oliveHint(ahead) != 0)
        }
        assertEquals(null, oliveAhead(OliveGrowth.STAGES - 1))
    }

    @Test
    fun nothingIsLeftToGrowAtTheLimit() {
        assertEquals(null, OliveGrowth.hoursToNext(OliveGrowth.MAX_HOURS))
        assertEquals(null, OliveGrowth.hoursToNext(10_000))
    }

    private companion object {
        const val MIN_STEP_RATIO = 1.03f
        const val TOLERANCE = 0.001f

        /** 2026년에는 단계마다 똑같이 50시간대였다. */
        const val OLD_STEP_HOURS = 50
    }
}
