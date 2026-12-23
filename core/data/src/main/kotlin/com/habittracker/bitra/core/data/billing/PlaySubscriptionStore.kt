package com.habittracker.bitra.core.data.billing

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.habittracker.bitra.core.data.repository.AccountRepository
import com.habittracker.bitra.core.data.repository.BillingPeriod
import com.habittracker.bitra.core.data.repository.OffersResult
import com.habittracker.bitra.core.data.repository.PurchaseEvent
import com.habittracker.bitra.core.data.repository.PurchaseLaunch
import com.habittracker.bitra.core.data.repository.SubscriptionOffer
import com.habittracker.bitra.core.data.repository.SubscriptionStore
import com.habittracker.bitra.core.data.repository.SubscriptionVerifier
import com.habittracker.bitra.core.data.repository.VerifyResult
import com.habittracker.bitra.core.domain.Account
import com.habittracker.bitra.core.domain.SubscriptionJudge
import com.habittracker.bitra.core.domain.SubscriptionStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Play Billing 으로 구독을 조회·구매·복원한다 (2026-12-09).
 *
 * 상품은 Play Console 의 구독 하나([PRODUCT_ID])이고, 요금제(월·연 등)는 그 안의 기본 요금제로 둔다.
 * 어떤 요금제를 어떤 가격에 둘지는 미정이라 코드에 박지 않는다 — Play 가 준 목록을 그대로 보여 준다.
 * 이 앱에서 쓰는 것은 프로모션 없는 기본 요금제뿐이다 (`offerId == null`).
 *
 * 권한은 서버가 정한다 (2026-12-10): Play 구매 내역에서 구매 토큰을 얻어 [SubscriptionVerifier] 로 서버에 확인하고,
 * 서버가 준 만료 시각을 서버 시각 기준으로 판단한다. 기기 날짜·시각을 바꿔도 결과가 바뀌지 않는다.
 * 오프라인일 때는 마지막으로 확인한 값을 [SubscriptionCache] 의 단조 시계로 이어 판단한다.
 */
@Singleton
internal class PlaySubscriptionStore @Inject constructor(
    @ApplicationContext context: Context,
    private val accountRepository: AccountRepository,
    private val verifier: SubscriptionVerifier,
) : SubscriptionStore {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val cache = SubscriptionCache(context)
    private val endMemo = SubscriptionEndMemo(context)
    private var expiryJob: Job? = null
    private val connectLock = Mutex()
    private var details: ProductDetails? = null

    private val mutableStatus = MutableStateFlow<SubscriptionStatus>(SubscriptionStatus.NotSubscribed)
    override val status: StateFlow<SubscriptionStatus> = mutableStatus.asStateFlow()
    private val subscribed = MutableStateFlow(false)
    override val isSubscribed: StateFlow<Boolean> = subscribed.asStateFlow()

    private val ended = MutableStateFlow(false)
    override val isEnded: StateFlow<Boolean> = ended.asStateFlow()

    private val events = Channel<PurchaseEvent>(Channel.BUFFERED)
    override val purchaseEvents: Flow<PurchaseEvent> = events.receiveAsFlow()

    private val client: BillingClient by lazy {
        BillingClient.newBuilder(context)
            .setListener { result, purchases -> scope.launch { onPurchasesUpdated(result, purchases.orEmpty()) } }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
    }

    override fun start() {
        scope.launch {
            accountRepository.account
                .map { (it as? Account.SignedIn)?.uid }
                .distinctUntilChanged()
                .collect { uid ->
                    // Play 에 연결하는 동안에도 마지막으로 확인한 상태로 시작한다
                    republish(uid)
                    refresh()
                }
        }
    }

    override suspend fun loadOffers(): OffersResult {
        val product = runCatchingBilling { connected()?.subscriptionDetails(PRODUCT_ID) }
        details = product
        return if (product == null) OffersResult.Unavailable else OffersResult.Loaded(product.toOffers())
    }

    override suspend fun launchPurchase(activity: Activity, offerId: String, accountId: String): PurchaseLaunch {
        val offer = details?.subscriptionOfferDetails.orEmpty().firstOrNull { it.isPlain() && it.basePlanId == offerId }
        val billing = connected()
        return if (offer == null || billing == null) {
            PurchaseLaunch.FAILED
        } else {
            val product = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(checkNotNull(details))
                .setOfferToken(offer.offerToken)
                .build()
            val params = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(product))
                .setObfuscatedAccountId(accountId)
                .build()
            when (billing.launchBillingFlow(activity, params).responseCode) {
                BillingClient.BillingResponseCode.OK -> PurchaseLaunch.STARTED
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                    refresh()
                    PurchaseLaunch.ALREADY_OWNED
                }
                else -> PurchaseLaunch.FAILED
            }
        }
    }

    override suspend fun refresh(): Boolean {
        val uid = currentUid()
        if (uid == null) {
            republish(null)
        } else {
            val purchases = runCatchingBilling { connected()?.activeSubscriptions() }
            if (purchases != null) verifyAndApply(uid, purchases) else republish(uid)
        }
        return subscribed.value
    }

    private suspend fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                currentUid()?.let { verifyAndApply(it, purchases) }
                val pending = purchases.any { it.isOurs() && !it.isEntitled() }
                events.trySend(if (pending) PurchaseEvent.PENDING else PurchaseEvent.PURCHASED)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> events.trySend(PurchaseEvent.CANCELED)
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
            else -> events.trySend(PurchaseEvent.FAILED)
        }
    }

    /** 결제가 끝난 구매는 확인(acknowledge)하고, 그 구매 토큰을 서버에 보내 구독 상태를 정한다. */
    private suspend fun verifyAndApply(uid: String, purchases: List<Purchase>) {
        val entitled = purchases.filter { it.isOurs() && it.isEntitled() }
        entitled.filterNot { it.isAcknowledged }.forEach { purchase -> connected()?.acknowledge(purchase) }
        val purchase = entitled.firstOrNull()
        if (purchase == null) {
            cache.clear()
            endMemo.mark(uid)
            republish(uid)
            return
        }
        when (val result = verifier.verify(purchase.purchaseToken)) {
            is VerifyResult.Verified -> {
                cache.write(uid, result.subscription)
                // 아직 유효하면 republish 가 바로 지운다
                endMemo.mark(uid)
                republish(uid)
            }
            VerifyResult.NotEntitled -> {
                cache.clear()
                endMemo.mark(uid)
                republish(uid)
            }
            // 서버에 닿지 못했다: 같은 계정의 이전 확인값이 있으면 그걸로 잇고, 없으면 확인될 때까지 권한을 주지 않는다
            VerifyResult.Unreachable ->
                if (cache.read()?.uid == uid) republish(uid) else publish(SubscriptionStatus.Unverified)
        }
    }

    /** 캐시된 서버 확인값을 서버 시각 추정으로 판단해 알린다. 만료되는 순간 다시 판단하도록 타이머를 건다. */
    private fun republish(uid: String?) {
        val cached = cache.read()?.takeIf { it.uid == uid }
        val now = cached?.let(cache::serverNow)
        val status = if (cached == null || now == null) {
            SubscriptionStatus.NotSubscribed
        } else {
            SubscriptionJudge.judge(cached.subscription, now)
        }
        when {
            status is SubscriptionStatus.Active -> endMemo.clear()
            // 해지해 둔 구독의 기간이 끝났다. 자동 갱신 중이던 구독은 갱신됐을 수 있어 Play·서버가 답할 때까지 끝났다고 보지 않는다
            status is SubscriptionStatus.Expired && cached?.subscription?.autoRenewing == false ->
                endMemo.mark(cached.uid)
        }
        publish(status)
        expiryJob?.cancel()
        if (status is SubscriptionStatus.Active && now != null) {
            val remaining = Duration.between(now, status.expiresAt).toMillis() + EXPIRY_MARGIN_MILLIS
            expiryJob = scope.launch {
                delay(remaining)
                republish(uid)
                refresh()
            }
        }
    }

    private fun publish(status: SubscriptionStatus) {
        mutableStatus.value = status
        subscribed.value = status is SubscriptionStatus.Active
        val mayBeEnded = status is SubscriptionStatus.NotSubscribed || status is SubscriptionStatus.Expired
        ended.value = mayBeEnded && currentUid()?.let(endMemo::isEnded) == true
    }

    private fun currentUid(): String? = (accountRepository.account.value as? Account.SignedIn)?.uid

    /** 연결된 클라이언트. 연결하지 못하면 null (오프라인, Play 스토어 없음). */
    private suspend fun connected(): BillingClient? = connectLock.withLock {
        val billing = client
        if (billing.isReady || billing.awaitConnection()) billing else null
    }

    private companion object {
        const val EXPIRY_MARGIN_MILLIS = 1_000L
    }
}

