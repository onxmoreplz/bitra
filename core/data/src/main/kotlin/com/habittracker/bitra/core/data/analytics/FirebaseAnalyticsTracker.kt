package com.habittracker.bitra.core.data.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.habittracker.bitra.core.domain.AnalyticsEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Firebase Analytics 로 보낸다. 켜짐 여부는 기기에만 남기고(기본 켬), 만들어질 때 SDK 의 수집 스위치에도 같은 값을 건다.
 * 로그인 계정과 잇지 않으려고 `setUserId` 는 부르지 않는다.
 */
@Singleton
internal class FirebaseAnalyticsTracker @Inject constructor(
    @ApplicationContext context: Context,
    private val analytics: FirebaseAnalytics,
) : AnalyticsTracker {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val state = MutableStateFlow(preferences.getBoolean(KEY_ENABLED, true))

    override val enabled: StateFlow<Boolean> = state.asStateFlow()

    init {
        analytics.setAnalyticsCollectionEnabled(state.value)
    }

    override fun setEnabled(enabled: Boolean) {
        state.value = enabled
        preferences.edit().putBoolean(KEY_ENABLED, enabled).apply()
        analytics.setAnalyticsCollectionEnabled(enabled)
    }

    override fun log(event: AnalyticsEvent) {
        if (!state.value) return
        val bundle = Bundle()
        event.params.forEach { (key, value) -> bundle.putLong(key, value) }
        analytics.logEvent(event.name, bundle)
    }

    private companion object {
        const val FILE = "bitra_app"
        const val KEY_ENABLED = "analytics_enabled"
    }
}
