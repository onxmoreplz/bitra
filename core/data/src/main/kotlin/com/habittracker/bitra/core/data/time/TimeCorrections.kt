package com.habittracker.bitra.core.data.time

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 서버 시각이 도착해 시계가 눈에 띄게 바로잡혔거나, 날이 바뀐([DayTurn]) 횟수.
 * 기기 시계로 "오늘"을 계산해 둔 화면·알림이 이 값을 보고 다시 계산한다 ([TimeSource.recheck]).
 */
@Singleton
class TimeCorrections @Inject constructor() {
    private val mutableCount = MutableStateFlow(0)
    val count: StateFlow<Int> = mutableCount.asStateFlow()

    fun corrected() = mutableCount.update { it + 1 }
}
