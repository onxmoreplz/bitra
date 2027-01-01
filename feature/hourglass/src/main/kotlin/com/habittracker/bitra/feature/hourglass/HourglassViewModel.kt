package com.habittracker.bitra.feature.hourglass

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.analytics.AnalyticsTracker
import com.habittracker.bitra.core.data.repository.HourglassRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.domain.AnalyticsEvent
import com.habittracker.bitra.core.model.HourglassRun
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HourglassViewModel @Inject constructor(
    private val hourglass: HourglassRepository,
    settings: SettingsRepository,
    private val timeSource: TimeSource,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    // 흐르는 중에 열면 첫 화면부터 흐르고 있어야 한다: 늦게 알면 유리가 다시 도는 것처럼 보인다
    private val mutableState = MutableStateFlow(
        show(HourglassState(minutes = hourglass.minutes.value), hourglass.run.value),
    )
    val state: StateFlow<HourglassState> = mutableState.asStateFlow()

    private val sideEffects = Channel<HourglassSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<HourglassSideEffect> = sideEffects.receiveAsFlow()

    init {
        // 화면이 보이는 동안에만 초를 센다. 끝나는 시각은 알림 쪽(HourglassService)이 따로 지킨다
        val watched = mutableState.subscriptionCount.map { it > 0 }.distinctUntilChanged()
        combine(hourglass.run, watched) { run, seen -> run to seen }
            .flatMapLatest { (run, seen) -> seconds(run, seen) }
            .onEach { run -> mutableState.update { show(it, run) } }
            .launchIn(viewModelScope)
        settings.feedback
            .onEach { feedback -> mutableState.update { it.copy(hapticsEnabled = feedback.hapticsEnabled) } }
            .launchIn(viewModelScope)
    }

    private fun show(state: HourglassState, run: HourglassRun?): HourglassState =
        if (run == null) {
            HourglassReducer.setting(state)
        } else {
            HourglassReducer.flowing(state, run, timeSource.now(), timeSource.zone())
        }

    /** 남은 초가 바뀔 때마다 [run] 을 다시 흘린다. 다 떨어지거나 보는 사람이 없으면 멈춘다. */
    private fun seconds(run: HourglassRun?, seen: Boolean): Flow<HourglassRun?> = flow {
        emit(run)
        var left = if (run != null && seen) run.remaining(timeSource.now()).toMillis() else 0L
        while (run != null && left > 0L) {
            // 초가 바뀌는 순간에 맞춰 깨어난다
            delay((left - 1) % SECOND + 1)
            emit(run)
            left = run.remaining(timeSource.now()).toMillis()
        }
    }

    fun onIntent(intent: HourglassIntent) {
        when (intent) {
            is HourglassIntent.PourSand -> pour(intent.minutes)
            HourglassIntent.TurnOver -> turnOver()
            HourglassIntent.Stop -> hourglass.clear()
            HourglassIntent.AnswerNotifications -> hourglass.markAskedForNotifications()
        }
    }

    private fun pour(minutes: Int) {
        mutableState.update { HourglassReducer.pour(it, minutes) }
        // 다 떨어진 모래시계에 새로 담으면 그 기록은 지운다
        if (mutableState.value.phase == HourglassPhase.Setting && hourglass.run.value != null) hourglass.clear()
    }

    private fun turnOver() {
        if (mutableState.value.phase == HourglassPhase.Running) return
        hourglass.turnOver(mutableState.value.minutes)
        analytics.log(AnalyticsEvent.HourglassStarted(mutableState.value.minutes))
        if (!hourglass.askedForNotifications) sideEffects.trySend(HourglassSideEffect.AskForNotifications)
    }

    /** 다 떨어진 것을 보고 나가면 다음에는 모래를 담는 화면부터 연다. */
    override fun onCleared() {
        if (mutableState.value.phase == HourglassPhase.Done) hourglass.clear()
    }

    private companion object {
        const val SECOND = 1_000L
    }
}
