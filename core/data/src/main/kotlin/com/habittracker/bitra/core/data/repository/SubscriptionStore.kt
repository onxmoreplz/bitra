package com.habittracker.bitra.core.data.repository

import android.app.Activity
import com.habittracker.bitra.core.domain.SubscriptionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * 구독 상품 조회·구매·복원 (2026-12-09). Play Billing 의 모양을 화면에 새지 않게 이 인터페이스로 가린다.
 * 구독자인지는 [isSubscribed] 로 알리고, 기능 제한은 [EntitlementRepository] 가 이걸 로그인 여부와 합쳐 판단한다.
 */
interface SubscriptionStore {
    /**
     * 서버가 Play 에서 확인한 구독 상태 (2026-12-10). 만료는 서버 시각 기준으로 판단하고 기기 시계는 쓰지 않는다.
     * 서버에 닿지 못하면 마지막으로 확인한 값을 단조 시계로 이어 판단한다 ([com.habittracker.bitra.core.domain.ServerClock]).
     */
    val status: StateFlow<SubscriptionStatus>

    /** 유효한 구독이 있는가: [status] 가 [SubscriptionStatus.Active] 일 때만 true. */
    val isSubscribed: StateFlow<Boolean>

    /**
     * 로그인한 계정에 구독이 없거나 끝났음을 **확인했는가**. 이미 만든 습관을 잠글 때만 쓴다.
     * 앱을 막 켰거나 오프라인이라 아직 모르면 false 다: 돈을 낸 사람을 잠그지 않으려는 것이다. 한 번 확인한 것은 기기에 남는다.
     */
    val isEnded: StateFlow<Boolean>

    /** 구매 창을 띄운 뒤의 결과(결제 완료·대기·취소·실패). 구매 창은 Play 가 별도 화면으로 띄우므로 결과가 따로 온다. */
    val purchaseEvents: Flow<PurchaseEvent>

    /** 앱 시작 때 한 번 부른다. 로그인한 동안 구매 내역을 확인한다. */
    fun start()

    suspend fun loadOffers(): OffersResult

    /** 구매 창을 띄운다. [accountId] 는 구매에 남기는 계정 표시(나중에 서버에서 검증할 때 쓴다). */
    suspend fun launchPurchase(activity: Activity, offerId: String, accountId: String): PurchaseLaunch

    /** 구매 내역을 다시 확인한다 ("구매 복원"). 확인하지 못해도 예외를 던지지 않고 [isSubscribed] 를 그대로 둔다. */
    suspend fun refresh(): Boolean
}

/** 구독의 한 가지 구성(월·연 같은 요금제). 가격 글자는 Play 가 기기 지역에 맞춰 준 것을 그대로 쓴다. */
data class SubscriptionOffer(
    val id: String,
    val formattedPrice: String,
    val period: BillingPeriod,
)

enum class BillingPeriod { MONTH, YEAR, OTHER }

sealed interface OffersResult {
    data class Loaded(val offers: List<SubscriptionOffer>) : OffersResult

    /** Play 에 연결하지 못했거나(오프라인, Play 스토어 없음) 상품이 아직 없다. */
    data object Unavailable : OffersResult
}

enum class PurchaseLaunch { STARTED, ALREADY_OWNED, FAILED }

enum class PurchaseEvent { PURCHASED, PENDING, CANCELED, FAILED }
