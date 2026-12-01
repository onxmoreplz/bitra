package com.example.habittracker.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class BeadDropTest {

    @Test
    fun settlingStoresThePositionAndBumpsUpdatedAt() {
        val t0 = Instant.parse("2026-12-01T00:00:00Z")
        val t1 = t0.plusSeconds(2)
        val position = BeadPosition(0.01f, 0.05f, -0.02f)
        val settled = BeadDrop("a", "h", t0).settledAt(position, t1)
        assertEquals(position, settled.restingPosition)
        assertEquals(t1, settled.updatedAt)
        assertEquals(t0, settled.droppedAt)
    }
}
