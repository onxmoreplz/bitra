package com.habittracker.bitra.core.data.repository

/** 첫 실행 안내(온보딩)를 끝냈는지. 기기에만 남기며 동기화하지 않는다. */
interface OnboardingRepository {
    /** 앱 시작 화면을 고를 때 한 번 읽는다. 값이 작아 메인 스레드에서 읽어도 된다. */
    fun isCompleted(): Boolean

    suspend fun markCompleted()
}
