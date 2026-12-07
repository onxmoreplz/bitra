package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.BeadDrop
import java.time.Instant

/** 구슬 담기·되돌리기 규칙. 하루 횟수 제한은 없다(제품 규칙). */
object BeadActions {

    /** 새 구슬. 함께 채우는 병이면 [ownerUid] 에 담은 사람을 남긴다. */
    fun drop(habitId: String, id: String, now: Instant, ownerUid: String? = null): BeadDrop =
        BeadDrop(id = id, habitId = habitId, droppedAt = now, ownerUid = ownerUid)

    /**
     * 마지막으로 담은 한 알을 되돌린다. 지우지 않고 deletedAt을 찍은 사본을 돌려준다.
     * 되돌릴 구슬이 없으면 null. 함께 채우는 병에서는 [ownerUid] 를 주어 자기 구슬만 되돌린다
     * (상대의 기록을 지울 수 없게).
     */
    fun undoLast(drops: List<BeadDrop>, habitId: String, now: Instant, ownerUid: String? = null): BeadDrop? =
        drops
            .filter { it.habitId == habitId && it.isActive && (ownerUid == null || it.ownerUid == ownerUid) }
            .maxWithOrNull(compareBy<BeadDrop> { it.droppedAt }.thenBy { it.id })
            ?.copy(deletedAt = now, updatedAt = now)
}
