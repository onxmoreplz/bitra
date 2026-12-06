package com.habittracker.bitra.core.model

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

    @Test
    fun smallJarFillsAtThirtyBeads() {
        val progress = JarProgress(30, JarSize.SMALL.beads)
        assertEquals(1, progress.completedJars)
        assertEquals(30, progress.beadsInCurrentJar)
        assertTrue(progress.isJarJustFilled)
        assertEquals(1, JarProgress(31, JarSize.SMALL.beads).beadsInCurrentJar)
    }

    @Test
    fun unknownStoredCapacityFallsBackToTheLargeJar() {
        assertEquals(JarSize.SMALL, JarSize.fromBeads(30))
        assertEquals(JarSize.LARGE, JarSize.fromBeads(100))
        assertEquals(JarSize.LARGE, JarSize.fromBeads(7))
    }

    @Test
    fun aSealedFullJarShowsANewEmptyJar() {
        val progress = JarProgress(100)
        assertTrue(progress.isSealed(sealedAtBeads = 100))
        assertEquals(0, progress.beadsInJar(sealedAtBeads = 100))
        // 봉인하지 않았거나 예전에 봉인한 병이면 꽉 찬 병을 그대로 보여준다
        assertEquals(100, progress.beadsInJar(sealedAtBeads = null))
        assertEquals(100, progress.beadsInJar(sealedAtBeads = 50))
        assertEquals(1, JarProgress(101).beadsInJar(sealedAtBeads = 100))
    }
}
