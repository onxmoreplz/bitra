package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.HourglassRun
import kotlinx.coroutines.flow.StateFlow

/**
 * 모래시계 타이머 (2026-12-27). 이 기기에만 남기고 동기화하지 않는다.
 * 뒤집은 시각과 정한 시간만 저장하므로, 앱을 껐다 켜거나 휴대폰을 다시 켜도 남은 시간이 맞는다.
 */
interface HourglassRepository {
    /** 지금 흐르거나 다 흐른 모래시계. 멈추거나 화면을 떠나면 null. */
    val run: StateFlow<HourglassRun?>

    /** 마지막에 정한 시간(분). 다음에 열 때 그대로 담겨 있다. */
    val minutes: StateFlow<Int>

    /** 알림 권한을 한 번 물었는지. 거절한 사람에게 뒤집을 때마다 다시 묻지 않는다. */
    val askedForNotifications: Boolean

    fun turnOver(minutes: Int)

    fun clear()

    fun markAskedForNotifications()
}
