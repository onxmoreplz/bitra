package com.habittracker.bitra.feature.habitlist

import com.habittracker.bitra.core.data.repository.AppEntryRepository
import com.habittracker.bitra.core.data.repository.DiaryRepository
import com.habittracker.bitra.core.data.repository.HabitLocks
import com.habittracker.bitra.core.data.repository.HourglassRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import javax.inject.Inject

/** 병 기록 말고 메인 화면이 쓰는 것: 올리브나무(앱을 연 시간), 구독이 끝나 잠긴 습관, 선반의 다이어리, 시간대 배경 설정, 모래시계. ViewModel 생성자를 짧게 둔다. */
class HabitListServices @Inject constructor(
    val appEntry: AppEntryRepository,
    val locks: HabitLocks,
    val diary: DiaryRepository,
    val settings: SettingsRepository,
    val hourglass: HourglassRepository,
)
