package com.habittracker.bitra.core.data.repository

import android.content.Context
import com.habittracker.bitra.core.data.R
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayRegion
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** 달력에 보일 공휴일과 어느 나라 기준인지. 자료는 앱에 들어 있어 네트워크를 쓰지 않는다 (2026-12-22). */
interface HolidayRepository {
    fun observe(): Flow<HolidayCalendar>

    fun choose(region: HolidayRegion)
}

data class HolidayCalendar(val region: HolidayRegion = HolidayRegion.NONE, val holidays: List<Holiday> = emptyList())

/** 고른 나라는 이 기기에만 둔다. 고르기 전에는 기기 지역을 따른다. */
@Singleton
internal class BundledHolidayRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : HolidayRepository {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    private val chosen = MutableStateFlow(preferences.getString(KEY_REGION, null))

    override fun observe(): Flow<HolidayCalendar> = chosen.map { stored ->
        val region = HolidayRegion.entries.firstOrNull { it.name == stored }
            ?: HolidayRegion.ofCountry(Locale.getDefault().country)
        HolidayCalendar(region, read(region))
    }.flowOn(Dispatchers.IO)

    override fun choose(region: HolidayRegion) {
        preferences.edit().putString(KEY_REGION, region.name).apply()
        chosen.value = region.name
    }

    private fun read(region: HolidayRegion): List<Holiday> =
        if (region == HolidayRegion.NONE) {
            emptyList()
        } else {
            context.resources.openRawResource(R.raw.holidays).bufferedReader().useLines { lines ->
                lines.mapNotNull { Holiday.parse(it, region) }.toList()
            }
        }

    private companion object {
        const val FILE = "bitra_calendar"
        const val KEY_REGION = "holiday_region"
    }
}
