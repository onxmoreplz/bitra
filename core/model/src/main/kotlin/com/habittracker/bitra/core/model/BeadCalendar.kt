package com.habittracker.bitra.core.model

import java.time.LocalDate
import java.time.ZoneId

/**
 * 날짜별로 담은 구슬 수 (연간 기록판). 되돌린 구슬은 세지 않는다.
 * 날짜는 [zone] 기준 지역 날짜다: 서울에서 밤 0시 30분에 담은 구슬은 UTC로는 전날이어도 그날로 센다.
 */
fun beadCountsByDay(drops: List<BeadDrop>, zone: ZoneId): Map<LocalDate, Int> =
    drops.filter { it.isActive }
        .groupingBy { it.droppedAt.atZone(zone).toLocalDate() }
        .eachCount()
