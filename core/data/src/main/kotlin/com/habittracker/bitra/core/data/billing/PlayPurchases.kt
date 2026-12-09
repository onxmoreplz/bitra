package com.habittracker.bitra.core.data.billing

import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Play Billing 8 의 콜백 API 를 코루틴으로 감싼 것들 (2026-12-09).
 * billing-ktx 는 Kotlin 2.2 메타데이터라 쓰지 못한다 (WF-03). 구매가 끝났지만 확인(acknowledge)되지 않은 것도
 * 돌려주므로, 권한을 줄 때는 [isEntitled] 로 거른다.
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

/** 구독 상품 하나의 정보(요금제와 가격). 상품이 없으면 null. */
internal suspend fun BillingClient.subscriptionDetails(productId: String): ProductDetails? {
    val product = QueryProductDetailsParams.Product.newBuilder()
        .setProductId(productId)
        .setProductType(BillingClient.ProductType.SUBS)
        .build()
    val params = QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
    return suspendCancellableCoroutine { continuation ->
        queryProductDetailsAsync(params) { result, queryResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                continuation.resume(queryResult.productDetailsList.firstOrNull())
            } else {
                continuation.resumeWithException(BillingException(result.responseCode, result.debugMessage))
            }
        }
    }
}

/** 구매를 확인한다. 3일 안에 하지 않으면 Play 가 환불하므로 결제가 끝난 구매는 곧바로 확인한다. */
internal suspend fun BillingClient.acknowledge(purchase: Purchase): Boolean {
    val params = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
    return suspendCancellableCoroutine { continuation ->
        acknowledgePurchase(params) { result ->
            continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
        }
    }
}

/** Play 가 OK 가 아닌 응답을 준 경우. [code] 는 `BillingClient.BillingResponseCode`. */
internal class BillingException(val code: Int, message: String) : Exception("Play Billing $code: $message")

/** 결제가 끝난 구매인가. 대기 중(PENDING)인 구매는 아직 권한을 주지 않는다. */
internal fun Purchase.isEntitled(): Boolean = purchaseState == Purchase.PurchaseState.PURCHASED
