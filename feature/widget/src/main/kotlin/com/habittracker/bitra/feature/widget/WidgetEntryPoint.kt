package com.habittracker.bitra.feature.widget

import android.content.Context
import com.habittracker.bitra.core.data.repository.BeadRepository
import com.habittracker.bitra.core.data.repository.HabitLocks
import com.habittracker.bitra.core.data.repository.HabitRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.repository.SharedJarRepository
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.data.time.dayPart
import com.habittracker.bitra.core.data.time.dayParts
import com.habittracker.bitra.core.model.DayPart
import com.habittracker.bitra.core.model.JarMember
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** 위젯(GlanceAppWidget, ActionCallback)은 Hilt 가 만드는 객체가 아니라서 진입점으로 저장소를 꺼낸다. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetEntryPoint {
    fun habitRepository(): HabitRepository

    fun beadRepository(): BeadRepository

    fun sharedJarRepository(): SharedJarRepository

    fun habitLocks(): HabitLocks

    fun timeSource(): TimeSource

    fun settingsRepository(): SettingsRepository
}

/** 앱의 화면들처럼 밤에는 어둡게 (2026-12-28). */
internal fun WidgetEntryPoint.isNight(): Boolean =
    timeSource().dayPart(settingsRepository().daylight.value) == DayPart.NIGHT

/** 밤이 되거나 설정에서 밤낮 테마를 켜고 끌 때마다 다시 흘린다. */
internal fun WidgetEntryPoint.nights(): Flow<Boolean> =
    timeSource().dayParts(settingsRepository().daylight).map { it == DayPart.NIGHT }

internal fun Context.widgetEntryPoint(): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)

/** 습관과 그 구슬이 바뀔 때마다 위젯 내용을 다시 만든다. */
internal fun WidgetEntryPoint.observeWidget(habitId: String?, lastDropId: String?): Flow<WidgetUiState> =
    if (habitId == null) {
        flowOf(WidgetUiState.NoHabit)
    } else {
        combine(
            habitRepository().observeHabit(habitId),
            beadRepository().observeDrops(habitId),
            observeMembers(habitId),
            habitLocks().lockedIds,
        ) { habit, drops, members, locked ->
            val time = timeSource()
            val state = WidgetUiState.of(habit, drops, time.today(), time.zone(), lastDropId)
            WidgetUiState.withLock(WidgetUiState.withSharedColors(state, habit, drops, members), habitId in locked)
        }
    }

/** 함께 채우는 병이면 그 멤버 (구슬 색). 개인 병은 빈 목록. */
@OptIn(ExperimentalCoroutinesApi::class)
private fun WidgetEntryPoint.observeMembers(habitId: String): Flow<List<JarMember>> =
    habitRepository().observeHabit(habitId)
        .map { it?.sharedJarId }
        .distinctUntilChanged()
        .flatMapLatest { jarId -> jarId?.let { sharedJarRepository().observeMembers(it) } ?: flowOf(emptyList()) }
