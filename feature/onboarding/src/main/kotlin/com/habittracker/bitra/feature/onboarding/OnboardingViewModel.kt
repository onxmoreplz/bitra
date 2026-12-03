package com.habittracker.bitra.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.CreateHabitResult
import com.habittracker.bitra.core.data.repository.HabitDraft
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.OnboardingRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.BeadStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 첫 실행 안내. 마지막 장에서 이름만 받아 첫 습관을 바로 만든다.
 * 구슬 색·병 크기·하루 한도는 만들기 화면의 기본값과 같고, 나중에 상세 화면의 Edit에서 바꾼다.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val onboardingRepository: OnboardingRepository,
    private val timeSource: TimeSource,
) : ViewModel() {

    private val mutableState = MutableStateFlow(OnboardingState())
    val state: StateFlow<OnboardingState> = mutableState.asStateFlow()

    private val sideEffects = Channel<OnboardingSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<OnboardingSideEffect> = sideEffects.receiveAsFlow()

    fun onIntent(intent: OnboardingIntent) {
        val before = mutableState.value
        mutableState.update { OnboardingReducer.reduce(it, intent) }
        if (intent == OnboardingIntent.StartJar && !before.isSaving && mutableState.value.isSaving) {
            start(mutableState.value.habitName)
        }
    }

    private fun start(name: String) = viewModelScope.launch {
        val draft = HabitDraft(
            title = name.trim(),
            subtitle = null,
            startDate = timeSource.today(),
            beadStyle = BeadStyle.ALTERNATING,
        )
        val effect = when (val result = habitRepository.createHabit(draft)) {
            is CreateHabitResult.Created -> OnboardingSideEffect.OpenHabit(result.habit.id)
            is CreateHabitResult.Blocked -> OnboardingSideEffect.OpenHabitList
        }
        onboardingRepository.markCompleted()
        mutableState.update(OnboardingReducer::saveFinished)
        sideEffects.send(effect)
    }
}
