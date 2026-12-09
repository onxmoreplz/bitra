package com.habittracker.bitra.core.testing.repository

import android.app.Activity
import com.habittracker.bitra.core.data.repository.OffersResult
import com.habittracker.bitra.core.data.repository.PurchaseEvent
import com.habittracker.bitra.core.data.repository.PurchaseLaunch
import com.habittracker.bitra.core.data.repository.SubscriptionStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow

/** 메모리 구독 저장소. 다음 결과를 [offers]·[launchResult]·[subscribedAfterRefresh] 로 정해 흐름을 시험한다. */
class TestSubscriptionStore(
    var offers: OffersResult = OffersResult.Unavailable,
    var launchResult: PurchaseLaunch = PurchaseLaunch.STARTED,
    var subscribedAfterRefresh: Boolean = false,
) : SubscriptionStore {
    private val subscribed = MutableStateFlow(false)
    override val isSubscribed: StateFlow<Boolean> = subscribed

    private val events = Channel<PurchaseEvent>(Channel.BUFFERED)
    override val purchaseEvents: Flow<PurchaseEvent> = events.receiveAsFlow()

    /** 마지막으로 구매 창을 띄운 요금제와 계정 표시. */
    var launched: Pair<String, String>? = null
        private set

    override fun start() = Unit

    override suspend fun loadOffers(): OffersResult = offers

    override suspend fun launchPurchase(activity: Activity, offerId: String, accountId: String): PurchaseLaunch {
        launched = offerId to accountId
        return launchResult
    }

    override suspend fun refresh(): Boolean {
        subscribed.value = subscribedAfterRefresh
        return subscribed.value
    }

    fun emit(event: PurchaseEvent) {
        events.trySend(event)
    }
}
