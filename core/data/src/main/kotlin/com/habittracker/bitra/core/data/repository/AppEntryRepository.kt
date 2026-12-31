package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.model.DiaryHalf

/**
 * 앱을 연 시간 수: 앱을 연 시각을 1시간 단위로 묶어, 서로 다른 시간대에 연 횟수를 센다 (같은 시간에 여러 번 열어도 1).
 * 기기에만 남기며 동기화하지 않는다. 화면의 작은 장식(올리브나무)이 이 값으로 아주 조금씩 자란다.
 */
interface AppEntryRepository {
    /** 앱을 새로 열 때 부른다. [nowMillis] 는 서버 시각 기준이다. 이미 센 시간대면 아무것도 하지 않는다. 값이 작아 메인 스레드에서 불러도 된다. */
    fun recordEntry(nowMillis: Long)

    /** 앱을 연 서로 다른 시간대의 수. */
    fun activeHours(): Int

    /**
     * 마지막으로 보여 준(또는 처음 본) 올리브 단계. 한 번도 없으면 null (처음 켠 사람·업데이트한 사람에게는 알리지 않는다).
     * 단계 계산은 화면의 몫이라 여기서는 숫자만 맡는다 (2026-12-17).
     */
    fun seenGrowthStage(): Int?

    fun markGrowthStageSeen(stage: Int)

    /** 새 다이어리로 바뀌었다는 안내를 마지막으로 읽은 권. 한 번도 없으면 null (2026-12-25, 2026-12-31 부터 반기마다). */
    fun seenBook(): DiaryHalf?

    fun markBookSeen(book: DiaryHalf)
}
