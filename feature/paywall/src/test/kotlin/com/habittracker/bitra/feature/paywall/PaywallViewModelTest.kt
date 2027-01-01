package com.habittracker.bitra.feature.paywall

import androidx.lifecycle.SavedStateHandle
import com.habittracker.bitra.core.data.repository.BillingPeriod
import com.habittracker.bitra.core.data.repository.OffersResult
import com.habittracker.bitra.core.data.repository.PurchaseEvent
import com.habittracker.bitra.core.data.repository.SubscriptionOffer
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.AnalyticsEvent
import com.habittracker.bitra.core.domain.PaywallSource
import com.habittracker.bitra.core.domain.Plan
import com.habittracker.bitra.core.domain.PurchaseOutcome
import com.habittracker.bitra.core.model.AppLinks
import com.habittracker.bitra.core.testing.MainDispatcherRule
import com.habittracker.bitra.core.testing.repository.TestAccountRepository
import com.habittracker.bitra.core.testing.repository.TestAnalyticsTracker
import com.habittracker.bitra.core.testing.repository.TestNetworkStatus
import com.habittracker.bitra.core.testing.repository.TestSubscriptionStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PaywallViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val offer = SubscriptionOffer("yearly", "$19.99", BillingPeriod.YEAR)
    private val store = TestSubscriptionStore(offers = OffersResult.Loaded(listOf(offer)))
    private val account = TestAccountRepository(Account.SignedIn("uid"))
    private val analytics = TestAnalyticsTracker()
    private val network = TestNetworkStatus()
    private lateinit var viewModel: PaywallViewModel

    @Before
    fun setUp() {
        val opened = SavedStateHandle(mapOf("source" to "settings"))
        viewModel = PaywallViewModel(opened, store, account, analytics, network)
    }

    @Test
    fun openingTheSheetIsCountedOnce() {
        assertEquals(listOf(AnalyticsEvent.PaywallShown(PaywallSource.SETTINGS)), analytics.events)
    }

    @Test
    fun aCanceledPurchaseIsCountedWithItsPlan() {
        store.emit(PurchaseEvent.CANCELED)
        assertEquals(
            AnalyticsEvent.PurchaseFinished(PurchaseOutcome.CANCELED, Plan.OTHER),
            analytics.events.last(),
        )
    }

    @Test
    fun aGuestWhoTriesToSubscribeIsCounted() {
        account.account.value = Account.Guest
        viewModel.onIntent(PaywallIntent.Subscribe)
        assertEquals(
            AnalyticsEvent.PurchaseFinished(PurchaseOutcome.NEEDS_SIGN_IN, Plan.YEAR),
            analytics.events.last(),
        )
    }

    @Test
    fun offersLoadWhenOpened() {
        assertEquals(PaywallPhase.READY, viewModel.state.value.phase)
        assertEquals("yearly", viewModel.state.value.selectedOfferId)
    }

    @Test
    fun subscribeAsAGuestAsksForSignIn() = runTest {
        account.account.value = Account.Guest
        viewModel.onIntent(PaywallIntent.Subscribe)
        assertEquals(PaywallSideEffect.RequireSignIn, viewModel.sideEffect.first())
        assertFalse(viewModel.state.value.isWorking)
    }

    @Test
    fun subscribeSignedInOpensThePurchaseOnce() = runTest {
        viewModel.onIntent(PaywallIntent.Subscribe)
        viewModel.onIntent(PaywallIntent.Subscribe)
        assertTrue(viewModel.state.value.isWorking)
        assertEquals(PaywallSideEffect.LaunchPurchase("yearly", "uid"), viewModel.sideEffect.first())
    }

    @Test
    fun canceledPurchaseStopsWorking() {
        viewModel.onIntent(PaywallIntent.Subscribe)
        store.emit(PurchaseEvent.CANCELED)
        assertFalse(viewModel.state.value.isWorking)
    }

    @Test
    fun restoreFindsTheSubscription() {
        store.subscribedAfterRefresh = true
        viewModel.onIntent(PaywallIntent.RestorePurchase)
        assertTrue(viewModel.state.value.isSubscribed)
        assertEquals(null, viewModel.state.value.notice)
    }

    /** 확인하지 못했는데 "구독이 없다"고 말하지 않는다. */
    @Test
    fun restoreThatCannotBeCheckedDoesNotSayThereIsNoSubscription() {
        viewModel.onIntent(PaywallIntent.RestorePurchase)
        assertEquals(PaywallNotice.UNCONFIRMED, viewModel.state.value.notice)
        store.isEnded.value = true
        network.offline.value = true
        viewModel.onIntent(PaywallIntent.RestorePurchase)
        assertEquals(PaywallNotice.UNCONFIRMED, viewModel.state.value.notice)
    }

    @Test
    fun restoreWithoutASubscriptionShowsTheNotice() {
        store.isEnded.value = true
        viewModel.onIntent(PaywallIntent.RestorePurchase)
        assertEquals(PaywallNotice.NOTHING_TO_RESTORE, viewModel.state.value.notice)
    }

    @Test
    fun linksAndDismissAreSideEffects() = runTest {
        viewModel.onIntent(PaywallIntent.ManageSubscription)
        assertEquals(PaywallSideEffect.OpenLink(AppLinks.MANAGE_SUBSCRIPTIONS), viewModel.sideEffect.first())
        viewModel.onIntent(PaywallIntent.OpenTerms)
        assertEquals(PaywallSideEffect.OpenLink(AppLinks.TERMS), viewModel.sideEffect.first())
        viewModel.onIntent(PaywallIntent.OpenPrivacyPolicy)
        assertEquals(PaywallSideEffect.OpenLink(AppLinks.PRIVACY_POLICY), viewModel.sideEffect.first())
        viewModel.onIntent(PaywallIntent.Dismiss)
        assertEquals(PaywallSideEffect.Close, viewModel.sideEffect.first())
    }

    @Test
    fun selectingAnOfferIsRemembered() {
        viewModel.onIntent(PaywallIntent.SelectOffer("monthly"))
        assertEquals("monthly", viewModel.state.value.selectedOfferId)
    }

    @Test
    fun retryReloadsOffers() {
        store.offers = OffersResult.Unavailable
        viewModel.onIntent(PaywallIntent.Retry)
        assertEquals(PaywallPhase.UNAVAILABLE, viewModel.state.value.phase)
    }
}
