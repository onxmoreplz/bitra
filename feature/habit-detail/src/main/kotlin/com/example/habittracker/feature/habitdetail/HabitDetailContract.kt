package com.example.habittracker.feature.habitdetail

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
}
