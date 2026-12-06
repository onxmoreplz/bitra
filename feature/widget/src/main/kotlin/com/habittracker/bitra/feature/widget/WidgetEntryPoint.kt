package com.habittracker.bitra.feature.widget

import android.content.Context
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.time.TimeSource
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf

/** 위젯(GlanceAppWidget, ActionCallback)은 Hilt 가 만드는 객체가 아니라서 진입점으로 저장소를 꺼낸다. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetEntryPoint {
    fun habitRepository(): HabitRepository

    fun beadRepository(): BeadRepository

    fun timeSource(): TimeSource
}

internal fun Context.widgetEntryPoint(): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)

/** 습관과 그 구슬이 바뀔 때마다 위젯 내용을 다시 만든다. */
internal fun WidgetEntryPoint.observeWidget(habitId: String?, lastDropId: String?): Flow<WidgetUiState> =
    if (habitId == null) {
        flowOf(WidgetUiState.NoHabit)
    } else {
        combine(habitRepository().observeHabit(habitId), beadRepository().observeDrops(habitId)) { habit, drops ->
            val time = timeSource()
            WidgetUiState.of(habit, drops, time.today(), time.zone(), lastDropId)
        }
    }
