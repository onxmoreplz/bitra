package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class JarSizeTest {

    @Test
    fun sizesRunFromSmallestToLargest() {
        assertEquals(listOf(14, 30, 100), JarSize.entries.map { it.beads })
    }

    @Test
    fun storedCapacitiesComeBackAsTheSameSize() {
        JarSize.entries.forEach { assertEquals(it, JarSize.fromBeads(it.beads)) }
    }

    @Test
    fun unknownCapacityFallsBackToTheLargeJar() {
        assertEquals(JarSize.LARGE, JarSize.fromBeads(42))
    }
}
