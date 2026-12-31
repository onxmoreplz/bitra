package com.habittracker.bitra.core.data.sync

import com.habittracker.bitra.core.data.repository.BirthdayRepository
import com.habittracker.bitra.core.data.repository.DiaryGoalRepository
import com.habittracker.bitra.core.data.repository.ReminderRepository
import javax.inject.Inject

/** DB 밖(SharedPreferences)에 둔, 사람마다 다른 값들. 기기 기록을 지울 때 함께 지운다. */
internal class PersonalSettings @Inject constructor(
    private val reminders: ReminderRepository,
    private val diaryGoals: DiaryGoalRepository,
    private val birthday: BirthdayRepository,
) {
    fun clear() {
        reminders.clear()
        diaryGoals.clear()
        birthday.set(null)
    }
}
