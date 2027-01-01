package com.habittracker.bitra.feature.habitlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.SharedJarRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.data.time.dayPart
import com.habittracker.bitra.core.data.time.dayParts
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.HabitCreation
import com.habittracker.bitra.core.domain.OliveGrowth
import com.habittracker.bitra.core.model.nameWithoutId
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class HabitListViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val beadRepository: BeadRepository,
    private val sharedJarRepository: SharedJarRepository,
    private val accountRepository: AccountRepository,
    private val services: HabitListServices,
    private val timeSource: TimeSource,
) : ViewModel() {

    private val mutableState = MutableStateFlow(HabitListState(book = services.diary.currentBook()))
    val state: StateFlow<HabitListState> = mutableState.asStateFlow()

    private val sideEffects = Channel<HabitListSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<HabitListSideEffect> = sideEffects.receiveAsFlow()

    init {
        val appEntryRepository = services.appEntry
        // 화면에 들어올 때 한 번만 읽는다. 보는 동안에는 자라지 않는다
        val hours = appEntryRepository.activeHours()
        val stage = OliveGrowth.stage(hours)
        val seen = appEntryRepository.seenGrowthStage()
        // 처음 켠 사람은 알리지 않고 지금 단계만 기억한다. 이전에 본 단계보다 자랐을 때만 알린다 (2026-12-17)
        if (seen != stage) appEntryRepository.markGrowthStageSeen(stage)
        mutableState.update {
            it.copy(
                activeHours = hours,
                oliveGrewTo = stage.takeIf { seen != null && stage > seen },
                // 첫 화면부터 맞는 빛이라야 흰 벽이 번쩍이지 않는다
                dayPart = timeSource.dayPart(services.settings.daylight.value),
            )
        }
        observeCards()
        observeDiaries()
        observeHourglass()
        // 시간대가 바뀌는 시각에는 DayTurn 이 시계를 다시 읽게 한다
        timeSource.dayParts(services.settings.daylight)
            .onEach { part -> mutableState.update { it.copy(dayPart = part) } }
            .launchIn(viewModelScope)
        timeSource.recheck(beadRepository.observeEarnedEventDays())
            .onEach { days -> mutableState.update { HabitListReducer.withEarnedDays(it, days, timeSource.today()) } }
            .launchIn(viewModelScope)
        accountRepository.account
            .map { account -> (account as? Account.SignedIn)?.displayName?.let(::nameWithoutId) }
            .map { name -> name?.takeIf(String::isNotEmpty) }
            .distinctUntilChanged()
            .onEach { name -> mutableState.update { it.copy(userName = name) } }
            .launchIn(viewModelScope)
        services.locks.lockedIds
            .onEach { locked -> mutableState.update { it.copy(lockedIds = locked) } }
            .launchIn(viewModelScope)
        habitRepository.guestsOverLimit
            .onEach { count -> mutableState.update { it.copy(guestsOverLimit = count) } }
            .launchIn(viewModelScope)
    }

    /** "오늘"은 여기서 한 번 계산해 둔다. 날이 바뀌거나 서버 시각이 도착하면 새로 센다 ([TimeSource.corrections]). */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeCards() {
        timeSource.corrections.flatMapLatest {
            val today = timeSource.today()
            val startOfToday = today.atStartOfDay(timeSource.zone()).toInstant()
            combine(
                habitRepository.observeHabits(),
                beadRepository.observeActiveCounts(),
                beadRepository.observeActiveCountsSince(startOfToday),
                observeSharedCards(),
                beadRepository.observeEventBeads(),
            ) { habits, counts, todayCounts, sharedCards, eventBeads ->
                mutableState.update {
                    val cards = HabitListReducer.reduce(it, habits, counts, todayCounts, today)
                    HabitListReducer.withEventBeads(HabitListReducer.withSharedCards(cards, sharedCards), eventBeads)
                }
            }
        }.launchIn(viewModelScope)
    }

    /** 선반의 다이어리는 1월과 7월에 새 권이 되고, 글이 있는 지난 권은 보관함에 꽂힌다 (2026-12-31). */
    private fun observeDiaries() {
        services.diary.observeVolumes()
            .onEach { volumes ->
                val book = services.diary.currentBook()
                mutableState.update {
                    HabitListReducer.withDiaries(it, book, volumes, services.appEntry.seenBook())
                }
            }
            .launchIn(viewModelScope)
    }

    /** 모래시계가 흐르는 동안에는 선반의 모래시계도 같은 속도로 줄어든다. 그림이 다섯 장이라 4분의 1씩 나눠 바꾼다. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeHourglass() {
        services.hourglass.run
            .flatMapLatest { run ->
                flow {
                    var left = run?.left(timeSource.now()) ?: 0f
                    while (run != null && left > 0f) {
                        emit(HabitListReducer.sandQuarters(left))
                        delay(minOf(run.remaining(timeSource.now()).toMillis(), SAND_CHECK_MILLIS))
                        left = run.left(timeSource.now())
                    }
                    emit(0)
                }
            }
            .distinctUntilChanged()
            .onEach { quarters -> mutableState.update { it.copy(sandQuarters = quarters) } }
            .launchIn(viewModelScope)
    }

    private fun closeShelvedNotice(openArchive: Boolean) {
        services.appEntry.markBookSeen(mutableState.value.book)
        mutableState.update { it.copy(justShelved = null) }
        if (openArchive) sideEffects.trySend(HabitListSideEffect.NavigateToArchive)
    }

    /** 함께 채우는 병마다 두 색 비율과 몫. 함께 채우는 병이 없으면 구슬·멤버를 지켜보지 않는다. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeSharedCards(): Flow<Map<String, SharedCardUi>> =
        habitRepository.observeHabits()
            .map { habits -> habits.filter { it.isShared } }
            .distinctUntilChanged()
            .flatMapLatest { shared ->
                if (shared.isEmpty()) return@flatMapLatest flowOf(emptyMap())
                val myUid = accountRepository.account.map { (it as? Account.SignedIn)?.uid }.distinctUntilChanged()
                val perJar = shared.map { habit ->
                    combine(
                        beadRepository.observeDrops(habit.id),
                        sharedJarRepository.observeMembers(checkNotNull(habit.sharedJarId)),
                        myUid,
                    ) { drops, members, uid -> habit.id to HabitListReducer.sharedCardOf(habit, drops, members, uid) }
                }
                combine(perJar) { pairs -> pairs.toMap() }
            }

    fun onIntent(intent: HabitListIntent) {
        when (intent) {
            is HabitListIntent.OpenHabit -> sideEffects.trySend(HabitListSideEffect.NavigateToDetail(intent.habitId))
            HabitListIntent.OpenSettings -> sideEffects.trySend(HabitListSideEffect.NavigateToSettings)
            HabitListIntent.OpenDiary -> sideEffects.trySend(HabitListSideEffect.NavigateToDiary)
            HabitListIntent.OpenHourglass -> sideEffects.trySend(HabitListSideEffect.NavigateToHourglass)
            HabitListIntent.OpenArchive -> sideEffects.trySend(HabitListSideEffect.NavigateToArchive)
            HabitListIntent.OpenBeadCabinet -> sideEffects.trySend(HabitListSideEffect.NavigateToBeadCabinet)
            HabitListIntent.JoinWithCode -> sideEffects.trySend(HabitListSideEffect.NavigateToJoin)
            HabitListIntent.OpenOliveStatus,
            HabitListIntent.DismissOliveStatus,
            HabitListIntent.DismissOliveGrowthNotice,
            -> mutableState.update { HabitListReducer.reduceOlive(it, intent) }
            HabitListIntent.DismissShelvedDiary,
            HabitListIntent.OpenShelvedDiary,
            -> closeShelvedNotice(openArchive = intent == HabitListIntent.OpenShelvedDiary)
            HabitListIntent.DismissGuestOverLimit -> habitRepository.acknowledgeGuestsOverLimit()
            HabitListIntent.CreateHabit -> viewModelScope.launch { sideEffects.send(createEffect()) }
        }
    }

    private suspend fun createEffect(): HabitListSideEffect = when (habitRepository.checkCreate()) {
        HabitCreation.Allowed -> HabitListSideEffect.NavigateToCreate
        HabitCreation.NeedsSignIn -> HabitListSideEffect.ShowSignInRequired
        HabitCreation.NeedsUpgrade -> HabitListSideEffect.ShowUpgradeRequired
    }

    private companion object {
        /** 선반의 모래가 얼마나 남았는지 다시 보는 간격. */
        const val SAND_CHECK_MILLIS = 5_000L
    }
}
