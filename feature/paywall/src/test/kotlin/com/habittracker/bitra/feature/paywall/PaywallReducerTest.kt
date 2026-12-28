package com.habittracker.bitra.feature.paywall

import com.habittracker.bitra.core.data.repository.BillingPeriod
import com.habittracker.bitra.core.data.repository.OffersResult
import com.habittracker.bitra.core.data.repository.PurchaseEvent
import com.habittracker.bitra.core.data.repository.PurchaseLaunch
import com.habittracker.bitra.core.data.repository.SubscriptionOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaywallReducerTest {

    private val monthly = SubscriptionOffer("monthly", "$2.99", BillingPeriod.MONTH)
    private val yearly = SubscriptionOffer("yearly", "$19.99", BillingPeriod.YEAR)

    @Test
    fun loadedOffersSelectYearlyFirst() {
        val state = PaywallReducer.offersLoaded(PaywallState(), OffersResult.Loaded(listOf(monthly, yearly)))
        assertEquals(PaywallPhase.READY, state.phase)
        assertEquals("yearly", state.selectedOfferId)
    }

    @Test
    fun loadedOffersWithoutYearlySelectTheFirst() {
        val state = PaywallReducer.offersLoaded(PaywallState(), OffersResult.Loaded(listOf(monthly)))
        assertEquals("monthly", state.selectedOfferId)
    }

    @Test
    fun reloadingKeepsTheOfferTheUserPicked() {
        val picked = PaywallReducer.reduce(PaywallState(), PaywallIntent.SelectOffer("monthly"))
        val state = PaywallReducer.offersLoaded(picked, OffersResult.Loaded(listOf(monthly, yearly)))
        assertEquals("monthly", state.selectedOfferId)
    }

    @Test
    fun noOffersOrNoConnectionIsUnavailable() {
        val offline = PaywallReducer.offersLoaded(PaywallState(), OffersResult.Unavailable)
        assertEquals(PaywallPhase.UNAVAILABLE, offline.phase)
        val empty = PaywallReducer.offersLoaded(PaywallState(), OffersResult.Loaded(emptyList()))
        assertEquals(PaywallPhase.UNAVAILABLE, empty.phase)
        assertEquals(null, empty.selectedOfferId)
    }

    @Test
    fun subscribeMarksWorkingAndClearsTheNotice() {
        val before = PaywallState(notice = PaywallNotice.FAILED)
        val state = PaywallReducer.reduce(before, PaywallIntent.Subscribe)
        assertTrue(state.isWorking)
        assertEquals(null, state.notice)
    }

    @Test
    fun retryShowsLoadingAgain() {
        val state = PaywallReducer.reduce(PaywallState(phase = PaywallPhase.UNAVAILABLE), PaywallIntent.Retry)
        assertEquals(PaywallPhase.LOADING, state.phase)
    }

    @Test
    fun failedLaunchStopsWorkingAndShowsTheNotice() {
        val state = PaywallReducer.purchaseLaunched(PaywallState(isWorking = true), PurchaseLaunch.FAILED)
        assertFalse(state.isWorking)
        assertEquals(PaywallNotice.FAILED, state.notice)
    }

    @Test
    fun startedLaunchKeepsWorkingUntilTheResultArrives() {
        val state = PaywallReducer.purchaseLaunched(PaywallState(isWorking = true), PurchaseLaunch.STARTED)
        assertTrue(state.isWorking)
    }

    @Test
    fun purchaseEventsMapToNotices() {
        val working = PaywallState(isWorking = true)
        assertEquals(null, PaywallReducer.purchaseEvent(working, PurchaseEvent.PURCHASED).notice)
        assertEquals(PaywallNotice.PENDING, PaywallReducer.purchaseEvent(working, PurchaseEvent.PENDING).notice)
        assertEquals(null, PaywallReducer.purchaseEvent(working, PurchaseEvent.CANCELED).notice)
        assertEquals(PaywallNotice.FAILED, PaywallReducer.purchaseEvent(working, PurchaseEvent.FAILED).notice)
        PurchaseEvent.entries.forEach { assertFalse(PaywallReducer.purchaseEvent(working, it).isWorking) }
    }

    @Test
    fun restoreWithoutASubscriptionExplainsIt() {
        val state = PaywallReducer.restored(PaywallState(isWorking = true), subscribed = false, confirmed = true)
        assertFalse(state.isWorking)
        assertEquals(PaywallNotice.NOTHING_TO_RESTORE, state.notice)
        assertEquals(null, PaywallReducer.restored(PaywallState(), subscribed = true, confirmed = true).notice)
    }

    @Test
    fun subscriptionChangeIsReflected() {
        assertTrue(PaywallReducer.subscriptionChanged(PaywallState(), true).isSubscribed)
    }
}
