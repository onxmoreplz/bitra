package com.habittracker.bitra.core.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

/**
 * 실패한 동기화가 다음 시도까지 쉬는 동안, 끊겼던 네트워크가 돌아오면 바로 깨운다 (2026-12-24).
 * 전에는 비행기 모드를 끄고도 길게는 10분을 기다려야 다른 휴대폰에 구슬이 보였다.
 */
class NetworkReturn @Inject constructor(@ApplicationContext private val context: Context) {

    /** [millis] 가 지나거나 새 네트워크에 붙을 때까지 기다린다. */
    suspend fun waitUpTo(millis: Long) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        // 등록하자마자 지금 쓰는 네트워크가 한 번 알려진다. 그것까지 세면 서버 오류 때 쉬지 않고 되풀이한다
        val current = manager.activeNetwork
        val returned = CompletableDeferred<Unit>()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (network != current) returned.complete(Unit)
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        try {
            withTimeoutOrNull(millis) { returned.await() }
        } finally {
            manager.unregisterNetworkCallback(callback)
        }
    }
}
