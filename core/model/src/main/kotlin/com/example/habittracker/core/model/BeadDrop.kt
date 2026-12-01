package com.example.habittracker.core.model

import java.time.Instant

/**
 * 구슬 한 알을 담은 기록 (ARCH-05). 개수를 숫자 하나로 저장하지 않고 한 알마다 한 줄씩 쌓는다.
 *
 * 숫자 하나로 저장하면 두 기기에서 각각 담은 뒤 병합할 때 한쪽 값이 다른 쪽을 덮어쓴다.
 * 한 알씩 쌓으면 병합은 합집합이 되고, 되돌리기는 [deletedAt]을 찍는 것으로 끝난다.
 *
 * [restingPosition]은 물리 시뮬레이션이 멈춘 뒤에야 알 수 있어서, 담는 순간에는 null이고
 * 정지 후 위치를 채우면서 [updatedAt]을 갱신한다.
 */
data class BeadDrop(
    val id: String,
    val habitId: String,
    val droppedAt: Instant,
    val restingPosition: BeadPosition? = null,
    val updatedAt: Instant = droppedAt,
    val deletedAt: Instant? = null,
) : Syncable {
    override val syncId: String get() = id
    override val syncUpdatedAt: Instant get() = updatedAt
    val isActive: Boolean get() = deletedAt == null

    fun settledAt(position: BeadPosition, now: Instant): BeadDrop =
        copy(restingPosition = position, updatedAt = now)
}

/** 병 바닥 중심을 원점으로 한 구슬 중심의 3D 좌표(미터). 재시뮬레이션 대신 이 값으로 병을 복원한다. */
data class BeadPosition(val x: Float, val y: Float, val z: Float)
