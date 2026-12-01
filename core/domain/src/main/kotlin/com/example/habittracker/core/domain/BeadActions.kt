package com.example.habittracker.core.domain

import com.example.habittracker.core.model.BeadDrop
import java.time.Instant

/** 구슬 담기·되돌리기 규칙. 하루 횟수 제한은 없다(제품 규칙). */
object BeadActions {

    fun drop(habitId: String, id: String, now: Instant): BeadDrop =
        BeadDrop(id = id, habitId = habitId, droppedAt = now)

    /**
     * 마지막으로 담은 한 알을 되돌린다. 지우지 않고 deletedAt을 찍은 사본을 돌려준다.
     * 되돌릴 구슬이 없으면 null.
     */
    fun undoLast(drops: List<BeadDrop>, habitId: String, now: Instant): BeadDrop? =
        drops
            .filter { it.habitId == habitId && it.isActive }
            .maxWithOrNull(compareBy<BeadDrop> { it.droppedAt }.thenBy { it.id })
            ?.copy(deletedAt = now, updatedAt = now)
}
