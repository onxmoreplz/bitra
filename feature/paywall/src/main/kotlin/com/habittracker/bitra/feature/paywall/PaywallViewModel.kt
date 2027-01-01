package com.habittracker.bitra.feature.paywall

import android.app.Activity
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habittracker.bitra.core.data.analytics.AnalyticsTracker
import com.habittracker.bitra.core.data.network.NetworkStatus
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.BillingPeriod
import com.habittracker.bitra.core.data.repository.PurchaseEvent
import com.habittracker.bitra.core.data.repository.PurchaseLaunch
import com.habittracker.bitra.core.data.repository.SubscriptionStore
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.AnalyticsEvent
import com.habittracker.bitra.core.domain.PaywallSource
import com.habittracker.bitra.core.domain.Plan
import com.habittracker.bitra.core.domain.PurchaseOutcome
import com.habittracker.bitra.core.model.AppLinks
import com.habittracker.bitra.feature.paywall.navigation.SOURCE_ARG
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PaywallViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val store: SubscriptionStore,
    private val accountRepository: AccountRepository,
    private val analytics: AnalyticsTracker,
    private val network: NetworkStatus,
) : ViewModel() {

    private val mutableState = MutableStateFlow(PaywallState(isSubscribed = store.isSubscribed.value))
    val state: StateFlow<PaywallState> = mutableState.asStateFlow()

    private val effects = Channel<PaywallSideEffect>(Channel.BUFFERED)
    val sideEffect: Flow<PaywallSideEffect> = effects.receiveAsFlow()

    /** 구매 창을 연 요금제. 구매 결과가 따로 올 때 함께 센다. */
    private var purchasingPlan = Plan.OTHER

    init {
        val code = savedStateHandle.get<String>(SOURCE_ARG)
        val source = PaywallSource.entries.firstOrNull { it.code == code } ?: PaywallSource.UNKNOWN
        analytics.log(AnalyticsEvent.PaywallShown(source))
        viewModelScope.launch {
            store.isSubscribed.collect { subscribed ->
                mutableState.update { PaywallReducer.subscriptionChanged(it, subscribed) }
            }
        }
        viewModelScope.launch {
            store.purchaseEvents.collect { event ->
                analytics.log(AnalyticsEvent.PurchaseFinished(event.outcome(), purchasingPlan))
                mutableState.update { PaywallReducer.purchaseEvent(it, event) }
            }
        }
        loadOffers()
    }

    fun onIntent(intent: PaywallIntent) {
        when (intent) {
            PaywallIntent.Subscribe -> subscribe()
            PaywallIntent.RestorePurchase -> restore()
            PaywallIntent.Retry -> {
                mutableState.update { PaywallReducer.reduce(it, intent) }
                loadOffers()
            }
            PaywallIntent.Dismiss -> effects.trySend(PaywallSideEffect.Close)
            PaywallIntent.ManageSubscription ->
                effects.trySend(PaywallSideEffect.OpenLink(AppLinks.MANAGE_SUBSCRIPTIONS))
            PaywallIntent.OpenTerms -> effects.trySend(PaywallSideEffect.OpenLink(AppLinks.TERMS))
            PaywallIntent.OpenPrivacyPolicy -> effects.trySend(PaywallSideEffect.OpenLink(AppLinks.PRIVACY_POLICY))
            is PaywallIntent.SelectOffer -> mutableState.update { PaywallReducer.reduce(it, intent) }
        }
    }

    /** 화면(Route)이 구매 창을 띄울 때 부른다. Activity 는 이 호출 동안만 쓰고 들고 있지 않는다. */
    fun launchPurchase(activity: Activity, offerId: String, accountId: String) {
        purchasingPlan = planOf(offerId)
        viewModelScope.launch {
            val launch = store.launchPurchase(activity, offerId, accountId)
            analytics.log(
                when (launch) {
                    PurchaseLaunch.STARTED -> AnalyticsEvent.PurchaseStarted(purchasingPlan)
                    PurchaseLaunch.ALREADY_OWNED ->
                        AnalyticsEvent.PurchaseFinished(PurchaseOutcome.ALREADY_OWNED, purchasingPlan)
                    PurchaseLaunch.FAILED -> AnalyticsEvent.PurchaseFinished(PurchaseOutcome.FAILED, purchasingPlan)
                },
            )
            mutableState.update { PaywallReducer.purchaseLaunched(it, launch) }
        }
    }

    private fun subscribe() {
        val current = mutableState.value
        val offerId = current.selectedOfferId
        val account = accountRepository.account.value as? Account.SignedIn
        when {
            current.isWorking || offerId == null -> Unit
            account == null -> {
                analytics.log(AnalyticsEvent.PurchaseFinished(PurchaseOutcome.NEEDS_SIGN_IN, planOf(offerId)))
                effects.trySend(PaywallSideEffect.RequireSignIn)
            }
            else -> {
                mutableState.update { PaywallReducer.reduce(it, PaywallIntent.Subscribe) }
                effects.trySend(PaywallSideEffect.LaunchPurchase(offerId, account.uid))
            }
        }
    }

    private fun planOf(offerId: String): Plan =
        when (mutableState.value.offers.firstOrNull { it.id == offerId }?.period) {
            BillingPeriod.MONTH -> Plan.MONTH
            BillingPeriod.YEAR -> Plan.YEAR
            BillingPeriod.OTHER, null -> Plan.OTHER
        }

    private fun PurchaseEvent.outcome(): PurchaseOutcome = when (this) {
        PurchaseEvent.PURCHASED -> PurchaseOutcome.PURCHASED
        PurchaseEvent.PENDING -> PurchaseOutcome.PENDING
        PurchaseEvent.CANCELED -> PurchaseOutcome.CANCELED
        PurchaseEvent.FAILED -> PurchaseOutcome.FAILED
    }

    private fun restore() {
        if (mutableState.value.isWorking) return
        mutableState.update { PaywallReducer.reduce(it, PaywallIntent.RestorePurchase) }
        viewModelScope.launch {
            val subscribed = store.refresh()
            // isEnded 는 전에 확인한 값이 남아 있을 수 있어, 지금 오프라인이면 확인했다고 보지 않는다
            val confirmed = store.isEnded.value && !network.offline.first()
            mutableState.update { PaywallReducer.restored(it, subscribed, confirmed) }
        }
    }

    private fun loadOffers() {
        viewModelScope.launch {
            val result = store.loadOffers()
            mutableState.update { PaywallReducer.offersLoaded(it, result) }
        }
    }
}
