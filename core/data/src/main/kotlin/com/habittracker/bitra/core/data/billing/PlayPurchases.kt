package com.habittracker.bitra.core.data.billing

import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryPurchasesParams
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Play 에서 지금 유효한 구독 구매 목록 (2026-12-09). 결제 화면과 상품 ID 는 아직 정하지 않았다 — 이 함수는
 * Play Billing 8 과 Kotlin 2.0.21 툴체인이 함께 빌드되는지(WF-03)를 확인하는 첫 조각이다.
 * billing-ktx 는 Kotlin 2.2 메타데이터라 쓰지 못해서 콜백을 코루틴으로 직접 감쌌다.
 * 구매가 끝났지만 확인(acknowledge)되지 않은 것도 돌려주므로, 권한을 줄 때는 [isEntitled] 로 거른다.
 */
internal suspend fun BillingClient.activeSubscriptions(): List<Purchase> {
    val params = QueryPurchasesParams.newBuilder()
        .setProductType(BillingClient.ProductType.SUBS)
        .build()
    return suspendCancellableCoroutine { continuation ->
        queryPurchasesAsync(params) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                continuation.resume(purchases)
            } else {
                continuation.resumeWithException(BillingException(result.responseCode, result.debugMessage))
            }
        }
    }
}

/** Play 가 OK 가 아닌 응답을 준 경우. [code] 는 `BillingClient.BillingResponseCode`. */
internal class BillingException(val code: Int, message: String) : Exception("Play Billing $code: $message")

/** 결제가 끝난 구매인가. 대기 중(PENDING)인 구매는 아직 권한을 주지 않는다. */
internal fun Purchase.isEntitled(): Boolean = purchaseState == Purchase.PurchaseState.PURCHASED
