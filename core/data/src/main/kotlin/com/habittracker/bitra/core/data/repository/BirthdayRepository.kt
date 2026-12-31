package com.habittracker.bitra.core.data.repository

import kotlinx.coroutines.flow.StateFlow
import java.time.MonthDay

/**
 * 생일 구슬을 받을 날 (2026-12-31). 태어난 해는 받지 않는다. 이 기기에만 두고 서버로 보내지 않으며,
 * 로그아웃·계정 삭제로 기기 기록을 지울 때 함께 지운다.
 */
interface BirthdayRepository {
    val birthday: StateFlow<MonthDay?>

    /** null 이면 지운다. */
    fun set(birthday: MonthDay?)
}
