package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.AppEntryRepository
import com.habittracker.bitra.core.domain.ActiveHours
import com.habittracker.bitra.core.model.DiaryHalf

/** 메모리에만 세는 앱 진입 시간 수. */
class TestAppEntryRepository(var hours: Int = 0, var seenStage: Int? = null) : AppEntryRepository {
    private var lastHour: Long? = null

    override fun recordEntry(nowMillis: Long) {
        if (!ActiveHours.isNewHour(lastHour, nowMillis)) return
        lastHour = ActiveHours.hourOf(nowMillis)
        hours++
    }

    override fun activeHours(): Int = hours

    override fun seenGrowthStage(): Int? = seenStage

    override fun markGrowthStageSeen(stage: Int) {
        seenStage = stage
    }

    var seenBook: DiaryHalf? = null

    override fun seenBook(): DiaryHalf? = seenBook

    override fun markBookSeen(book: DiaryHalf) {
        seenBook = book
    }
}
