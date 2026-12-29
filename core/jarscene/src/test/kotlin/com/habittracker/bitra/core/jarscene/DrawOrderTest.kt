package com.habittracker.bitra.core.jarscene

import com.habittracker.bitra.core.physics.BeadWorld
import org.junit.Assert.assertEquals
import org.junit.Test

class DrawOrderTest {
    /** 구슬마다 앞뒤 자리(z)만 다른 위치 버퍼. */
    private fun positions(vararg z: Float) = FloatArray(z.size * BeadWorld.AXES).also { buffer ->
        z.forEachIndexed { index, value -> buffer[index * BeadWorld.AXES + 2] = value }
    }

    private fun order(front: Int, vararg z: Float): List<Int> {
        val order = IntArray(z.size)
        sortByDepth(order, z.size, positions(*z)) { it == front }
        return order.toList()
    }

    @Test
    fun beadsAreDrawnFromBackToFront() {
        assertEquals(listOf(2, 0, 1), order(front = 9, 0f, 0.02f, -0.02f))
    }

    @Test
    fun theLastBeadOfTheJarIsDrawnInFrontWhereverItRests() {
        assertEquals(listOf(0, 1, 2), order(front = 2, 0f, 0.02f, -0.02f))
    }
}
