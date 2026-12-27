package com.habittracker.bitra.core.data.time

import com.habittracker.bitra.core.model.DayPart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** 지금의 시간대. 시간대 배경을 껐으면([daylight] 가 거짓) null 이라 화면은 늘 낮의 빛이다. */
fun TimeSource.dayPart(daylight: Boolean): DayPart? =
    if (daylight) DayPart.at(now().atZone(zone()).toLocalTime()) else null

/** 시간대가 바뀌거나([DayTurn] 이 시계를 다시 읽게 한다) 설정을 켜고 끌 때마다 새 시간대를 흘린다. */
fun TimeSource.dayParts(daylight: Flow<Boolean>): Flow<DayPart?> =
    recheck(daylight).map(::dayPart).distinctUntilChanged()
