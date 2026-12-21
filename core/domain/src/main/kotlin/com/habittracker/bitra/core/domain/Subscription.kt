package com.habittracker.bitra.core.domain

import java.time.Instant

/**
 * 서버가 Play 에서 확인해 준 구독 한 건 (2026-12-10). 시각은 모두 서버 기준이고, 기기 시계는 쓰지 않는다.
 * [serverNow] 는 확인한 순간의 서버 시각이라 [ServerClock] 의 기준점이 된다.
 */
data class VerifiedSubscription(
    val expiresAt: Instant,
    val autoRenewing: Boolean,
    val serverNow: Instant,
)

/** 설정 화면과 권한 판단이 함께 보는 구독 상태. */
sealed interface SubscriptionStatus {
    /** 구독이 없다. */
    data object NotSubscribed : SubscriptionStatus

    /** Play 에는 구독이 있는데 서버로 아직 확인하지 못했다 (오프라인 등). 확인될 때까지 권한을 주지 않는다. */
    data object Unverified : SubscriptionStatus

    /** 서버 시각으로 [expiresAt] 까지 유효하다. [autoRenewing] 이 false 면 취소해서 그날 끝난다. */
    data class Active(val expiresAt: Instant, val autoRenewing: Boolean) : SubscriptionStatus

    /** 서버 시각으로 [expiredAt] 에 끝났다. */
    data class Expired(val expiredAt: Instant) : SubscriptionStatus
}

/**
 * 마지막으로 서버 시각을 받은 순간을 기준점으로, 그 뒤 지난 시간을 기기의 **단조 시계**(부팅 후 경과 시간)로 더해 서버 시각을 추정한다.
 * 사용자가 기기 날짜·시각을 바꿔도 단조 시계는 변하지 않는다.
 * 기기를 다시 켜면 단조 시계가 0 으로 돌아가 지난 시간을 알 수 없으므로, 다음에 서버에서 확인할 때까지 시각을 기준점에 멈춰 둔다
 * (오프라인으로 계속 재부팅하면 만료를 미룰 수 있지만, 온라인이 되어 확인하는 순간 바로잡힌다).
 */
data class ServerClock(
    val anchor: Instant,
    val anchorElapsedMillis: Long,
    val anchorBootCount: Int,
) {
    /** 기준점을 받은 뒤 다시 부팅하지 않았다. 이때만 단조 시계로 지난 시간을 알 수 있다. */
    fun isSameBoot(elapsedMillis: Long, bootCount: Int): Boolean =
        bootCount == anchorBootCount && elapsedMillis >= anchorElapsedMillis

    fun now(elapsedMillis: Long, bootCount: Int): Instant =
        if (isSameBoot(elapsedMillis, bootCount)) anchor.plusMillis(elapsedMillis - anchorElapsedMillis) else anchor
}

object SubscriptionJudge {
    /** [subscription] 이 null 이면 구독 없음. [now] 는 [ServerClock] 이 알려 준 서버 시각. */
    fun judge(subscription: VerifiedSubscription?, now: Instant): SubscriptionStatus = when {
        subscription == null -> SubscriptionStatus.NotSubscribed
        now.isBefore(subscription.expiresAt) ->
            SubscriptionStatus.Active(subscription.expiresAt, subscription.autoRenewing)
        else -> SubscriptionStatus.Expired(subscription.expiresAt)
    }
}
