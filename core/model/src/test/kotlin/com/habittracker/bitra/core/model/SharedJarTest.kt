package com.habittracker.bitra.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class SharedJarTest {

    private val t0 = Instant.parse("2026-12-07T00:00:00Z")
    private val me = JarMember("j", "me", "Doyoung", BeadColor.WOOD, t0)
    private val mina = JarMember("j", "mina", "Mina", BeadColor.WHITE, t0)

    @Test
    fun theNewMemberGetsTheColorNobodyActiveUses() {
        assertEquals(BeadColor.WHITE, SharedJar.colorForNewMember(listOf(me)))
        assertNull("두 사람이면 자리가 없다", SharedJar.colorForNewMember(listOf(me, mina)))
        // 떠난 사람의 색과 자리는 다시 쓸 수 있다
        val left = mina.copy(leftAt = t0.plusSeconds(60))
        assertEquals(BeadColor.WHITE, SharedJar.colorForNewMember(listOf(me, left)))
        assertEquals(BeadColor.WHITE, SharedJar.colorForNewMember(listOf(me, mina.copy(accountDeleted = true))))
    }

    @Test
    fun eachBeadTakesItsOwnersColor() {
        val drops = listOf(
            BeadDrop("1", "h", t0, ownerUid = "me"),
            BeadDrop("2", "h", t0, ownerUid = "mina"),
            BeadDrop("3", "h", t0, ownerUid = "stranger"),
        )
        assertEquals(
            listOf(BeadColor.WOOD, BeadColor.WHITE, BeadColor.WOOD),
            SharedJar.beadColors(drops, listOf(me, mina), fallback = BeadColor.WOOD),
        )
    }

    @Test
    fun countsActiveBeadsPerMember() {
        val drops = listOf(
            BeadDrop("1", "h", t0, ownerUid = "me"),
            BeadDrop("2", "h", t0, ownerUid = "me", deletedAt = t0),
            BeadDrop("3", "h", t0, ownerUid = "mina"),
        )
        assertEquals(mapOf("me" to 1, "mina" to 1), SharedJar.beadsPerMember(drops, listOf(me, mina)))
    }

    @Test
    fun jarOrderFollowsArrivalOnThisDevice() {
        // 상대가 오프라인에서 먼저 담았어도, 이 기기에 늦게 도착했으면 위에 쌓인다
        val mine = BeadDrop("mine", "h", t0.plusSeconds(100))
        val theirs = BeadDrop("theirs", "h", t0, ownerUid = "mina", receivedAt = t0.plusSeconds(200))
        assertEquals(listOf("mine", "theirs"), listOf(theirs, mine).sortedWith(BeadDrop.JAR_ORDER).map { it.id })
    }

    @Test
    fun woodShareCountsOnlyTheBeadsInTheCurrentJar() {
        val drops = listOf(
            BeadDrop("1", "h", t0, ownerUid = "me"),
            BeadDrop("2", "h", t0.plusSeconds(1), ownerUid = "me"),
            BeadDrop("3", "h", t0.plusSeconds(2), ownerUid = "mina"),
            BeadDrop("4", "h", t0.plusSeconds(3), ownerUid = "me", deletedAt = t0),
        )
        // 봉인한 병에 든 1·2 번은 빼고, 지운 4 번도 빼면 지금 병에는 mina 의 흰 구슬 하나
        assertEquals(0f, SharedJar.woodShare(drops, listOf(me, mina), BeadColor.WOOD, beadsInJar = 1)!!, 0f)
        assertEquals(2f / 3, SharedJar.woodShare(drops, listOf(me, mina), BeadColor.WOOD, beadsInJar = 3)!!, 1e-6f)
        assertNull("빈 병", SharedJar.woodShare(drops, listOf(me, mina), BeadColor.WOOD, beadsInJar = 0))
    }

    @Test
    fun leavingTakesOnlyMyBeadsIntoANewPersonalJar() {
        val jar = Habit(
            id = "j", title = "Run", subtitle = "together", startDate = java.time.LocalDate.of(2026, 12, 1),
            beadStyle = BeadStyle.WOOD, createdAt = t0, updatedAt = t0, jarSize = JarSize.SMALL, dailyLimit = 1,
            sealedAtBeads = 30, sharedJarId = "j",
        )
        val position = BeadPosition(0.01f, 0.02f, 0.03f)
        val drops = listOf(
            BeadDrop("1", "j", t0.plusSeconds(20), position, ownerUid = "me", note = "cold", receivedAt = t0),
            BeadDrop("2", "j", t0.plusSeconds(10), ownerUid = "mina"),
            BeadDrop("3", "j", t0.plusSeconds(5), ownerUid = "me"),
            BeadDrop("4", "j", t0.plusSeconds(1), ownerUid = "me", deletedAt = t0),
        )
        var next = 0
        val now = t0.plusSeconds(999)
        val (habit, beads) = SharedJar.personalCopy(jar, drops, me, { "n${next++}" }, now)

        assertEquals("n0", habit.id)
        assertNull(habit.sharedJarId)
        assertNull("새 병이라 봉인 기록은 잇지 않는다", habit.sealedAtBeads)
        assertEquals(listOf("Run", "together"), listOf(habit.title, habit.subtitle))
        assertEquals(JarSize.SMALL to 1, habit.jarSize to habit.dailyLimit)
        assertEquals(BeadStyle.WOOD, habit.beadStyle)
        // 내 활성 구슬만, 담은 순서로. 메모·담은 시각은 그대로, 위치·주인·도착 시각은 비운다
        assertEquals(listOf(t0.plusSeconds(5), t0.plusSeconds(20)), beads.map { it.droppedAt })
        assertEquals(listOf(null, "cold"), beads.map { it.note })
        assertEquals(listOf("n1", "n2"), beads.map { it.id })
        assertTrue(beads.all { it.habitId == "n0" && it.ownerUid == null && it.restingPosition == null })
        assertTrue(beads.all { it.receivedAt == null && it.updatedAt == now })
        val white = SharedJar.personalCopy(jar, drops, mina, { "w" }, now).first
        assertEquals(BeadStyle.WHITE, white.beadStyle)
    }

    @Test
    fun beadsOfADeletedAccountKeepTheirColor() {
        val gone = mina.copy(leftAt = t0.plusSeconds(60), accountDeleted = true, displayName = "")
        val drops = listOf(
            BeadDrop("1", "h", t0, ownerUid = SharedJar.DELETED_OWNER),
            BeadDrop("2", "h", t0, ownerUid = "me"),
        )
        assertEquals(
            listOf(BeadColor.WHITE, BeadColor.WOOD),
            SharedJar.beadColors(drops, listOf(me, gone), BeadColor.WOOD),
        )
        assertEquals(mapOf("me" to 1, "mina" to 1), SharedJar.beadsPerMember(drops, listOf(me, gone)))
        assertEquals(gone, SharedJar.ownerOf(drops[0], listOf(me, gone)))
    }
}
