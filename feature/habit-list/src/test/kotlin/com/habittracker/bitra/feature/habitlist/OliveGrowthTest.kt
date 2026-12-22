package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.designsystem.component.OliveStages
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
    fun nothingIsLeftToGrowAtTheLimit() {
        assertEquals(null, OliveGrowth.hoursToNext(OliveGrowth.MAX_HOURS))
        assertEquals(null, OliveGrowth.hoursToNext(10_000))
    }

    private companion object {
        const val MIN_STEP_RATIO = 1.03f
    }
}
