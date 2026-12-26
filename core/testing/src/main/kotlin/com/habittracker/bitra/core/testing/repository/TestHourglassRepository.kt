package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.HourglassRepository
import com.habittracker.bitra.core.model.HourglassRun
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant

/** 메모리에만 남기는 모래시계. 뒤집으면 [now] 에 시작한 것으로 본다. */
class TestHourglassRepository(private val now: () -> Instant = { Instant.EPOCH }) : HourglassRepository {
    override val run = MutableStateFlow<HourglassRun?>(null)
    override val minutes = MutableStateFlow(HourglassRun.DEFAULT_MINUTES)
    override var askedForNotifications = false
        private set

    override fun turnOver(minutes: Int) {
        this.minutes.value = minutes
        run.value = HourglassRun(now(), minutes)
    }

    override fun clear() {
        run.value = null
    }

    override fun markAskedForNotifications() {
        askedForNotifications = true
    }
}
