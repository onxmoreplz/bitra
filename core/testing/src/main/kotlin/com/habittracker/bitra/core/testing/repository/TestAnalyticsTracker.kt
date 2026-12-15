package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.analytics.AnalyticsTracker
import com.habittracker.bitra.core.domain.AnalyticsEvent
import kotlinx.coroutines.flow.MutableStateFlow

/** 보낸 사건을 메모리에 모으는 이용 통계. 꺼져 있으면 모으지 않는다. */
class TestAnalyticsTracker(initial: Boolean = true) : AnalyticsTracker {
    override val enabled = MutableStateFlow(initial)
    val events = mutableListOf<AnalyticsEvent>()

    override fun setEnabled(enabled: Boolean) {
        this.enabled.value = enabled
    }

    override fun log(event: AnalyticsEvent) {
        if (enabled.value) events += event
    }
}
