package com.habittracker.bitra.core.data.billing

import android.util.Log
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.habittracker.bitra.core.data.repository.SubscriptionVerifier
import com.habittracker.bitra.core.data.repository.VerifyResult
import com.habittracker.bitra.core.domain.VerifiedSubscription
import java.io.IOException
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.tasks.await

/**
 * Firebase 콜러블 함수 `verifySubscription`(`firebase/functions`)을 부른다.
 * 함수는 로그인한 사용자의 구매 토큰을 Google Play Developer API 로 조회해, 이 계정의 구매인지(obfuscatedAccountId)와
 * 만료 시각을 서버 시각으로 돌려준다. 리전은 Firestore 와 같은 서울.
 */
@Singleton
internal class FirebaseSubscriptionVerifier @Inject constructor() : SubscriptionVerifier {
    private val functions by lazy { FirebaseFunctions.getInstance(REGION) }

    override suspend fun verify(purchaseToken: String): VerifyResult = try {
        val request = mapOf("purchaseToken" to purchaseToken, "productId" to PRODUCT_ID)
        val data = functions.getHttpsCallable(FUNCTION).call(request).await().getData() as? Map<*, *>
        parse(data)
    } catch (e: FirebaseFunctionsException) {
        Log.w(TAG, "verifySubscription failed: ${e.code}", e)
        // 다른 계정의 구매 토큰이면 서버가 PERMISSION_DENIED 로 거절한다
        val denied = e.code == FirebaseFunctionsException.Code.PERMISSION_DENIED
        if (denied) VerifyResult.NotEntitled else VerifyResult.Unreachable
    } catch (e: IOException) {
        Log.w(TAG, "verifySubscription unreachable", e)
        VerifyResult.Unreachable
    }

    private fun parse(data: Map<*, *>?): VerifyResult {
        val expires = (data?.get("expiresAtMillis") as? Number)?.toLong()
        val now = (data?.get("serverNowMillis") as? Number)?.toLong()
        return if (expires == null || now == null) {
            VerifyResult.NotEntitled
        } else {
            VerifyResult.Verified(
                VerifiedSubscription(
                    expiresAt = Instant.ofEpochMilli(expires),
                    autoRenewing = data["autoRenewing"] == true,
                    serverNow = Instant.ofEpochMilli(now),
                ),
            )
        }
    }

    private companion object {
        const val TAG = "SubscriptionVerifier"
        const val REGION = "asia-northeast3"
        const val FUNCTION = "verifySubscription"
    }
}
