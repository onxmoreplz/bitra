package com.habittracker.bitra.feature.paywall

import com.habittracker.bitra.core.data.repository.BillingPeriod
import com.habittracker.bitra.core.data.repository.OffersResult
import com.habittracker.bitra.core.data.repository.PurchaseEvent
import com.habittracker.bitra.core.data.repository.PurchaseLaunch

/** 결제 화면의 상태 전이 (MVI-03). 순수 함수라 ViewModel 없이 테스트한다. */
internal object PaywallReducer {

    fun reduce(state: PaywallState, intent: PaywallIntent): PaywallState = when (intent) {
        is PaywallIntent.SelectOffer -> state.copy(selectedOfferId = intent.offerId)
        PaywallIntent.Subscribe, PaywallIntent.RestorePurchase -> state.copy(isWorking = true, notice = null)
        PaywallIntent.Retry -> state.copy(phase = PaywallPhase.LOADING, notice = null)
        PaywallIntent.ManageSubscription,
        PaywallIntent.Dismiss,
        PaywallIntent.OpenTerms,
        PaywallIntent.OpenPrivacyPolicy,
        -> state
    }

    /** 요금제 목록이 오면 이미 고른 것을 두고, 없으면 연 요금제를(없으면 첫 번째를) 고른다. */
    fun offersLoaded(state: PaywallState, result: OffersResult): PaywallState = when (result) {
        is OffersResult.Loaded -> if (result.offers.isEmpty()) {
            state.copy(phase = PaywallPhase.UNAVAILABLE, offers = emptyList(), selectedOfferId = null)
        } else {
            val keep = result.offers.firstOrNull { it.id == state.selectedOfferId }
            val first = result.offers.firstOrNull { it.period == BillingPeriod.YEAR } ?: result.offers.first()
            state.copy(phase = PaywallPhase.READY, offers = result.offers, selectedOfferId = (keep ?: first).id)
        }
        OffersResult.Unavailable ->
            state.copy(phase = PaywallPhase.UNAVAILABLE, offers = emptyList(), selectedOfferId = null)
    }

    /** 구매 창을 띄운 결과. 띄웠으면 결제 결과([purchaseEvent])가 올 때까지 진행 중으로 둔다. */
    fun purchaseLaunched(state: PaywallState, launch: PurchaseLaunch): PaywallState = when (launch) {
        PurchaseLaunch.STARTED -> state
        PurchaseLaunch.ALREADY_OWNED -> state.copy(isWorking = false)
        PurchaseLaunch.FAILED -> state.copy(isWorking = false, notice = PaywallNotice.FAILED)
    }

    fun purchaseEvent(state: PaywallState, event: PurchaseEvent): PaywallState = when (event) {
        PurchaseEvent.PURCHASED -> state.copy(isWorking = false, notice = null)
        PurchaseEvent.PENDING -> state.copy(isWorking = false, notice = PaywallNotice.PENDING)
        PurchaseEvent.CANCELED -> state.copy(isWorking = false)
        PurchaseEvent.FAILED -> state.copy(isWorking = false, notice = PaywallNotice.FAILED)
    }

    /** [confirmed]: 구독이 없다는 것을 Play·서버에서 확인했는가. */
    fun restored(state: PaywallState, subscribed: Boolean, confirmed: Boolean): PaywallState = state.copy(
        isWorking = false,
        notice = when {
            subscribed -> null
            confirmed -> PaywallNotice.NOTHING_TO_RESTORE
            else -> PaywallNotice.UNCONFIRMED
        },
    )

    fun subscriptionChanged(state: PaywallState, subscribed: Boolean): PaywallState =
        state.copy(isSubscribed = subscribed)
}
