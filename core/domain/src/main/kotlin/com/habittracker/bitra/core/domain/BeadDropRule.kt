package com.habittracker.bitra.core.domain

import com.habittracker.bitra.core.model.BeadDrop
import com.habittracker.bitra.core.model.JarProgress
import java.time.LocalDate
import java.time.ZoneId

/**
 * 지금 구슬을 담을 수 있는가. 상세 화면과 홈 화면 위젯이 같은 규칙을 쓴다 (ARCH-04: 두 곳에서 쓰게 되어 도메인으로 옮김).
 *
 * - 병이 막 찼는데 아직 봉인하지 않았으면 담지 않는다. 봉인은 앱의 상세 화면에서만 한다.
 * - 하루 최대 구슬 수에 닿았으면 그날은 담지 않는다. 되돌리면 다시 풀린다.
 *   함께 채우는 병은 사람마다 따로 센다 ("하루 1알" 습관을 둘이 하면 하루 2알이 맞다, 2026-12-07).
 */
object BeadDropRule {

    /**
     * [zone] 기준 [today] 에 담은 활성 구슬 수. [ownerUid] 를 주면 그 사람이 담은 것만 센다 (함께 채우는 병).
     * 개인 병의 구슬은 주인이 없으므로(null) 개인 병에서는 [ownerUid] 를 주지 않는다.
     */
    fun countOn(drops: List<BeadDrop>, today: LocalDate, zone: ZoneId, ownerUid: String? = null): Int =
        drops.count {
            it.isActive && it.droppedAt.atZone(zone).toLocalDate() == today &&
                (ownerUid == null || it.ownerUid == ownerUid)
        }

    /**
     * 막는 이유. 담을 수 있으면 null.
     * [fullAcknowledged] 는 꽉 찬 병을 이미 봉인했는지다 ([com.habittracker.bitra.core.model.JarProgress.isSealed]).
     */
    fun blockReason(
        totalBeads: Int,
        todayBeads: Int,
        capacity: Int,
        dailyLimit: Int,
        fullAcknowledged: Boolean = false,
    ): DropBlock? = when {
        JarProgress(totalBeads, capacity).isJarJustFilled && !fullAcknowledged -> DropBlock.JAR_FULL
        todayBeads >= dailyLimit -> DropBlock.DAILY_LIMIT
        else -> null
    }
}

enum class DropBlock {
    /** 병이 찼다. 앱에서 봉인해야 다음 병에 담을 수 있다. */
    JAR_FULL,

    /** 오늘 담을 수 있는 만큼 다 담았다. */
    DAILY_LIMIT,

    /** 구독이 끝나 한도를 넘는 습관이다. 다시 구독해야 담을 수 있다 ([HabitLimitPolicy.lockedHabits]). */
    LOCKED,
}
