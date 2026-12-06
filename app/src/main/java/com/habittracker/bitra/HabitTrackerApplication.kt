package com.habittracker.bitra

import android.app.Application
import com.habittracker.bitra.core.data.sync.SyncManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class HabitTrackerApplication : Application() {

    @Inject
    lateinit var syncManager: SyncManager

    override fun onCreate() {
        super.onCreate()
        // 로그인한 동안 기기 기록과 서버 백업을 맞춘다 (비로그인이면 아무것도 하지 않는다)
        syncManager.start()
    }
}
