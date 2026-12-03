package com.habittracker.bitra.core.testing.repository

import com.habittracker.bitra.core.data.repository.OnboardingRepository

/** 메모리에만 남기는 온보딩 완료 표시. */
class TestOnboardingRepository(var completed: Boolean = false) : OnboardingRepository {
    override fun isCompleted(): Boolean = completed

    override suspend fun markCompleted() {
        completed = true
    }
}
