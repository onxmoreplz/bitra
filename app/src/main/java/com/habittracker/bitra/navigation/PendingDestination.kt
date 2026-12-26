package com.habittracker.bitra.navigation

import android.content.Intent
import com.habittracker.bitra.core.model.AppIntents
import com.habittracker.bitra.core.model.InviteCode

/**
 * 앱 밖에서 들어와 바로 열어야 할 화면. 화면이 그곳으로 이동하면 비운다.
 * - 홈 화면 위젯의 병
 * - 함께 채우는 병 초대 (앱 링크 `/j/{코드}`, 또는 설치 직후 Play 스토어가 넘겨준 코드)
 */
sealed interface PendingDestination {
    data class OpenHabit(val habitId: String) : PendingDestination

    data class JoinJar(val code: String) : PendingDestination

    /** 달력 일정 알림을 눌렀다. */
    data object OpenCalendar : PendingDestination

    /** 저녁 일기 알림을 눌렀다. */
    data object OpenDiary : PendingDestination

    /** 모래시계 알림을 눌렀다. */
    data object OpenHourglass : PendingDestination
}

fun Intent?.pendingDestination(): PendingDestination? {
    if (this == null) return null
    val calendar = PendingDestination.OpenCalendar.takeIf { getBooleanExtra(AppIntents.EXTRA_OPEN_CALENDAR, false) }
    val diary = PendingDestination.OpenDiary.takeIf { getBooleanExtra(AppIntents.EXTRA_OPEN_DIARY, false) }
    val hourglass = PendingDestination.OpenHourglass.takeIf { getBooleanExtra(AppIntents.EXTRA_OPEN_HOURGLASS, false) }
    val habitId = getStringExtra(AppIntents.EXTRA_OPEN_HABIT_ID)
    val inviteCode = if (action == Intent.ACTION_VIEW) dataString?.let(InviteCode::fromLink) else null
    return calendar
        ?: diary
        ?: hourglass
        ?: habitId?.let(PendingDestination::OpenHabit)
        ?: inviteCode?.let(PendingDestination::JoinJar)
}
