package com.example.habittracker.core.domain

import com.example.habittracker.core.model.BeadDrop
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class SyncMergerTest {

    private val t0 = Instant.parse("2026-12-01T00:00:00Z")
    private val t1 = t0.plusSeconds(60)

    @Test
    fun guestOnlyRecordsAreKeptAndUploaded() {
        val local = listOf(BeadDrop("a", "h", t0))
        val result = SyncMerger.merge(local, emptyList())
        assertEquals(local, result.merged)
        assertEquals(local, result.toUpload)
    }

    @Test
    fun remoteOnlyRecordsAreRestoredWithoutUpload() {
        val remote = listOf(BeadDrop("a", "h", t0))
        val result = SyncMerger.merge(emptyList(), remote)
        assertEquals(remote, result.merged)
        assertEquals(emptyList<BeadDrop>(), result.toUpload)
    }

    @Test
    fun newerUndoOnOneDeviceWinsOverOlderCopy() {
        val remote = listOf(BeadDrop("a", "h", t0))
        val undone = BeadDrop("a", "h", t0, updatedAt = t1, deletedAt = t1)
        val result = SyncMerger.merge(listOf(undone), remote)
        assertEquals(listOf(undone), result.merged)
        assertEquals(listOf(undone), result.toUpload)
    }

    @Test
    fun olderLocalCopyDoesNotResurrectRemoteDeletion() {
        val deleted = BeadDrop("a", "h", t0, updatedAt = t1, deletedAt = t1)
        val result = SyncMerger.merge(listOf(BeadDrop("a", "h", t0)), listOf(deleted))
        assertEquals(listOf(deleted), result.merged)
        assertEquals(emptyList<BeadDrop>(), result.toUpload)
    }

    @Test
    fun beadsDroppedOnTwoDevicesAreBothKept() {
        val result = SyncMerger.merge(listOf(BeadDrop("a", "h", t0)), listOf(BeadDrop("b", "h", t1)))
        assertEquals(setOf("a", "b"), result.merged.map { it.id }.toSet())
    }

    @Test
    fun tieGoesToRemoteSoDevicesConverge() {
        val local = BeadDrop("a", "local", t0)
        val remote = BeadDrop("a", "remote", t0)
        assertEquals(listOf(remote), SyncMerger.merge(listOf(local), listOf(remote)).merged)
    }
}
