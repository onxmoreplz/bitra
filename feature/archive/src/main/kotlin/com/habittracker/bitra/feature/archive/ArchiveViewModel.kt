package com.habittracker.bitra.feature.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.BirthdayRepository
import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.SharedJarRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.Habit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArchiveViewModel @Inject constructor(
    habitRepository: HabitRepository,
    private val beadRepository: BeadRepository,
    private val sharedJarRepository: SharedJarRepository,
    diaryRepository: DiaryRepository,
    private val birthdayRepository: BirthdayRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val mutableState = MutableStateFlow(ArchiveState())
    val state: StateFlow<ArchiveState> = mutableState.asStateFlow()

    private val sideEffects = Channel<ArchiveSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<ArchiveSideEffect> = sideEffects.receiveAsFlow()

    init {
        val zone = timeSource.zone()
        // 습관마다 구슬 기록을 묶어 읽는다: 병 하나를 채운 기간·메모는 구슬 기록에서 나온다
        habitRepository.observeHabits()
            .flatMapLatest { habits ->
                if (habits.isEmpty()) {
                    flowOf(emptyList<HabitBeads>())
                } else {
                    combine(habits.map(::beadsOf)) { it.toList() }
                }
            }
            .combine(diaryRepository.observeVolumes()) { records, volumes ->
                ArchiveReducer.withDiaries(ArchiveReducer.reduce(records, zone), volumes, diaryRepository.currentBook())
            }
            // 기록이 바뀌어도 크게 열어 둔 병과 골라 둔 습관은 그대로다
            .onEach { loaded ->
                mutableState.update {
                    loaded.copy(openKey = it.openKey, shownHabitId = it.shownHabitId, cabinet = it.cabinet)
                }
            }
            .launchIn(viewModelScope)
        timeSource.recheck(beadRepository.observeEarnedEventDays())
            .combine(birthdayRepository.birthday, ::Pair)
            .onEach { (days, birthday) ->
                mutableState.update { ArchiveReducer.withEarnedBeads(it, days, timeSource.today(), birthday) }
            }
            .launchIn(viewModelScope)
    }

    private fun beadsOf(habit: Habit): Flow<HabitBeads> {
        val drops = beadRepository.observeDrops(habit.id)
        val jarId = habit.sharedJarId ?: return drops.map { HabitBeads(habit, it) }
        return combine(drops, sharedJarRepository.observeMembers(jarId)) { beads, members ->
            HabitBeads(habit, beads, members)
        }
    }

    fun onIntent(intent: ArchiveIntent) {
        mutableState.update { ArchiveReducer.reduce(it, intent) }
        when (intent) {
            is ArchiveIntent.OpenHabit -> sideEffects.trySend(ArchiveSideEffect.NavigateToHabit(intent.habitId))
            is ArchiveIntent.OpenDiary -> sideEffects.trySend(ArchiveSideEffect.NavigateToDiary(intent.book))
            is ArchiveIntent.SaveBirthday -> birthdayRepository.set(intent.birthday)
            else -> Unit
        }
    }
}
