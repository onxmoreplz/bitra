package com.habittracker.bitra.feature.paywall

import com.habittracker.bitra.core.data.repository.SubscriptionOffer

/** 결제 화면(시트). 습관·함께 채우는 병 한도에 닿았을 때 열린다. */
data class PaywallState(
    val phase: PaywallPhase = PaywallPhase.LOADING,
    val offers: List<SubscriptionOffer> = emptyList(),
    val selectedOfferId: String? = null,
    /** 이미 구독 중이다. 구매 대신 "구독 관리"를 보여 준다. */
    val isSubscribed: Boolean = false,
    /** 구매 창이 열려 있거나 구매 내역을 확인하는 중이다. */
    val isWorking: Boolean = false,
    val notice: PaywallNotice? = null,
)

enum class PaywallPhase { LOADING, READY, UNAVAILABLE }

enum class PaywallNotice {
    /** 결제가 아직 끝나지 않았다 (편의점 결제 등). 끝나면 권한이 켜진다. */
    PENDING,

    /** 구매 창을 열지 못했거나 결제에 실패했다. */
    FAILED,

    /** 구매 복원을 눌렀지만 이 Google 계정에 구독이 없다. */
    NOTHING_TO_RESTORE,

    /** 구매 복원을 눌렀지만 Play 나 서버에 닿지 못해 구독이 있는지 모른다. 없다고 말하면 돈을 낸 사람이 놀란다. */
    UNCONFIRMED,
}

sealed interface PaywallIntent {
    data class SelectOffer(val offerId: String) : PaywallIntent

    data object Subscribe : PaywallIntent

    data object RestorePurchase : PaywallIntent

    /** 상품을 불러오지 못했을 때 다시 불러온다. */
    data object Retry : PaywallIntent

    data object ManageSubscription : PaywallIntent

    data object Dismiss : PaywallIntent

    data object OpenTerms : PaywallIntent

    data object OpenPrivacyPolicy : PaywallIntent
}

sealed interface PaywallSideEffect {
    /** 구매 창은 Activity 가 필요해 화면(Route)이 띄운다. */
    data class LaunchPurchase(val offerId: String, val accountId: String) : PaywallSideEffect

    /** 구독은 로그인한 뒤에만 살 수 있다. */
    data object RequireSignIn : PaywallSideEffect

    data object Close : PaywallSideEffect

    data class OpenLink(val url: String) : PaywallSideEffect
}
