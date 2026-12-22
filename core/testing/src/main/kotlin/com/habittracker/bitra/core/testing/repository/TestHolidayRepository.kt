package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.HolidayCalendar
import com.habittracker.bitra.core.data.repository.HolidayRepository
import com.habittracker.bitra.core.model.HolidayRegion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** 메모리에 담는 공휴일 저장소. */
class TestHolidayRepository(calendar: HolidayCalendar = HolidayCalendar(HolidayRegion.KR)) : HolidayRepository {
    val calendar = MutableStateFlow(calendar)

    override fun observe(): Flow<HolidayCalendar> = calendar

    override fun choose(region: HolidayRegion) = calendar.update { it.copy(region = region) }
}
