package com.habittracker.bitra.core.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** SharedPreferences 한 칸에 정수 하나. 앱을 지우면 함께 지워진다. */
internal class PreferencesAppEntryRepository @Inject constructor(
    @ApplicationContext context: Context,
) : AppEntryRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    override fun recordEntry() {
        preferences.edit().putInt(KEY_COUNT, entryCount() + 1).apply()
    }

    override fun entryCount(): Int = preferences.getInt(KEY_COUNT, 0)

    private companion object {
        const val FILE = "bitra_app"
        const val KEY_COUNT = "app_entry_count"
    }
}
