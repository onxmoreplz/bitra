package com.habittracker.bitra.core.data.repository

import com.habittracker.bitra.core.domain.VerifiedSubscription

/**
 * 구매 토큰을 서버(Cloud Functions)에 보내 Play 에서 구독이 유효한지 확인한다 (2026-12-10).
 * 만료 시각과 "지금" 은 서버가 알려 주므로 기기 시계를 속여도 결과가 바뀌지 않는다.
 */
interface SubscriptionVerifier {
    suspend fun verify(purchaseToken: String): VerifyResult
}

sealed interface VerifyResult {
    /** 서버가 확인했다. 이미 끝난 구독이면 [VerifiedSubscription.expiresAt] 이 서버 시각보다 이르다. */
    data class Verified(val subscription: VerifiedSubscription) : VerifyResult

    /** 서버가 이 구매를 이 계정의 유효한 구독으로 인정하지 않았다 (다른 계정의 토큰 등). */
    data object NotEntitled : VerifyResult

    /** 서버에 닿지 못했다 (오프라인, 서버 오류). 판단을 미룬다. */
    data object Unreachable : VerifyResult
}
