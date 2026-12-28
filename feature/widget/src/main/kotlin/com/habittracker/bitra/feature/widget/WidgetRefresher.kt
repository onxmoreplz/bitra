package com.habittracker.bitra.feature.widget

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.HabitLocks
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.time.TimeSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 앱에서(또는 동기화로) 습관·구슬이 바뀌거나 구독이 끝나거나 밤낮 테마를 켜고 끄면 홈 화면 위젯을 다시 그린다.
 * 위젯 스스로는 화면을 그리는 동안(최대 수십 초)만 기록을 지켜보고, 그 뒤의 변경은 이 신호로 받는다.
 * 앱 프로세스가 살아 있는 동안만 동작한다. 그 밖의 경우는 위젯의 1시간 주기 갱신이 맞춘다.
 */
@Singleton
class WidgetRefresher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val habitRepository: HabitRepository,
    private val beadRepository: BeadRepository,
    private val habitLocks: HabitLocks,
    private val timeSource: TimeSource,
    private val settingsRepository: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    fun start() {
        scope.launch {
            combine(
                habitRepository.observeHabits(),
                beadRepository.observeActiveCounts(),
                habitLocks.lockedIds,
                timeSource.corrections,
                settingsRepository.daylight,
            ) { habits, counts, locked, corrections, daylight -> listOf(habits, counts, locked, corrections, daylight) }
                // 앱을 켤 때의 첫 값은 위젯이 이미 그린 내용과 같다
                .drop(1)
                .debounce(REFRESH_DEBOUNCE_MILLIS)
                .collect {
                    runCatching { BitraWidget().updateAll(context) }
                        .onFailure { Log.w(TAG, "widget refresh failed", it) }
                }
        }
    }

    private companion object {
        const val TAG = "WidgetRefresher"
        const val REFRESH_DEBOUNCE_MILLIS = 500L
    }
}
