package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.model.BeadStyle
import java.time.LocalDate

data class HabitListState(
    val isLoading: Boolean = true,
    val today: LocalDate? = null,
    val habits: List<HabitCardUi> = emptyList(),
) {
    /** 오늘 한 알이라도 담은 병 수. 머리말 "오늘 N병 중 M병에 담았어요"에 쓴다. */
    val habitsDoneToday: Int get() = habits.count { it.todayBeads > 0 }
}

data class HabitCardUi(
    val id: String,
    val title: String,
    val subtitle: String?,
    val beadStyle: BeadStyle,
    val beadsInCurrentJar: Int,
    val completedJars: Int,
    val todayBeads: Int = 0,
    /** 이 습관의 병 하나에 들어가는 구슬 수. */
    val jarCapacity: Int = 100,
    /** 함께 채우는 병: 지금 병의 원목색 구슬 비율. 개인 병이나 빈 병은 null ([beadStyle] 로 그린다). */
    val woodShare: Float? = null,
)

sealed interface HabitListIntent {
    data class OpenHabit(val habitId: String) : HabitListIntent

    data object CreateHabit : HabitListIntent

    data object OpenSettings : HabitListIntent

    /** "Join with a code": 받은 초대 코드로 함께 채우는 병에 참여한다. */
    data object JoinWithCode : HabitListIntent
}

sealed interface HabitListSideEffect {
    data class NavigateToDetail(val habitId: String) : HabitListSideEffect

    data object NavigateToCreate : HabitListSideEffect

    data object NavigateToSettings : HabitListSideEffect

    data object NavigateToJoin : HabitListSideEffect

    /** 비로그인 사용자가 두 번째 습관을 만들려 함. 로그인이 붙기 전까지는 안내만 띄운다. */
    data object ShowSignInRequired : HabitListSideEffect

    data object ShowUpgradeRequired : HabitListSideEffect
}
