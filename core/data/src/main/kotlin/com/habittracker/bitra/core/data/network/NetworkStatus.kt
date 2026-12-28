package com.habittracker.bitra.core.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * 인터넷이 꼭 필요한 일(로그인·로그아웃·계정 삭제·구매 복원)을 하기 전에 알려 주려고 본다 (2026-12-28).
 * 기록을 남기는 일에는 쓰지 않는다: 기기에 먼저 저장하므로 오프라인이어도 그대로 된다.
 */
interface NetworkStatus {
    /** 붙어 있는 네트워크가 아예 없으면 true. 붙어 있지만 인터넷이 안 되는 경우는 알 수 없어 false 다 (그때는 실패 안내가 맡는다). */
    val offline: Flow<Boolean>
}

internal class AndroidNetworkStatus @Inject constructor(
    @ApplicationContext private val context: Context,
) : NetworkStatus {
    override val offline: Flow<Boolean> = callbackFlow {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        // 네트워크가 없으면 등록해도 아무것도 불리지 않으므로 지금 값을 먼저 보낸다
        trySend(manager.activeNetwork == null)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(false)
            }

            override fun onLost(network: Network) {
                trySend(true)
            }
        }
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()
}
