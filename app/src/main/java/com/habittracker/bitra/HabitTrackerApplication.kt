package com.habittracker.bitra

import android.app.Application
import com.habittracker.bitra.core.data.repository.SubscriptionStore
import com.habittracker.bitra.core.data.sync.SyncManager
import com.habittracker.bitra.core.data.time.TrustedClockSync
import com.habittracker.bitra.feature.reminder.DiaryReminderCoordinator
import com.habittracker.bitra.feature.reminder.ReminderCoordinator
import com.habittracker.bitra.feature.reminder.ScheduleReminderCoordinator
import com.habittracker.bitra.feature.widget.WidgetRefresher
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class HabitTrackerApplication : Application() {

    @Inject
    lateinit var syncManager: SyncManager

    @Inject
    lateinit var trustedClockSync: TrustedClockSync

    @Inject
    lateinit var subscriptionStore: SubscriptionStore

    @Inject
    lateinit var widgetRefresher: WidgetRefresher

    @Inject
    lateinit var reminderCoordinator: ReminderCoordinator

    @Inject
    lateinit var scheduleReminderCoordinator: ScheduleReminderCoordinator

    @Inject
    lateinit var diaryReminderCoordinator: DiaryReminderCoordinator

    override fun onCreate() {
        super.onCreate()
        // 서버 시각을 받아 시계의 기준으로 삼는다 (기기 날짜를 바꿔도 하루 한도·일기 날짜가 안 속도록)
        trustedClockSync.start()
        // 로그인한 동안 기기 기록과 서버 백업을 맞춘다 (비로그인이면 아무것도 하지 않는다)
        syncManager.start()
        // 로그인한 동안 Play 구매 내역을 확인해 구독 권한을 맞춘다
        subscriptionStore.start()
        // 기록이 바뀌면 홈 화면 위젯을 다시 그린다
        widgetRefresher.start()
        // 습관·알림 설정이 바뀌면 알림 예약을 맞춘다
        reminderCoordinator.start()
        // 달력 일정이 바뀌면 다음 일정 알림을 예약한다
        scheduleReminderCoordinator.start()
        // 저녁 일기 알림 설정이 바뀌면 다음 알림을 예약한다
        diaryReminderCoordinator.start()
    }
}
