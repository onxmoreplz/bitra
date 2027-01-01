package com.habittracker.bitra.navigation

import androidx.lifecycle.ViewModel
import com.habittracker.bitra.core.data.analytics.AnalyticsTracker
import com.habittracker.bitra.core.domain.AnalyticsEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** 본 화면을 이용 통계로 보낸다. 액티비티가 다시 만들어져도 남아, 같은 화면을 두 번 세지 않는다. */
@HiltViewModel
class ScreenViewModel @Inject constructor(private val analytics: AnalyticsTracker) : ViewModel() {
    private var shownEntry: String? = null

    fun onScreenShow(entryId: String, route: String?) {
        val screen = screenOf(route) ?: return
        if (entryId == shownEntry) return
        shownEntry = entryId
        analytics.log(AnalyticsEvent.ScreenViewed(screen))
    }
}
