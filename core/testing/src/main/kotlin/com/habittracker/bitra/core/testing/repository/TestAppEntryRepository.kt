package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.AppEntryRepository

/** 메모리에만 세는 앱 진입 횟수. */
class TestAppEntryRepository(var count: Int = 0) : AppEntryRepository {
    override fun recordEntry() {
        count++
    }

    override fun entryCount(): Int = count
}
