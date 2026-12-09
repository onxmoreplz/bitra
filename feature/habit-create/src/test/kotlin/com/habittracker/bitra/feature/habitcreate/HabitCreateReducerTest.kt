package com.habittracker.bitra.feature.habitcreate

import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.JarSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class HabitCreateReducerTest {

    private val ready = HabitCreateState(title = "독서", startDate = LocalDate.of(2026, 12, 1), dailyLimit = 3)

    @Test
    fun editTitleIsCappedAtMaxLength() {
        val state = HabitCreateReducer.reduce(ready, HabitCreateIntent.EditTitle("가".repeat(50)))
        assertEquals(HabitCreateState.TITLE_MAX_LENGTH, state.title.length)
    }

    @Test
    fun chooseBeadStyleChangesTheStyle() {
        val state = HabitCreateReducer.reduce(ready, HabitCreateIntent.ChooseBeadStyle(BeadStyle.WOOD))
        assertEquals(BeadStyle.WOOD, state.beadStyle)
    }

    @Test
    fun submitStartsSavingOnlyWhenTitleIsPresent() {
        assertTrue(HabitCreateReducer.reduce(ready, HabitCreateIntent.Submit).isSaving)
        val blank = ready.copy(title = "   ")
        assertFalse(HabitCreateReducer.reduce(blank, HabitCreateIntent.Submit).isSaving)
    }

    @Test
    fun startDateDefaultsToTodayOnce() {
        val today = LocalDate.of(2026, 12, 1)
        val started = HabitCreateReducer.startedOn(HabitCreateState(), today)
        assertEquals(today, started.startDate)
        assertEquals(today, HabitCreateReducer.startedOn(started, today.plusDays(1)).startDate)
    }

    @Test
    fun chooseJarSizeChangesTheSize() {
        val state = HabitCreateReducer.reduce(ready, HabitCreateIntent.ChooseJarSize(JarSize.SMALL))
        assertEquals(JarSize.SMALL, state.jarSize)
    }

    @Test
    fun chooseDailyLimitStoresTheLimit() {
        val state = HabitCreateReducer.reduce(HabitCreateState(), HabitCreateIntent.ChooseDailyLimit(3))
        org.junit.Assert.assertEquals(3, state.dailyLimit)
    }

    @Test
    fun savingWaitsUntilADailyLimitIsChosen() {
        val unchosen = ready.copy(dailyLimit = null)
        assertFalse(HabitCreateReducer.reduce(unchosen, HabitCreateIntent.Submit).isSaving)
    }

    @Test
    fun reminderIntentsEditTheReminder() {
        val on = HabitCreateReducer.reduce(HabitCreateState(), HabitCreateIntent.TurnReminder(true))
        assertTrue(on.reminder.enabled)
        val timed = HabitCreateReducer.reduce(on, HabitCreateIntent.ChooseReminderTime(LocalTime.of(6, 45)))
        assertEquals(LocalTime.of(6, 45), timed.reminder.time)
        val noSunday = HabitCreateReducer.reduce(timed, HabitCreateIntent.ToggleReminderDay(DayOfWeek.SUNDAY))
        assertFalse(DayOfWeek.SUNDAY in noSunday.reminder.days)
        val back = HabitCreateReducer.reduce(noSunday, HabitCreateIntent.ToggleReminderDay(DayOfWeek.SUNDAY))
        assertTrue(DayOfWeek.SUNDAY in back.reminder.days)
    }

    @Test
    fun fillTogetherNeedsSignInAndSwapsTwoToneForWood() {
        val guest = HabitCreateState(beadStyle = BeadStyle.ALTERNATING)
        assertEquals(guest, HabitCreateReducer.reduce(guest, HabitCreateIntent.TurnFillTogether(true)))
        val signedIn = guest.copy(signedIn = true)
        val on = HabitCreateReducer.reduce(signedIn, HabitCreateIntent.TurnFillTogether(true))
        assertEquals(true, on.fillTogether)
        assertEquals("함께 채우는 병은 사람마다 한 색", BeadStyle.WOOD, on.beadStyle)
        assertEquals(on, HabitCreateReducer.reduce(on, HabitCreateIntent.ChooseBeadStyle(BeadStyle.ALTERNATING)))
        assertEquals(false, HabitCreateReducer.withSignedIn(on, signedIn = false).fillTogether)
    }
}
