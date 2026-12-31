package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.BirthdayRepository
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.MonthDay

/** 메모리에만 남기는 생일. */
class TestBirthdayRepository : BirthdayRepository {
    override val birthday = MutableStateFlow<MonthDay?>(null)

    override fun set(birthday: MonthDay?) {
        this.birthday.value = birthday
    }
}
