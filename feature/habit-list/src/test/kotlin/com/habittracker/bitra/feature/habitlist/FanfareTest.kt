package com.habittracker.bitra.feature.habitlist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FanfareTest {
    private val scraps = fanfare(seed = 7)

    @Test
    fun everyScrapStartsAtTheMuzzleAndFliesUpFirst() = scraps.forEach { scrap ->
        assertEquals(scrap.from.y, scrap.at(0f).y, 0.001f)
        assertTrue(scrap.at(0.2f).y < scrap.from.y)
    }

    /** 화면 밖으로 달아나지 않고, 끝날 무렵에는 내려오고 있다. */
    @Test
    fun theyStayInViewAndComeDown() = scraps.forEach { scrap ->
        assertTrue(scrap.at(2f).x in -0.4f..1.4f)
        assertTrue(scrap.at(4f).y > scrap.at(3f).y)
    }

    @Test
    fun allShapesAppear() = assertEquals(ScrapShape.entries.toSet(), scraps.map { it.look.shape }.toSet())
}
