package com.habittracker.bitra.core.model

import java.time.Instant

/**
 * 구슬 한 알을 담은 기록 (ARCH-05). 개수를 숫자 하나로 저장하지 않고 한 알마다 한 줄씩 쌓는다.
 *
 * 숫자 하나로 저장하면 두 기기에서 각각 담은 뒤 병합할 때 한쪽 값이 다른 쪽을 덮어쓴다.
 * 한 알씩 쌓으면 병합은 합집합이 되고, 되돌리기는 [deletedAt]을 찍는 것으로 끝난다.
 *
 * [restingPosition]은 물리 시뮬레이션이 멈춘 뒤에야 알 수 있어서, 담는 순간에는 null이고
 * 정지 후 위치를 채우면서 [updatedAt]을 갱신한다.
 *
 * [note]는 담은 뒤 남기는 한 줄 메모다 (2026-12-07). 쓰거나 고치면 [updatedAt]이 바뀌어 다른 기기로 간다.
 *
 * 함께 채우는 병의 구슬은 [ownerUid] 로 누가 담았는지 안다 (개인 병은 null).
 * [receivedAt] 은 이 기기에 들어온 시각으로, 서버로 보내지 않는다. 상대가 오프라인에서 담은 구슬은 담은 시각이
 * 내 구슬보다 이를 수 있는데, 담은 시각 순서로 끼워 넣으면 이미 쌓인 무더기의 순서가 흐트러진다.
 * 그래서 병 안의 순서는 도착 순서([JAR_ORDER])로 정하고, 날짜별 기록과 하루 한도는 [droppedAt] 으로 센다.
 */
data class BeadDrop(
    val id: String,
    val habitId: String,
    val droppedAt: Instant,
    val restingPosition: BeadPosition? = null,
    val updatedAt: Instant = droppedAt,
    val deletedAt: Instant? = null,
    val note: String? = null,
    val ownerUid: String? = null,
    val receivedAt: Instant? = null,
) : Syncable {
    override val syncId: String get() = id
    override val syncUpdatedAt: Instant get() = updatedAt
    val isActive: Boolean get() = deletedAt == null

    fun settledAt(position: BeadPosition, now: Instant): BeadDrop =
        copy(restingPosition = position, updatedAt = now)

    /** 메모를 바꾼 사본. 앞뒤 공백을 지우고 [NOTE_MAX_LENGTH]자로 자른다. 비우면 메모가 없어진다. */
    fun withNote(text: String?, now: Instant): BeadDrop = copy(note = normalizeNote(text), updatedAt = now)

    companion object {
        const val NOTE_MAX_LENGTH = 60

        /** 병 안에 쌓이는 순서: 이 기기에 들어온 순서 (내가 담은 구슬은 담은 시각), 같으면 id. */
        val JAR_ORDER: Comparator<BeadDrop> = compareBy<BeadDrop> { it.receivedAt ?: it.droppedAt }.thenBy { it.id }

        /** 저장할 메모: 한 줄로 펴고, 앞뒤 공백을 지우고, 길이를 자른다. 남는 글자가 없으면 null. */
        fun normalizeNote(text: String?): String? =
            text?.let { clipNote(it.replace('\n', ' ').trim()).trim().ifEmpty { null } }

        /** 입력 중인 메모를 [NOTE_MAX_LENGTH]자로 자른다. 이모지처럼 두 칸을 쓰는 글자를 반만 남기지 않는다. */
        fun clipNote(text: String): String {
            if (text.length <= NOTE_MAX_LENGTH) return text
            val end = if (text[NOTE_MAX_LENGTH - 1].isHighSurrogate()) NOTE_MAX_LENGTH - 1 else NOTE_MAX_LENGTH
            return text.substring(0, end)
        }
    }
}

/** 병 바닥 중심을 원점으로 한 구슬 중심의 3D 좌표(미터). 재시뮬레이션 대신 이 값으로 병을 복원한다. */
data class BeadPosition(val x: Float, val y: Float, val z: Float)
