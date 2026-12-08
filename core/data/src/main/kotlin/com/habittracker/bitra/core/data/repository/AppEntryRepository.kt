package com.habittracker.bitra.core.data.repository

/** 앱을 연 횟수. 기기에만 남기며 동기화하지 않는다. 화면의 작은 장식(올리브나무)이 이 값으로 아주 조금씩 자란다. */
interface AppEntryRepository {
    /** 앱을 새로 열 때 한 번 센다. 값이 작아 메인 스레드에서 불러도 된다. */
    fun recordEntry()

    fun entryCount(): Int
}
