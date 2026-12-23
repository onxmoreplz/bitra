package com.habittracker.bitra.feature.diary

import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestSettingsRepository
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class DiaryLockViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = TestSettingsRepository()
    private val session = DiaryLockSession()
    private lateinit var viewModel: DiaryLockViewModel

    @Before
    fun setUp() {
        viewModel = DiaryLockViewModel(settings, session)
    }

    @Test
    fun withoutTheSettingTheDiaryIsOpen() {
        assertTrue(viewModel.state.value.isReady)
        assertFalse(viewModel.state.value.isLocked)
    }

    @Test
    fun itOpensAfterUnlockingAndLocksAgainWhenTheAppIsHidden() {
        settings.diaryLock.value = true
        assertTrue(viewModel.state.value.isLocked)
        viewModel.onIntent(DiaryLockIntent.Unlock)
        assertFalse(viewModel.state.value.isLocked)
        viewModel.onIntent(DiaryLockIntent.HideApp)
        assertTrue(viewModel.state.value.isLocked)
    }

    @Test
    fun otherDiaryScreensShareTheSameUnlock() {
        settings.diaryLock.value = true
        viewModel.onIntent(DiaryLockIntent.Unlock)
        assertFalse(DiaryLockViewModel(settings, session).state.value.isLocked)
    }
}
