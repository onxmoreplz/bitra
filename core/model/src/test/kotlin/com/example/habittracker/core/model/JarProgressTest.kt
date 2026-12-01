package com.example.habittracker.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class JarProgressTest {

    @Test
    fun emptyJar() {
        val progress = JarProgress(0)
        assertEquals(0, progress.completedJars)
        assertEquals(0, progress.beadsInCurrentJar)
        assertFalse(progress.isJarJustFilled)
    }

    @Test
    fun hundredthBeadFillsTheJarAndASlot() {
        val progress = JarProgress(100)
        assertEquals(1, progress.completedJars)
        assertEquals(100, progress.beadsInCurrentJar)
        assertTrue(progress.isJarJustFilled)
    }

    @Test
    fun nextBeadStartsANewJar() {
        val progress = JarProgress(101)
        assertEquals(1, progress.completedJars)
        assertEquals(1, progress.beadsInCurrentJar)
        assertFalse(progress.isJarJustFilled)
    }

    @Test
    fun countsOnlyActiveDropsOfTheHabit() {
        val t = Instant.parse("2026-12-01T00:00:00Z")
        val drops = listOf(
            BeadDrop("a", "h1", t),
            BeadDrop("b", "h1", t, deletedAt = t),
            BeadDrop("c", "h2", t),
        )
        assertEquals(1, JarProgress.of(drops, "h1").totalBeads)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeCountIsRejected() {
        JarProgress(-1)
    }
}
