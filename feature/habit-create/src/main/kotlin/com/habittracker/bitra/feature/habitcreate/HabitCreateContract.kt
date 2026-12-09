package com.habittracker.bitra.feature.habitcreate

import com.habittracker.bitra.core.model.BeadStyle
import com.habittracker.bitra.core.model.DailyLimits
import com.habittracker.bitra.core.model.JarSize
import com.habittracker.bitra.core.model.ReminderSettings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

data class HabitCreateState(
    val title: String = "",
    val beadStyle: BeadStyle = BeadStyle.ALTERNATING,
    val jarSize: JarSize = JarSize.LARGE,
    /** 하루 최대 구슬 수. 미리 고르지 않고 사용자가 직접 고른다 (2026-12-09). */
    val dailyLimit: Int? = null,
    /** 알림 (이 기기에만 저장). 기본은 꺼짐. */
    val reminder: ReminderSettings = ReminderSettings(),
    /** 시작 날짜 변경은 "과거 날짜 처리"가 정해질 때까지 열지 않는다 (AGENTS.md 미정 항목). */
    val startDate: LocalDate? = null,
    val isSaving: Boolean = false,
    /**
     * 두 사람이 한 병을 채운다 (2026-12-07). 켜면 색 고르기가 "내 구슬 색"(원목색·흰색)이 되고,
     * 초대받는 사람은 남은 색을 받는다. 서버에 병을 두므로 로그인해야 켤 수 있다.
     */
    val fillTogether: Boolean = false,
    val signedIn: Boolean = false,
) {
    val canSubmit: Boolean get() = title.isNotBlank() && startDate != null && dailyLimit != null && !isSaving

    companion object {
        const val TITLE_MAX_LENGTH = 30

        /** 고를 수 있는 하루 한도. */
        val DAILY_LIMIT_OPTIONS: List<Int> = DailyLimits.OPTIONS
    }
}

sealed interface HabitCreateIntent {
    data class EditTitle(val text: String) : HabitCreateIntent

    data class ChooseBeadStyle(val style: BeadStyle) : HabitCreateIntent

    data class ChooseJarSize(val size: JarSize) : HabitCreateIntent

    data class ChooseDailyLimit(val limit: Int) : HabitCreateIntent

    /** 알림 켜기·끄기. 켤 때 필요한 알림 권한은 화면(Route)이 먼저 받는다. */
    data class TurnReminder(val on: Boolean) : HabitCreateIntent

    data class ChooseReminderTime(val time: LocalTime) : HabitCreateIntent

    /** 요일 하나를 넣거나 뺀다. */
    data class ToggleReminderDay(val day: DayOfWeek) : HabitCreateIntent

    /** "Fill together" 켜기·끄기. 로그인하지 않았으면 켜지 않고 로그인 시트를 연다. */
    data class TurnFillTogether(val on: Boolean) : HabitCreateIntent

    data object Submit : HabitCreateIntent
}

sealed interface HabitCreateSideEffect {
    /** 만든 병을 연다. 함께 채우는 병이면 [openInvite] 로 초대 시트를 바로 띄운다. */
    data class NavigateToDetail(val habitId: String, val openInvite: Boolean = false) : HabitCreateSideEffect

    data object ShowSignInRequired : HabitCreateSideEffect

    data object ShowUpgradeRequired : HabitCreateSideEffect

    /** 함께 채우는 병은 서버에 바로 만들어야 하는데 닿지 못했다 (오프라인 등). */
    data object ShowCreateFailed : HabitCreateSideEffect
}
