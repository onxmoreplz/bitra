package com.habittracker.bitra.core.model

import java.time.Instant
import java.time.LocalDate

/**
 * 습관 하나 = 유리병 하나.
 *
 * id는 기기에서 만든 UUID라서, 비로그인 상태에서 만든 기록을 로그인 후 그대로 서버에 올릴 수 있다.
 * 삭제는 [deletedAt]만 남기는 소프트 삭제라서, 다른 기기와 병합할 때 지운 사실이 살아남는다.
 */
data class Habit(
    val id: String,
    val title: String,
    val subtitle: String?,
    val startDate: LocalDate,
    val beadStyle: BeadStyle,
    val createdAt: Instant,
    val updatedAt: Instant,
    val deletedAt: Instant? = null,
    val jarSize: JarSize = JarSize.LARGE,
    /** 하루에 담을 수 있는 최대 구슬 수. null이면 제한 없음. */
    val dailyLimit: Int? = null,
) : Syncable {
    override val syncId: String get() = id
    override val syncUpdatedAt: Instant get() = updatedAt
    val isActive: Boolean get() = deletedAt == null
}
