package com.example.habittracker.feature.habitdetail

import com.example.habittracker.core.model.BeadDrop
import com.example.habittracker.core.model.BeadPosition
import com.example.habittracker.core.model.BeadStyle
import com.example.habittracker.core.model.JarProgress
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class HabitDetailState(
    val isLoading: Boolean = true,
    val isMissing: Boolean = false,
    val title: String = "",
    val subtitle: String? = null,
    val beadStyle: BeadStyle = BeadStyle.ALTERNATING,
    val startDate: LocalDate? = null,
    val today: LocalDate? = null,
    /** 되돌리지 않은 구슬, 담은 순서대로. */
    val drops: List<BeadDrop> = emptyList(),
    val totalBeads: Int = 0,
    val todayBeads: Int = 0,
    /** 꽉 찬 병에서 "새 병 시작하기"를 누른 시점의 구슬 수. 저장하지 않는 화면 상태다. */
    val acknowledgedFullAt: Int? = null,
    val showUndo: Boolean = false,
) {
    val progress: JarProgress get() = JarProgress(totalBeads)

    /** 병이 막 찼고 아직 "새 병 시작하기"를 누르지 않았다. 이때는 담기 대신 새 병 버튼을 보여준다. */
    val isJarFullPending: Boolean get() = progress.isJarJustFilled && acknowledgedFullAt != totalBeads

    val beadsInJar: Int get() = if (progress.isJarJustFilled && !isJarFullPending) 0 else progress.beadsInCurrentJar

    /** 지금 병에 들어 있는 구슬 (담은 순서). 장면의 구슬 순서와 같다. */
    val jarDrops: List<BeadDrop> get() = drops.takeLast(beadsInJar)

    val canDropBead: Boolean get() = !isLoading && !isMissing && !isJarFullPending

    /** 시작한 날을 1일째로 센다. */
    val dayCount: Long?
        get() = if (startDate != null && today != null) ChronoUnit.DAYS.between(startDate, today) + 1 else null
}

sealed interface HabitDetailIntent {
    data object DropBead : HabitDetailIntent

    data object UndoLastBead : HabitDetailIntent

    data object StartNewJar : HabitDetailIntent

    data object DismissUndo : HabitDetailIntent

    /**
     * 장면의 무더기가 멈췄다 (사용자 행동이 아니라 장면이 알려주는 사실). 위치는 병의 구슬 순서와 같다.
     * 아직 위치가 없는 구슬만 저장한다 (ARCH-05).
     */
    data class PileSettled(val positions: List<BeadPosition>) : HabitDetailIntent
}
