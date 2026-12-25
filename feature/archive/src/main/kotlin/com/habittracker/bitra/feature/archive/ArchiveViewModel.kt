package com.habittracker.bitra.feature.archive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.BeadDrop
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
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArchiveViewModel @Inject constructor(
    habitRepository: HabitRepository,
    beadRepository: BeadRepository,
    diaryRepository: DiaryRepository,
    timeSource: TimeSource,
) : ViewModel() {

    private val mutableState = MutableStateFlow(ArchiveState())
    val state: StateFlow<ArchiveState> = mutableState.asStateFlow()

    private val sideEffects = Channel<ArchiveSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<ArchiveSideEffect> = sideEffects.receiveAsFlow()

    init {
        val zone = timeSource.zone()
        // 습관마다 구슬 기록을 묶어 읽는다: 병 하나를 채운 기간·메모 수는 구슬 기록에서 나온다
        habitRepository.observeHabits()
            .flatMapLatest { habits ->
                if (habits.isEmpty()) {
                    flowOf(habits to emptyMap<String, List<BeadDrop>>())
                } else {
                    val perHabit = habits.map { habit ->
                        beadRepository.observeDrops(habit.id).map { habit.id to it }
                    }
                    combine(perHabit) { pairs -> habits to pairs.toMap<String, List<BeadDrop>>() }
                }
            }
            .combine(diaryRepository.observeVolumes()) { (habits, drops), volumes ->
                val jars = ArchiveReducer.reduce(habits, drops, zone)
                ArchiveReducer.withDiaries(jars, volumes, diaryRepository.bookYear())
            }
            .onEach { mutableState.value = it }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: ArchiveIntent) {
        when (intent) {
            is ArchiveIntent.OpenJar -> sideEffects.trySend(ArchiveSideEffect.NavigateToHabit(intent.habitId))
            is ArchiveIntent.OpenDiary -> sideEffects.trySend(ArchiveSideEffect.NavigateToDiary(intent.year))
        }
    }
}
