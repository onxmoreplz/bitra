package com.habittracker.bitra.feature.habitlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.SharedJarRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.HabitCreation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HabitListViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val beadRepository: BeadRepository,
    private val sharedJarRepository: SharedJarRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val mutableState = MutableStateFlow(HabitListState())
    val state: StateFlow<HabitListState> = mutableState.asStateFlow()

    private val sideEffects = Channel<HabitListSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<HabitListSideEffect> = sideEffects.receiveAsFlow()

    init {
        // 자정을 넘겨 화면을 켜 두면 "오늘"이 갱신되지 않는다. 화면에 다시 들어오면 새로 만든다
        val today = timeSource.today()
        val startOfToday = today.atStartOfDay(timeSource.zone()).toInstant()
        combine(
            habitRepository.observeHabits(),
            beadRepository.observeActiveCounts(),
            beadRepository.observeActiveCountsSince(startOfToday),
            observeWoodShares(),
        ) { habits, counts, todayCounts, woodShares ->
            mutableState.update {
                val cards = HabitListReducer.reduce(it, habits, counts, todayCounts, today)
                HabitListReducer.withWoodShares(cards, woodShares)
            }
        }.launchIn(viewModelScope)
    }

    /** 함께 채우는 병마다 두 색 비율. 함께 채우는 병이 없으면 구슬·멤버를 지켜보지 않는다. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeWoodShares(): Flow<Map<String, Float>> =
        habitRepository.observeHabits()
            .map { habits -> habits.filter { it.isShared } }
            .distinctUntilChanged()
            .flatMapLatest { shared ->
                if (shared.isEmpty()) return@flatMapLatest flowOf(emptyMap())
                val perJar = shared.map { habit ->
                    combine(
                        beadRepository.observeDrops(habit.id),
                        sharedJarRepository.observeMembers(checkNotNull(habit.sharedJarId)),
                    ) { drops, members -> habit.id to HabitListReducer.woodShareOf(habit, drops, members) }
                }
                combine(perJar) { pairs -> pairs.mapNotNull { (id, share) -> share?.let { id to it } }.toMap() }
            }

    fun onIntent(intent: HabitListIntent) {
        when (intent) {
            is HabitListIntent.OpenHabit -> sideEffects.trySend(HabitListSideEffect.NavigateToDetail(intent.habitId))
            HabitListIntent.OpenSettings -> sideEffects.trySend(HabitListSideEffect.NavigateToSettings)
            HabitListIntent.JoinWithCode -> sideEffects.trySend(HabitListSideEffect.NavigateToJoin)
            HabitListIntent.CreateHabit -> viewModelScope.launch {
                val effect = when (habitRepository.checkCreate()) {
                    HabitCreation.Allowed -> HabitListSideEffect.NavigateToCreate
                    HabitCreation.NeedsSignIn -> HabitListSideEffect.ShowSignInRequired
                    HabitCreation.NeedsUpgrade -> HabitListSideEffect.ShowUpgradeRequired
                }
                sideEffects.send(effect)
            }
        }
    }
}
