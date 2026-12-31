package com.habittracker.bitra

import android.app.Application
import com.habittracker.bitra.core.data.repository.BirthdayRepository
import com.habittracker.bitra.core.data.repository.SubscriptionStore
import com.habittracker.bitra.core.data.sync.SyncManager
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.data.time.TrustedClockSync
import com.habittracker.bitra.core.designsystem.theme.FontLanguage
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.feature.reminder.DiaryReminderCoordinator
import com.habittracker.bitra.feature.reminder.ReminderCoordinator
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
    lateinit var timeSource: TimeSource

    @Inject
    lateinit var birthdayRepository: BirthdayRepository

    @Inject
    lateinit var subscriptionStore: SubscriptionStore

    @Inject
    lateinit var widgetRefresher: WidgetRefresher

    @Inject
    lateinit var reminderCoordinator: ReminderCoordinator

    @Inject
    lateinit var diaryReminderCoordinator: DiaryReminderCoordinator

    override fun onCreate() {
        super.onCreate()
        // 켜 둔 채 휴대폰 언어를 바꾸면 글꼴을 다시 읽어야 하는지 가린다 (MainActivity)
        FontLanguage.atStart = FontLanguage.of(resources.configuration.locales[0])
        // 병 속 구슬의 모양은 생일도 알아야 정해진다. 화면과 위젯이 병을 그리기 전에 채운다
        EventBeads.birthday = birthdayRepository.birthday.value
        startTrialEventDay(timeSource)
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
        // 저녁 일기 알림 설정이 바뀌면 다음 알림을 예약한다
        diaryReminderCoordinator.start()
    }
}
