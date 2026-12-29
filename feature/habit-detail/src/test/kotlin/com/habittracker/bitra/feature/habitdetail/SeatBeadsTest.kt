package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.JarMember
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** 돌에 놓이는 구슬: 오늘 더 담을 수 있는 만큼, 담을 차례의 색으로. */
class SeatBeadsTest {

    private val state = HabitDetailState(isLoading = false, dailyLimit = 5, totalBeads = 34, todayBeads = 1)

    @Test
    fun seatHoldsWhatIsLeftToday() {
        assertEquals(4, state.seatColors.size)
        assertTrue(state.copy(todayBeads = 5).seatColors.isEmpty())
        // 한도를 줄이면 이미 더 담은 날도 있다
        assertTrue(state.copy(todayBeads = 7).seatColors.isEmpty())
    }

    @Test
    fun droppingTakesTheLastBeadAndLeavesTheRest() {
        val before = state.seatColors
        val after = state.copy(totalBeads = 35, todayBeads = 2)
        assertEquals(before.dropLast(1), after.seatColors)
        assertEquals(before.last(), after.jarBeadColors.last())
    }

    @Test
    fun onASpecialDayTheNextBeadIsTheDaysBead() {
        val christmas = state.copy(today = LocalDate.of(2027, 12, 25), todayBeads = 0)
        assertEquals(mapOf(4 to EventBead.ORNAMENT), christmas.seatEventBeads)
        // 하루 한 알: 첫 알을 담고 나면 나머지는 고른 색이다
        assertTrue(christmas.copy(todayBeads = 1).seatEventBeads.isEmpty())
        assertTrue(state.copy(today = LocalDate.of(2027, 12, 26), todayBeads = 0).seatEventBeads.isEmpty())
    }

    @Test
    fun sharedJarShowsMyColour() {
        val me = JarMember("jar", "me", "Me", BeadColor.WHITE, Instant.EPOCH)
        val shared = state.copy(beadStyle = BeadStyle.WOOD, shared = SharedJarInfo(listOf(me), myUid = "me"))
        assertEquals(List(4) { BeadColor.WHITE }, shared.seatColors)
    }
}
