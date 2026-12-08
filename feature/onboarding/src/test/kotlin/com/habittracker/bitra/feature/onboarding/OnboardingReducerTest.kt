package com.habittracker.bitra.feature.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingReducerTest {

    private fun reduce(state: OnboardingState, vararg intents: OnboardingIntent) =
        intents.fold(state) { acc, intent -> OnboardingReducer.reduce(acc, intent) }

    @Test
    fun nextMovesForwardAndStopsAtTheLastPage() {
        val state = reduce(OnboardingState(), OnboardingIntent.Next, OnboardingIntent.Next, OnboardingIntent.Next)
        assertEquals(OnboardingState.LAST_PAGE, state.page)
    }

    @Test
    fun nextTwiceReachesTheFirstHabitPage() {
        assertTrue(reduce(OnboardingState(), OnboardingIntent.Next, OnboardingIntent.Next).isFirstHabitPage)
    }

    @Test
    fun goBackStopsAtTheFirstPage() {
        assertEquals(0, reduce(OnboardingState(page = 1), OnboardingIntent.GoBack, OnboardingIntent.GoBack).page)
    }

    @Test
    fun editHabitNameIsCutAtTheMaxLength() {
        val long = "a".repeat(OnboardingState.NAME_MAX_LENGTH + 5)
        val state = reduce(OnboardingState(), OnboardingIntent.EditHabitName(long))
        assertEquals(OnboardingState.NAME_MAX_LENGTH, state.habitName.length)
    }

    @Test
    fun pickSuggestionFillsTheName() {
        assertEquals("Stretch", reduce(OnboardingState(), OnboardingIntent.PickSuggestion("Stretch")).habitName)
    }

    @Test
    fun startJarNeedsAName() {
        assertFalse(reduce(OnboardingState(page = 2), OnboardingIntent.StartJar).isSaving)
        assertTrue(reduce(OnboardingState(page = 2, habitName = "Read"), OnboardingIntent.StartJar).isSaving)
    }
}
