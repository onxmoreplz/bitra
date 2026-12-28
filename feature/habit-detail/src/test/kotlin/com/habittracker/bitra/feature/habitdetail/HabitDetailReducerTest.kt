package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.domain.ResurfacedNote
import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.JarMember
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.BeadPosition
import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize
import com.habittracker.bitra.core.model.Habit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HabitDetailReducerTest {

    private val seoul = ZoneId.of("Asia/Seoul")
    private val today = LocalDate.of(2026, 12, 1)
    private val habit = Habit(
        "h",
        "아침 스트레칭",
        null,
        LocalDate.of(2026, 10, 20),
        BeadStyle.ALTERNATING,
        Instant.EPOCH,
        Instant.EPOCH,
    )
    private val loaded = HabitDetailState(isLoading = false, totalBeads = 34)

    private fun drops(count: Int, at: Instant) = (0 until count).map { BeadDrop("b$it", "h", at) }

    @Test
    fun dataCountsTotalAndTodayInLocalTime() {
        // 2026-12-01 00:30 KST = 2026-11-30 15:30 UTC → 서울 기준으로는 오늘
        val todayKst = Instant.parse("2026-11-30T15:30:00Z")
        val yesterday = Instant.parse("2026-11-30T14:30:00Z")
        val state = HabitDetailReducer.reduce(
            HabitDetailState(),
            habit,
            drops(2, todayKst) + BeadDrop("old", "h", yesterday),
            today,
            seoul,
        )
        assertEquals(3, state.totalBeads)
        assertEquals(2, state.todayBeads)
        assertEquals(43L, state.dayCount)
    }

    @Test
    fun missingHabitEndsLoadingAsMissing() {
        val state = HabitDetailReducer.reduce(HabitDetailState(), null, emptyList(), today, seoul)
        assertTrue(state.isMissing)
        assertFalse(state.canDropBead)
    }

    /** 스스로 지운 병은 화면이 닫히기 전 잠깐 "사라진 병" 창이 번쩍이지 않는다. */
    @Test
    fun theJarIJustDeletedIsNotCalledMissing() {
        val deleting = HabitDetailReducer.reduce(loaded, HabitDetailIntent.ConfirmDeleteHabit)
        assertFalse(HabitDetailReducer.reduce(deleting, null, emptyList(), today, seoul).isMissing)
        val leaving = loaded.copy(leave = LeaveDialog.Leaving)
        assertFalse(HabitDetailReducer.reduce(leaving, null, emptyList(), today, seoul).isMissing)
    }

    @Test
    fun dropBeadShowsUndo() {
        assertTrue(HabitDetailReducer.reduce(loaded, HabitDetailIntent.DropBead).showUndo)
    }

    @Test
    fun undoLastBeadHidesUndo() {
        val state = HabitDetailReducer.reduce(loaded.copy(showUndo = true), HabitDetailIntent.UndoLastBead)
        assertFalse(state.showUndo)
    }

    private val oldNoted = BeadDrop(
        "old",
        "h",
        Instant.parse("2026-09-01T12:00:00Z"),
        note = "Rainy, but I still went.",
    )

    /** 되살리는 날이 정해진 비율로 오므로, 그런 날이 나올 때까지 날짜를 하루씩 민다. */
    private fun stateOnResurfacingDay(todayBeads: Int = 0): HabitDetailState =
        (0L until 60L).map {
            loaded.copy(
                habitId = "h",
                drops = listOf(oldNoted),
                today = today.plusDays(it),
                zone = seoul,
                todayBeads = todayBeads,
            )
        }.first { it.resurfaceOnDrop != null }

    @Test
    fun firstDropOfTheDayCanResurfaceAnOldNote() {
        val state = stateOnResurfacingDay()
        val after = HabitDetailReducer.reduce(state, HabitDetailIntent.DropBead)
        assertEquals("old", after.resurfaced?.beadId)
        assertEquals("Rainy, but I still went.", after.resurfaced?.note)
    }

    @Test
    fun laterDropsOfTheSameDayNeverResurface() {
        val first = stateOnResurfacingDay()
        val later = first.copy(todayBeads = 1, totalBeads = first.totalBeads + 1)
        assertEquals(null, HabitDetailReducer.reduce(later, HabitDetailIntent.DropBead).resurfaced)
    }

    /** 병을 열 때마다 새로 불러와 바로 담아 본다. 되살리는 날은 며칠에 하루라 60일 동안 뜬 메모를 모은다. */
    private fun notesSeenOnReentry(habit: Habit, drops: List<BeadDrop>, firstDay: LocalDate): Set<String> =
        (0L until 60L).mapNotNull { offset ->
            val opened = HabitDetailReducer.reduce(HabitDetailState(), habit, drops, firstDay.plusDays(offset), seoul)
            assertTrue(opened.canDropBead)
            HabitDetailReducer.reduce(opened, HabitDetailIntent.DropBead).resurfaced?.note
        }.toSet()

    /** 100알을 채우고 뚜껑을 닫은 뒤 다시 들어와 담으면, 닫은 병의 메모가 새 병 위에 떴다 (2026-12-24). */
    @Test
    fun aSealedJarsNotesStayInThatJar() {
        val full = drops(99, Instant.parse("2026-09-02T12:00:00Z")) + oldNoted
        val seen = notesSeenOnReentry(habit.copy(sealedAtBeads = 100), full, today)
        assertEquals(emptySet<String>(), seen)
    }

    @Test
    fun theCurrentJarsNotesStillResurfaceAfterSealing() {
        val full = drops(99, Instant.parse("2026-09-02T12:00:00Z")) + oldNoted
        val next = BeadDrop("next", "h", Instant.parse("2026-10-01T12:00:00Z"), note = "Second jar")
        val seen = notesSeenOnReentry(habit.copy(sealedAtBeads = 100), full + next, today)
        assertEquals(setOf("Second jar"), seen)
    }

    /** 기기 날짜를 앞으로 돌려 담았다가 되돌리면, 새 구슬이 모두 뒷날로 적혀 담을 때마다 "그날 첫 구슬"이 되었다. */
    @Test
    fun beadsDatedAfterTodayDoNotMakeEveryDropTheFirstOfTheDay() {
        val ahead = BeadDrop("ahead", "h", Instant.parse("2027-06-01T12:00:00Z"))
        val seen = notesSeenOnReentry(habit, listOf(oldNoted, ahead), today)
        assertEquals(emptySet<String>(), seen)
    }

    @Test
    fun dismissingOrUndoingRemovesTheResurfacedNote() {
        val shown = loaded.copy(resurfaced = ResurfacedNote("old", LocalDate.of(2026, 9, 1), "note", 30L))
        assertEquals(null, HabitDetailReducer.reduce(shown, HabitDetailResurfaceIntent.DismissResurfaced).resurfaced)
        assertEquals(null, HabitDetailReducer.reduce(shown, HabitDetailIntent.UndoLastBead).resurfaced)
    }

    @Test
    fun openingTheResurfacedNoteOpensThatDayOnTheYearBoard() {
        val day = LocalDate.of(2026, 9, 1)
        val shown = loaded.copy(
            drops = listOf(oldNoted),
            beadsByDay = mapOf(day to 1),
            resurfaced = ResurfacedNote("old", day, "note", 91L),
        )
        val after = HabitDetailReducer.reduce(shown, HabitDetailResurfaceIntent.OpenResurfacedDay)
        assertEquals(2026, after.boardYear)
        assertEquals(day, after.selectedBoardDay)
        assertEquals(null, after.resurfaced)
    }

    @Test
    fun dismissUndoHidesUndo() {
        val state = HabitDetailReducer.reduce(loaded.copy(showUndo = true), HabitDetailIntent.DismissUndo)
        assertFalse(state.showUndo)
    }

    @Test
    fun fullJarBlocksDroppingUntilNewJarStarts() {
        val full = loaded.copy(totalBeads = 100)
        assertTrue(full.isJarFullPending)
        assertEquals(100, full.beadsInJar)
        assertFalse(HabitDetailReducer.reduce(full, HabitDetailIntent.DropBead).showUndo)

        val sealing = HabitDetailReducer.reduce(full, HabitDetailIntent.SealJar)
        assertTrue(sealing.isSealing)
        assertTrue("sealing keeps the full jar on screen", sealing.isJarFullPending)
        val started = HabitDetailReducer.reduce(sealing, HabitDetailIntent.SealingFinished)
        assertFalse(started.isSealing)
        assertFalse(started.isJarFullPending)
        assertEquals(0, started.beadsInJar)
        assertTrue(started.canDropBead)
    }

    @Test
    fun jarDropsAreTheBeadsOfTheCurrentJarOnly() {
        val drops = (0 until 103).map { BeadDrop("b$it", "h", Instant.EPOCH.plusSeconds(it.toLong())) }
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, drops, today, seoul)
        assertEquals(listOf("b100", "b101", "b102"), state.jarDrops.map { it.id })
    }

    @Test
    fun pileSettledSavesOnlyUnsettledBeadsWhenCountsMatch() {
        val placed = BeadPosition(0f, 0.006f, 0f)
        val drops = listOf(
            BeadDrop("old", "h", Instant.EPOCH, restingPosition = placed),
            BeadDrop("new", "h", Instant.EPOCH.plusSeconds(1)),
        )
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, drops, today, seoul)
        val moved = BeadPosition(0.01f, 0.006f, 0f)
        val fresh = BeadPosition(0f, 0.018f, 0f)
        assertEquals(mapOf("new" to fresh), HabitDetailReducer.positionsToSave(state, listOf(moved, fresh)))
        assertEquals(emptyMap<String, BeadPosition>(), HabitDetailReducer.positionsToSave(state, listOf(fresh)))
    }

    private val boardState = loaded.copy(
        today = today,
        startDate = LocalDate.of(2025, 3, 1),
    )

    @Test
    fun openingTheRecordsShowsThisYear() {
        val opened = HabitDetailReducer.reduce(boardState, HabitDetailIntent.OpenYearBoard)
        assertEquals(2026, opened.boardYear)
    }

    @Test
    fun closeYearBoardHidesIt() {
        val closed = HabitDetailReducer.reduce(boardState.copy(boardYear = 2026), HabitDetailIntent.CloseYearBoard)
        assertEquals(null, closed.boardYear)
    }

    @Test
    fun previousYearStopsAtTheStartYear() {
        var state = boardState.copy(boardYear = 2026)
        repeat(3) { state = HabitDetailReducer.reduce(state, HabitDetailIntent.ShowPreviousYear) }
        assertEquals(2025, state.boardYear)
    }

    @Test
    fun nextYearStopsAtThisYear() {
        val state = HabitDetailReducer.reduce(boardState.copy(boardYear = 2025), HabitDetailIntent.ShowNextYear)
        assertEquals(2026, HabitDetailReducer.reduce(state, HabitDetailIntent.ShowNextYear).boardYear)
    }

    @Test
    fun dataGroupsBeadsByLocalDay() {
        val at = Instant.parse("2026-11-30T15:30:00Z") // 12/1 00:30 KST
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, drops(3, at), today, seoul)
        assertEquals(mapOf(today to 3), state.beadsByDay)
    }

    @Test
    fun smallJarFillsAtThirtyBeads() {
        val small = loaded.copy(jarSize = JarSize.SMALL, totalBeads = 30)
        assertTrue(small.isJarFullPending)
        assertEquals(30, small.beadsInJar)
        assertEquals(12, loaded.copy(jarSize = JarSize.SMALL, totalBeads = 42).beadsInJar)
    }

    @Test
    fun habitJarSizeReachesTheState() {
        val state = HabitDetailReducer.reduce(
            HabitDetailState(),
            habit.copy(jarSize = JarSize.SMALL),
            emptyList(),
            today,
            seoul,
        )
        assertEquals(JarSize.SMALL, state.jarSize)
    }

    @Test
    fun dailyLimitBlocksDroppingOnceReached() {
        val limited = HabitDetailReducer.reduce(
            HabitDetailState(),
            habit.copy(dailyLimit = 2),
            drops(2, Instant.parse("2026-12-01T01:00:00Z")),
            today,
            seoul,
        )
        assertTrue(limited.isDailyLimitReached)
        assertFalse(limited.canDropBead)
    }

    @Test
    fun dailyLimitCountsOnlyToday() {
        val yesterdayDrops = drops(5, Instant.parse("2026-11-29T01:00:00Z"))
        val limitedHabit = habit.copy(dailyLimit = 2)
        val limited = HabitDetailReducer.reduce(HabitDetailState(), limitedHabit, yesterdayDrops, today, seoul)
        assertFalse(limited.isDailyLimitReached)
    }

    @Test
    fun editFormStartsFromCurrentValuesAndCannotShrinkTheJar() {
        val large = loaded.copy(title = "독서", jarSize = JarSize.LARGE, dailyLimit = 3)
        var state = HabitDetailReducer.reduce(large, HabitDetailIntent.StartEditHabit)
        assertEquals("독서", state.edit?.title)
        state = HabitDetailReducer.reduce(state, HabitDetailIntent.ChooseEditJarSize(JarSize.SMALL))
        assertEquals(JarSize.LARGE, state.edit?.jarSize)
        state = HabitDetailReducer.reduce(state, HabitDetailIntent.ChooseEditDailyLimit(5))
        assertEquals(5, state.edit?.dailyLimit)
    }

    @Test
    fun smallJarCanGrowAndBlankTitleKeepsTheDialogOpen() {
        val small = loaded.copy(title = "독서", jarSize = JarSize.SMALL)
        var state = HabitDetailReducer.reduce(small, HabitDetailIntent.StartEditHabit)
        state = HabitDetailReducer.reduce(state, HabitDetailIntent.ChooseEditJarSize(JarSize.LARGE))
        assertEquals(JarSize.LARGE, state.edit?.jarSize)
        state = HabitDetailReducer.reduce(state, HabitDetailIntent.EditHabitTitle(""))
        assertTrue(HabitDetailReducer.reduce(state, HabitDetailIntent.SaveEditHabit).edit != null)
        state = HabitDetailReducer.reduce(state, HabitDetailIntent.EditHabitTitle("운동"))
        assertEquals(null, HabitDetailReducer.reduce(state, HabitDetailIntent.SaveEditHabit).edit)
    }

    @Test
    fun openingTheRecordsLeavesTheDaySheetClosed() {
        val state = boardState.copy(beadsByDay = mapOf(today to 2))
        val opened = HabitDetailReducer.reduce(state, HabitDetailIntent.OpenYearBoard)
        assertEquals(null, opened.selectedBoardDay)
        val picked = HabitDetailReducer.reduce(opened, HabitDetailIntent.SelectBoardDay(today))
        assertEquals(today, picked.selectedBoardDay)
        val lowered = HabitDetailReducer.reduce(picked, HabitDetailIntent.CloseBoardDay)
        assertEquals(null, lowered.selectedBoardDay)
        assertEquals("the page stays open", 2026, lowered.boardYear)
        assertEquals(null, HabitDetailReducer.reduce(picked, HabitDetailIntent.CloseYearBoard).selectedBoardDay)
    }

    @Test
    fun theDaySheetTurnsToTheNearestDaysWithBeads() {
        val days = listOf(LocalDate.of(2025, 12, 31), LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 9), today)
        val state = boardState.copy(boardYear = 2026, beadsByDay = days.associateWith { 1 }, selectedBoardDay = days[2])
        val earlier = HabitDetailReducer.reduce(state, HabitDetailIntent.ShowEarlierBoardDay)
        assertEquals(days[1], earlier.selectedBoardDay)
        // 다른 해로는 넘어가지 않는다
        val first = HabitDetailReducer.reduce(earlier, HabitDetailIntent.ShowEarlierBoardDay)
        assertEquals(days[1], first.selectedBoardDay)
        val later = HabitDetailReducer.reduce(state, HabitDetailIntent.ShowLaterBoardDay)
        assertEquals(today, later.selectedBoardDay)
        assertEquals(today, HabitDetailReducer.reduce(later, HabitDetailIntent.ShowLaterBoardDay).selectedBoardDay)
    }

    @Test
    fun selectingADayShowsItsBeadTimes() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, drops(2, at), today, seoul)
            .copy(boardYear = 2026)
        val picked = HabitDetailReducer.reduce(state, HabitDetailIntent.SelectBoardDay(LocalDate.of(2026, 11, 20)))
        assertEquals(LocalDate.of(2026, 11, 20), picked.selectedBoardDay)
        assertEquals(2, picked.selectedDayBeads.size)
    }

    @Test
    fun onlyDaysWithBeadsCanBeSelected() {
        val beadDay = LocalDate.of(2026, 11, 3)
        val state = boardState.copy(boardYear = 2026, beadsByDay = mapOf(beadDay to 1), selectedBoardDay = beadDay)
        val empty = HabitDetailReducer.reduce(state, HabitDetailIntent.SelectBoardDay(LocalDate.of(2026, 11, 4)))
        assertEquals(beadDay, empty.selectedBoardDay)
        val otherYear = HabitDetailReducer.reduce(state, HabitDetailIntent.SelectBoardDay(LocalDate.of(2025, 5, 1)))
        assertEquals(beadDay, otherYear.selectedBoardDay)
    }

    @Test
    fun changingTheYearClosesTheDaySheet() {
        val state = boardState.copy(boardYear = 2026, beadsByDay = mapOf(today to 1), selectedBoardDay = today)
        assertEquals(null, HabitDetailReducer.reduce(state, HabitDetailIntent.ShowPreviousYear).selectedBoardDay)
    }

    @Test
    fun currentStreakKeepsGoingUntilTheDayIsOver() {
        val days = setOf(today.minusDays(2), today.minusDays(1))
        assertEquals(2, currentStreak(days, today))
        assertEquals(0, currentStreak(setOf(today.minusDays(2)), today))
        assertEquals(4, bestStreak((0L..3L).map { today.minusDays(it) }.toSet() + today.minusDays(9)))
    }

    @Test
    fun sealingFinishedWithoutSealingDoesNothing() {
        val state = HabitDetailState(isLoading = false)
        assertEquals(state, HabitDetailReducer.reduce(state, HabitDetailIntent.SealingFinished))
    }

    @Test
    fun savedSealingShowsANewJarAfterReopening() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val sealed = habit.copy(sealedAtBeads = 100)
        val state = HabitDetailReducer.reduce(HabitDetailState(), sealed, drops(100, at), today, seoul)
        assertFalse(state.isJarFullPending)
        assertEquals(0, state.beadsInJar)
        assertEquals(1, state.shelfJars)
    }

    @Test
    fun aFreshSealOnThisScreenSurvivesAnOlderSavedValue() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val sealedHere = HabitDetailState(acknowledgedFullAt = 100)
        val state = HabitDetailReducer.reduce(sealedHere, habit, drops(100, at), today, seoul)
        assertFalse(state.isJarFullPending)
    }

    @Test
    fun addNoteOpensTheEditorForTheLastBeadAndHidesTheToast() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, drops(3, at), today, seoul)
            .copy(showUndo = true)
        val opened = HabitDetailReducer.reduce(state, HabitDetailNoteIntent.AddNoteToLastBead)
        assertEquals(BeadNoteForm("b2", "", isEditing = false), opened.noteEditor)
        assertFalse(opened.showUndo)
    }

    @Test
    fun editingABeadStartsFromItsNote() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val noted = drops(2, at).mapIndexed { i, d -> if (i == 0) d.copy(note = "rainy") else d }
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, noted, today, seoul)
        val opened = HabitDetailReducer.reduce(state, HabitDetailNoteIntent.EditBeadNote("b0"))
        assertEquals(BeadNoteForm("b0", "rainy", isEditing = true), opened.noteEditor)
        // 없는 구슬이면 열지 않는다
        assertEquals(null, HabitDetailReducer.reduce(state, HabitDetailNoteIntent.EditBeadNote("x")).noteEditor)
    }

    @Test
    fun theNoteSheetShowsWhichBeadInTheJarItIs() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, drops(3, at), today, seoul)
        assertEquals(null, state.notedBead)
        val opened = HabitDetailReducer.reduce(state, HabitDetailNoteIntent.EditBeadNote("b2"))
        assertEquals(3, opened.notedBead?.ordinal)
        assertEquals(opened.drops[2].droppedAt, opened.notedBead?.at?.toInstant())
        assertEquals(null, opened.notedBead?.previous)
    }

    /** 새로 쓸 때 바로 앞에 남긴 내 메모를 함께 보인다. */
    @Test
    fun theNoteSheetRemembersTheNoteBeforeThisOne() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val noted = drops(4, at).mapIndexed { i, d -> if (i < 2) d.copy(note = "note $i") else d }
        val state = HabitDetailReducer.reduce(HabitDetailState(), habit, noted, today, seoul)
        val opened = HabitDetailReducer.reduce(state, HabitDetailNoteIntent.EditBeadNote("b3"))
        assertEquals("note 1", opened.notedBead?.previous?.note)
    }

    @Test
    fun typingIsCutAtTheNoteLimitAndSaveOrCancelCloses() {
        val open = HabitDetailState(noteEditor = BeadNoteForm("b0", "", isEditing = false))
        val typed = HabitDetailReducer.reduce(open, HabitDetailNoteIntent.TypeBeadNote("a".repeat(80)))
        assertEquals(BeadDrop.NOTE_MAX_LENGTH, typed.noteEditor!!.text.length)
        assertEquals(null, HabitDetailReducer.reduce(typed, HabitDetailNoteIntent.SaveBeadNote).noteEditor)
        assertEquals(null, HabitDetailReducer.reduce(typed, HabitDetailNoteIntent.CancelBeadNote).noteEditor)
        // 창이 닫혀 있으면 입력은 무시한다
        val closed = HabitDetailState()
        assertEquals(closed, HabitDetailReducer.reduce(closed, HabitDetailNoteIntent.TypeBeadNote("x")))
    }

    private val me = JarMember("h", "me", "Doyoung", BeadColor.WOOD, Instant.EPOCH)
    private val mina = JarMember("h", "mina", "Mina", BeadColor.WHITE, Instant.EPOCH)
    private val sharedInfo = SharedJarInfo(listOf(me, mina), myUid = "me")

    @Test
    fun aSharedJarPaintsEachBeadInItsOwnersColourAndCountsThem() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val drops = listOf(
            BeadDrop("a", "h", at, ownerUid = "me"),
            BeadDrop("b", "h", at.plusSeconds(1), ownerUid = "mina"),
            BeadDrop("c", "h", at.plusSeconds(2), ownerUid = "mina"),
        )
        val state = SharedJarReducer.withShared(HabitDetailState(), sharedInfo)
            .let { HabitDetailReducer.reduce(it, habit.copy(sharedJarId = "h"), drops, today, seoul) }
        assertEquals(listOf(BeadColor.WOOD, BeadColor.WHITE, BeadColor.WHITE), state.jarBeadColors)
        assertEquals(mapOf("me" to 1, "mina" to 2), state.jarBeadsPerMember)
    }

    @Test
    fun theDailyLimitCountsOnlyMyBeads() {
        val now = Instant.parse("2026-12-01T01:00:00Z")
        val drops = listOf(
            BeadDrop("a", "h", now, ownerUid = "mina"),
            BeadDrop("b", "h", now, ownerUid = "mina"),
        )
        val loaded = HabitDetailReducer.reduce(HabitDetailState(), habit.copy(dailyLimit = 1), drops, today, seoul)
        val shared = SharedJarReducer.withShared(loaded, sharedInfo)
        assertEquals(0, shared.todayBeads)
        assertTrue("상대가 담은 만큼 내 한도가 줄지 않는다", shared.canDropBead)
    }

    @Test
    fun partnerBeadsArrivingWhileOpenAreAnnounced() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val first = listOf(BeadDrop("a", "h", at, ownerUid = "me"))
        val opened = SharedJarReducer.withShared(HabitDetailState(), sharedInfo)
            .let { HabitDetailReducer.reduce(it, habit, first, today, seoul) }
        assertEquals("처음 열 때는 알리지 않는다", null, opened.arrival)

        val more = first + BeadDrop("b", "h", at.plusSeconds(5), ownerUid = "mina") +
            BeadDrop("c", "h", at.plusSeconds(6), ownerUid = "mina")
        val arrived = HabitDetailReducer.reduce(opened, habit, more, today, seoul)
        assertEquals(PartnerArrival(mina, 2), arrived.arrival)
        assertEquals(null, HabitDetailReducer.reduce(arrived, HabitDetailSharedIntent.DismissArrival).arrival)
    }

    @Test
    fun aPartnersNoteCanBeReadButNotEdited() {
        val at = Instant.parse("2026-11-20T01:00:00Z")
        val drops = listOf(BeadDrop("theirs", "h", at, ownerUid = "mina", note = "so cold"))
        val state = SharedJarReducer.withShared(HabitDetailState(), sharedInfo)
            .let { HabitDetailReducer.reduce(it, habit, drops, today, seoul) }
        assertEquals(null, HabitDetailReducer.reduce(state, HabitDetailNoteIntent.EditBeadNote("theirs")).noteEditor)
    }

    @Test
    fun leaveDialogCannotBeClosedWhileLeaving() {
        val asking = HabitDetailReducer.reduce(HabitDetailState(), HabitDetailSharedIntent.AskLeave)
        val leaving = HabitDetailReducer.reduce(asking, HabitDetailSharedIntent.ConfirmLeave)
        assertEquals(LeaveDialog.Leaving, leaving.leave)
        val cancelled = HabitDetailReducer.reduce(leaving, HabitDetailSharedIntent.CancelLeave)
        assertEquals("서버에서는 이미 떠났을 수 있다", leaving, cancelled)

        val failed = SharedJarReducer.withLeaveFailed(leaving)
        assertEquals(LeaveDialog.Failed, failed.leave)
        assertEquals(LeaveDialog.Leaving, HabitDetailReducer.reduce(failed, HabitDetailSharedIntent.ConfirmLeave).leave)
        assertEquals(null, HabitDetailReducer.reduce(failed, HabitDetailSharedIntent.CancelLeave).leave)
        // 창이 없을 때 온 확인은 무시한다
        assertEquals(null, HabitDetailReducer.reduce(HabitDetailState(), HabitDetailSharedIntent.ConfirmLeave).leave)
    }

    @Test
    fun aDeletedAccountsBeadIsStillTracedToItsSeat() {
        val gone = sharedInfo.members.last().copy(accountDeleted = true, leftAt = java.time.Instant.EPOCH)
        val info = sharedInfo.copy(members = sharedInfo.members.dropLast(1) + gone)
        val bead = com.habittracker.bitra.core.model.BeadDrop(
            "d", "h", java.time.Instant.EPOCH, ownerUid = com.habittracker.bitra.core.model.SharedJar.DELETED_OWNER,
        )
        assertEquals(gone, info.owner(bead))
    }

    @Test
    fun todaysBeadsAreCountedPerMember() {
        val zone = java.time.ZoneOffset.UTC
        val today = java.time.LocalDate.of(2026, 12, 7)
        val drops = listOf(
            BeadDrop("y", "h", Instant.parse("2026-12-06T23:00:00Z"), ownerUid = "me"),
            BeadDrop("a", "h", Instant.parse("2026-12-07T01:00:00Z"), ownerUid = "me"),
            BeadDrop("b", "h", Instant.parse("2026-12-07T02:00:00Z"), ownerUid = "mina"),
            BeadDrop("c", "h", Instant.parse("2026-12-07T03:00:00Z"), ownerUid = "mina"),
        )
        val state = HabitDetailState(today = today, zone = zone, drops = drops, shared = sharedInfo)
        assertEquals(mapOf("me" to 1, "mina" to 2), state.todayBeadsPerMember)
        assertEquals(emptyMap<String, Int>(), state.copy(shared = null).todayBeadsPerMember)
    }

    // 선반의 완성 병: 두 병을 채웠고 세 번째 병에 구슬 5알이 있다
    private val shelved = HabitDetailState(
        isLoading = false,
        drops = (0 until 205).map { BeadDrop("b$it", "h", Instant.EPOCH.plusSeconds(it.toLong())) },
        totalBeads = 205,
        acknowledgedFullAt = 200,
    )

    @Test
    fun openingAShelfJarShowsItsOwnBeadsInOrder() {
        val opened = HabitDetailReducer.reduce(shelved, HabitDetailShelfIntent.OpenShelfJar(1))
        assertEquals(1, opened.openShelfJar)
        assertEquals((100 until 200).map { "b$it" }, opened.openShelfJarDrops.map { it.id })
    }

    @Test
    fun aJarThatIsNotOnTheShelfCannotBeOpened() {
        // 선반에는 병이 2개뿐이다. 지금 채우는 병(2번)이나 없는 병은 열리지 않는다
        assertEquals(null, HabitDetailReducer.reduce(shelved, HabitDetailShelfIntent.OpenShelfJar(2)).openShelfJar)
        assertEquals(null, HabitDetailReducer.reduce(shelved, HabitDetailShelfIntent.OpenShelfJar(-1)).openShelfJar)
    }

    @Test
    fun closingTheShelfJarClearsIt() {
        val opened = HabitDetailReducer.reduce(shelved, HabitDetailShelfIntent.OpenShelfJar(0))
        assertEquals(null, HabitDetailReducer.reduce(opened, HabitDetailShelfIntent.CloseShelfJar).openShelfJar)
    }
}
