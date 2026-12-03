package com.habittracker.bitra.feature.settings

import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestSettingsRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = TestSettingsRepository()
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        viewModel = SettingsViewModel(settings)
    }

    @Test
    fun turnSoundsOffIsShownAndSaved() {
        viewModel.onIntent(SettingsIntent.TurnSounds(false))
        assertFalse(viewModel.state.value.soundsEnabled)
        assertFalse(settings.feedback.value.soundsEnabled)
        assertTrue(viewModel.state.value.hapticsEnabled)
    }

    @Test
    fun turnHapticsOffIsShownAndSaved() {
        viewModel.onIntent(SettingsIntent.TurnHaptics(false))
        assertFalse(viewModel.state.value.hapticsEnabled)
        assertFalse(settings.feedback.value.hapticsEnabled)
    }
}
