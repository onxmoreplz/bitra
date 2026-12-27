package com.habittracker.bitra.feature.habitdetail

import com.habittracker.bitra.core.data.notice.AppNotices
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.HabitLocks
import com.habittracker.bitra.core.data.repository.ReminderRepository
import com.habittracker.bitra.core.data.repository.SettingsRepository
import com.habittracker.bitra.core.data.repository.SharedJarRepository
import javax.inject.Inject

/**
 * 상세 화면이 병 기록 말고 함께 쓰는 것들: 기기 설정, 알림, 함께 채우는 병, 로그인 계정, 구독이 끝나 잠긴 습관.
 * ViewModel 생성자를 짧게 두려고 묶었다 (기록 저장소는 따로 받는다).
 */
class HabitDetailServices @Inject constructor(
    val settings: SettingsRepository,
    val reminders: ReminderRepository,
    val sharedJars: SharedJarRepository,
    val account: AccountRepository,
    val locks: HabitLocks,
    val notices: AppNotices,
)
