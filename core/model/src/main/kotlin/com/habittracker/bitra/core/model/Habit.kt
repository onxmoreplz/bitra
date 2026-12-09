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
    /** 하루에 담을 수 있는 최대 구슬 수 ([DailyLimits.OPTIONS]). */
    val dailyLimit: Int = DailyLimits.FALLBACK,
    /**
     * 마지막으로 병을 봉인했을 때 담겨 있던 구슬 수. null이면 봉인한 적이 없다.
     * 총 구슬 수가 이 값과 같으면 꽉 찬 병은 이미 선반에 있고 새 빈 병이 보인다 (2026-12-07, 전에는 화면에서만 기억했다).
     */
    val sealedAtBeads: Int? = null,
    /**
     * 함께 채우는 병이면 서버의 병 id (`jars/{id}`), 개인 병이면 null (2026-12-07).
     * 함께 채우는 병은 새 병으로만 시작하므로 만든 뒤에는 바뀌지 않는다 (떠나면 개인 사본이 새 습관으로 생긴다).
     */
    val sharedJarId: String? = null,
    /**
     * 함께 채우는 병을 만든 사람의 uid (소유자, 2026-12-09). 개인 병은 null.
     * 무료 회원의 "직접 만든 것 1개 / 참여한 병 1개" 한도를 세는 기준이다. 병을 만들 때 정해지고 바뀌지 않는다.
     */
    val sharedOwnerUid: String? = null,
) : Syncable {
    override val syncId: String get() = id
    override val syncUpdatedAt: Instant get() = updatedAt
    val isActive: Boolean get() = deletedAt == null
    val isShared: Boolean get() = sharedJarId != null
}
