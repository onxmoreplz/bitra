package com.habittracker.bitra.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Test

class SharedJarMixTest {

    private fun woodCount(slots: Int, share: Float) = (0 until slots).count { isWoodSlot(it, share) }

    @Test
    fun woodSlotsFollowTheShare() {
        assertEquals(0, woodCount(35, 0f))
        assertEquals(35, woodCount(35, 1f))
        assertEquals(10, woodCount(20, 0.5f))
        // 41 : 33 → 35자리 중 19자리 (반올림 아래)
        assertEquals(19, woodCount(35, 41f / 74))
    }

    @Test
    fun woodSlotsAreSpreadNotStacked() {
        // 반반이면 한 알씩 번갈아 놓인다: 아래에 한 색만 몰리지 않는다
        assertEquals(
            listOf(false, true, false, true, false, true),
            (0 until 6).map { isWoodSlot(it, 0.5f) },
        )
    }
}
