package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarMember
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** 접시에 놓이는 구슬: 오늘 더 담을 수 있는 만큼, 담을 차례의 색으로. */
class TodayDishTest {

    private val state = HabitDetailState(isLoading = false, dailyLimit = 5, totalBeads = 34, todayBeads = 1)

    @Test
    fun dishHoldsWhatIsLeftToday() {
        assertEquals(4, state.dishColors.size)
        assertTrue(state.copy(todayBeads = 5).dishColors.isEmpty())
        // 한도를 줄이면 이미 더 담은 날도 있다
        assertTrue(state.copy(todayBeads = 7).dishColors.isEmpty())
    }

    @Test
    fun droppingTakesTheLastBeadAndLeavesTheRest() {
        val before = state.dishColors
        val after = state.copy(totalBeads = 35, todayBeads = 2)
        assertEquals(before.dropLast(1), after.dishColors)
        assertEquals(before.last(), after.jarBeadColors.last())
    }

    @Test
    fun sharedJarShowsMyColour() {
        val me = JarMember("jar", "me", "Me", BeadColor.WHITE, Instant.EPOCH)
        val shared = state.copy(beadStyle = BeadStyle.WOOD, shared = SharedJarInfo(listOf(me), myUid = "me"))
        assertEquals(List(4) { BeadColor.WHITE }, shared.dishColors)
    }
}
