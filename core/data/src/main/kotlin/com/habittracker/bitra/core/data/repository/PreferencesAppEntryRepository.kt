package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.domain.ActiveHours
import com.habittracker.bitra.core.domain.OliveGrowth
import com.habittracker.bitra.core.model.DiaryHalf
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** SharedPreferences 에 시간 수와 마지막으로 센 시간대를 남긴다. 앱을 지우면 함께 지워진다. */
internal class PreferencesAppEntryRepository @Inject constructor(
    @ApplicationContext context: Context,
) : AppEntryRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** 임시, debug 빌드 전용 ([trialOliveStage]). 있으면 방금 이 단계로 자란 것으로 보인다. 진짜 기록은 건드리지 않는다. */
    private val trialStage: Int? = context.trialOliveStage()

    override fun recordEntry(nowMillis: Long) {
        val last = if (preferences.contains(KEY_LAST_HOUR)) preferences.getLong(KEY_LAST_HOUR, 0L) else null
        if (!ActiveHours.isNewHour(last, nowMillis)) return
        preferences.edit()
            .putInt(KEY_HOURS, countedHours() + 1)
            .putLong(KEY_LAST_HOUR, ActiveHours.hourOf(nowMillis))
            .apply()
    }

    override fun activeHours(): Int = trialStage?.let(OliveGrowth::hoursAt) ?: countedHours()

    private fun countedHours(): Int = preferences.getInt(KEY_HOURS, 0)

    override fun seenGrowthStage(): Int? =
        trialStage?.let { it - 1 } ?: countedSeenStage()

    private fun countedSeenStage(): Int? =
        if (preferences.contains(KEY_SEEN_STAGE)) preferences.getInt(KEY_SEEN_STAGE, 0) else null

    override fun markGrowthStageSeen(stage: Int) {
        if (trialStage != null) return
        preferences.edit().putInt(KEY_SEEN_STAGE, stage).apply()
    }

    override fun seenBook(): DiaryHalf? =
        if (preferences.contains(KEY_SEEN_BOOK)) DiaryHalf.fromKey(preferences.getInt(KEY_SEEN_BOOK, 0)) else null

    override fun markBookSeen(book: DiaryHalf) {
        preferences.edit().putInt(KEY_SEEN_BOOK, book.key).apply()
    }

    private companion object {
        const val FILE = "bitra_app"
        const val KEY_HOURS = "app_active_hours"
        const val KEY_LAST_HOUR = "app_last_hour"
        const val KEY_SEEN_BOOK = "app_seen_book_half"
        const val KEY_SEEN_STAGE = "app_seen_growth_stage"
    }
}
