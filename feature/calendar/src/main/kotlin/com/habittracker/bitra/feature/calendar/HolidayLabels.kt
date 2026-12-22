package com.habittracker.bitra.feature.calendar

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.model.Holiday
import com.habittracker.bitra.core.model.HolidayName
import com.habittracker.bitra.core.model.HolidayRegion
import com.habittracker.bitra.core.model.HolidayType

/** 공휴일 이름. 대체공휴일은 "설날 대체공휴일". */
@Composable
internal fun holidayLabel(holiday: Holiday): String {
    val name = stringResource(HolidayLabels.getValue(holiday.name))
    return if (holiday.type == HolidayType.SUBSTITUTE) stringResource(R.string.calendar_substitute, name) else name
}

@get:StringRes
internal val HolidayRegion.label: Int
    get() = when (this) {
        HolidayRegion.KR -> R.string.calendar_region_kr
        HolidayRegion.US -> R.string.calendar_region_us
        HolidayRegion.NONE -> R.string.calendar_region_none
    }

internal val HolidayLabels: Map<HolidayName, Int> = mapOf(
    HolidayName.NEW_YEAR to R.string.holiday_new_year,
    HolidayName.SEOLLAL to R.string.holiday_seollal,
    HolidayName.SEOLLAL_BREAK to R.string.holiday_seollal_break,
    HolidayName.INDEPENDENCE_MOVEMENT to R.string.holiday_independence_movement,
    HolidayName.LABOR to R.string.holiday_labor,
    HolidayName.CHILDREN to R.string.holiday_children,
    HolidayName.BUDDHA to R.string.holiday_buddha,
    HolidayName.MEMORIAL to R.string.holiday_memorial,
    HolidayName.CONSTITUTION to R.string.holiday_constitution,
    HolidayName.LIBERATION to R.string.holiday_liberation,
    HolidayName.CHUSEOK to R.string.holiday_chuseok,
    HolidayName.CHUSEOK_BREAK to R.string.holiday_chuseok_break,
    HolidayName.FOUNDATION to R.string.holiday_foundation,
    HolidayName.HANGEUL to R.string.holiday_hangeul,
    HolidayName.CHRISTMAS to R.string.holiday_christmas,
    HolidayName.ELECTION to R.string.holiday_election,
    HolidayName.TEMPORARY to R.string.holiday_temporary,
    HolidayName.MARTIN_LUTHER_KING to R.string.holiday_martin_luther_king,
    HolidayName.PRESIDENTS to R.string.holiday_presidents,
    HolidayName.JUNETEENTH to R.string.holiday_juneteenth,
    HolidayName.INDEPENDENCE to R.string.holiday_independence,
    HolidayName.COLUMBUS to R.string.holiday_columbus,
    HolidayName.VETERANS to R.string.holiday_veterans,
    HolidayName.THANKSGIVING to R.string.holiday_thanksgiving,
    HolidayName.VALENTINE to R.string.holiday_valentine,
    HolidayName.WHITE_DAY to R.string.holiday_white_day,
)
