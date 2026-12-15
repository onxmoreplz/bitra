package com.habittracker.bitra.core.data.analytics

import com.habittracker.bitra.core.domain.AnalyticsEvent
import kotlinx.coroutines.flow.StateFlow

/**
 * 이용 통계 (2026-12-15 결정, 비로그인 포함). 보내는 것은 [AnalyticsEvent] 뿐이고 계정 값(uid)과는 잇지 않는다 (ANALYTICS-01).
 * 끄면 이후 어떤 사건도, 앱이 자동으로 재는 값(첫 실행·세션)도 나가지 않는다.
 */
interface AnalyticsTracker {
    /** 이용 통계를 보내는지. 설정 화면의 스위치가 보여 준다. */
    val enabled: StateFlow<Boolean>

    fun setEnabled(enabled: Boolean)

    /** 꺼져 있으면 아무 일도 하지 않는다. */
    fun log(event: AnalyticsEvent)
}
