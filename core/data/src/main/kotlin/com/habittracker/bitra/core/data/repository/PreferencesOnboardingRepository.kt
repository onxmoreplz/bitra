package com.habittracker.bitra.core.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * SharedPreferences 한 칸에 남긴다. 불린 값 하나라 DataStore를 새로 들이지 않았다.
 * 앱을 지우면 함께 지워지므로 재설치하면 온보딩을 다시 본다.
 */
internal class PreferencesOnboardingRepository @Inject constructor(
    @ApplicationContext context: Context,
) : OnboardingRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun isCompleted(): Boolean = preferences.getBoolean(KEY_COMPLETED, false)

    override suspend fun markCompleted() = withContext(Dispatchers.IO) {
        preferences.edit().putBoolean(KEY_COMPLETED, true).apply()
    }

    private companion object {
        const val FILE = "bitra_app"
        const val KEY_COMPLETED = "onboarding_completed"
    }
}
