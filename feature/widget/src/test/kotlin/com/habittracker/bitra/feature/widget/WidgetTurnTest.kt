package com.habittracker.bitra.feature.widget

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZonedDateTime

class WidgetTurnTest {

    @Test
    fun theWidgetTurnsAtMorningNightAndMidnight() {
        assertEquals(at("2026-12-28T06:00"), nextWidgetTurn(at("2026-12-28T00:00")))
        assertEquals(at("2026-12-28T20:00"), nextWidgetTurn(at("2026-12-28T06:00")))
        assertEquals(at("2026-12-29T00:00"), nextWidgetTurn(at("2026-12-28T20:00")))
    }

    private fun at(time: String): ZonedDateTime = ZonedDateTime.parse("$time+09:00[Asia/Seoul]")
}
