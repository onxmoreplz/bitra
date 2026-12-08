package com.habittracker.bitra.core.data.repository

/**
 * 앱을 연 시간 수: 앱을 연 시각을 1시간 단위로 묶어, 서로 다른 시간대에 연 횟수를 센다 (같은 시간에 여러 번 열어도 1).
 * 기기에만 남기며 동기화하지 않는다. 화면의 작은 장식(올리브나무)이 이 값으로 아주 조금씩 자란다.
 */
interface AppEntryRepository {
    /** 앱을 새로 열 때 부른다. 이미 센 시간대면 아무것도 하지 않는다. 값이 작아 메인 스레드에서 불러도 된다. */
    fun recordEntry(nowMillis: Long = System.currentTimeMillis())

    /** 앱을 연 서로 다른 시간대의 수. */
    fun activeHours(): Int
}
