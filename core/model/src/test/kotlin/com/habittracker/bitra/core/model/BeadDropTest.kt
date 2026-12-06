package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun noteIsTrimmedFlattenedAndBumpsUpdatedAt() {
        val t0 = Instant.parse("2026-12-01T00:00:00Z")
        val t1 = t0.plusSeconds(60)
        val noted = BeadDrop("a", "h", t0).withNote("  ran 5k\nin the rain ", t1)
        assertEquals("ran 5k in the rain", noted.note)
        assertEquals(t1, noted.updatedAt)
    }

    @Test
    fun blankNoteRemovesTheNote() {
        val t0 = Instant.parse("2026-12-01T00:00:00Z")
        val drop = BeadDrop("a", "h", t0, note = "old")
        assertNull(drop.withNote("   ", t0).note)
        assertNull(drop.withNote(null, t0).note)
    }

    @Test
    fun noteIsCutAtTheLimitWithoutSplittingAnEmoji() {
        val long = "a".repeat(BeadDrop.NOTE_MAX_LENGTH + 10)
        assertEquals(BeadDrop.NOTE_MAX_LENGTH, BeadDrop.normalizeNote(long)!!.length)
        // 59자 뒤에 두 칸짜리 이모지: 반쪽을 남기지 않고 59자에서 자른다
        val emoji = "a".repeat(BeadDrop.NOTE_MAX_LENGTH - 1) + "\uD83C\uDF31"
        assertEquals("a".repeat(BeadDrop.NOTE_MAX_LENGTH - 1), BeadDrop.clipNote(emoji))
    }
}