/** Play Console 에 만들어야 하는 구독 상품 ID. 요금제(월·연 등)는 이 상품의 기본 요금제로 둔다. */
internal const val PRODUCT_ID = "bitra_plus"

private fun ProductDetails.SubscriptionOfferDetails.isPlain(): Boolean = offerId == null

/** 프로모션 없는 기본 요금제만 골라 월 → 연 → 그 밖의 순으로 놓는다. */
private fun ProductDetails.toOffers(): List<SubscriptionOffer> = subscriptionOfferDetails.orEmpty()
    .filter { it.isPlain() }
    .mapNotNull { offer ->
        val phase = offer.pricingPhases.pricingPhaseList.lastOrNull() ?: return@mapNotNull null
        SubscriptionOffer(offer.basePlanId, phase.formattedPrice, periodOf(phase.billingPeriod))
    }
    .sortedBy { it.period.ordinal }

/** ISO 8601 기간("P1M", "P1Y")을 월·연으로 나눈다. 그 밖의 기간(주 단위 등)은 [BillingPeriod.OTHER]. */
internal fun periodOf(iso: String): BillingPeriod = when (iso) {
    "P1M" -> BillingPeriod.MONTH
    "P1Y", "P12M" -> BillingPeriod.YEAR
    else -> BillingPeriod.OTHER
}

private suspend fun BillingClient.awaitConnection(): Boolean = suspendCancellableCoroutine { continuation ->
    startConnection(
        object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                val ok = result.responseCode == BillingClient.BillingResponseCode.OK
                if (continuation.isActive) continuation.resume(ok)
            }

            override fun onBillingServiceDisconnected() {
                if (continuation.isActive) continuation.resume(false)
            }
        },
    )
}

/** Play 가 실패를 돌려주거나 연결이 끊겨도 앱이 멈추지 않게 null 로 바꾼다. 취소는 그대로 던진다. */
@Suppress("TooGenericExceptionCaught") // reason: Play 서비스 오류 종류가 많아 모두 "확인 못 함"으로 본다
private suspend fun <T> runCatchingBilling(block: suspend () -> T?): T? = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w(TAG, "billing call failed", e)
    null
}

private fun Purchase.isOurs(): Boolean = PRODUCT_ID in products

private const val TAG = "PlaySubscriptionStore"
