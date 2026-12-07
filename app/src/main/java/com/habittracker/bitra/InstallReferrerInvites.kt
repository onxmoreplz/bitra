package com.habittracker.bitra

import android.content.Context
import android.util.Log
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerClient.InstallReferrerResponse.FEATURE_NOT_SUPPORTED
import com.android.installreferrer.api.InstallReferrerStateListener
import com.habittracker.bitra.core.model.InviteCode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * 설치 후 초대 이어지기 (2026-12-07). 웹 초대 페이지의 Play 스토어 링크는 `referrer=invite%3D{코드}` 를 싣는다.
 * 앱을 처음 켤 때 한 번만 Play 에 물어 코드를 받고, 있으면 참여 화면을 연다.
 *
 * - 한 번만 묻는다: 이 값은 설치 뒤 90일 동안 같은 값이 돌아오므로, 매번 물으면 오래된 초대가 계속 열린다.
 * - 스토어에서 직접 검색해 설치했거나 Play 가 없는 기기면 코드가 없다. 그때는 코드 입력으로 참여한다.
 */
@Singleton
class InstallReferrerInvites @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs by lazy { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    /** 처음 켤 때 받은 초대 코드. 이미 물었거나 코드가 없으면 null. */
    suspend fun takeInviteCode(): String? {
        if (prefs.getBoolean(KEY_CHECKED, false)) return null
        val referrer = readReferrer()
        // 연결이 안 됐으면 다음에 다시 묻는다 (설치 직후 Play 서비스가 늦게 뜨는 경우)
        if (referrer != null) prefs.edit().putBoolean(KEY_CHECKED, true).apply()
        return referrer?.let(::inviteCodeIn)
    }

    private suspend fun readReferrer(): String? = suspendCancellableCoroutine { continuation ->
        val client = InstallReferrerClient.newBuilder(context).build()
        val listener = object : InstallReferrerStateListener {
            override fun onInstallReferrerSetupFinished(responseCode: Int) {
                val referrer = if (responseCode == InstallReferrerClient.InstallReferrerResponse.OK) {
                    runCatching { client.installReferrer.installReferrer.orEmpty() }
                        .onFailure { Log.w(TAG, "install referrer failed", it) }
                        .getOrNull()
                } else {
                    // 이 기기에서는 받을 수 없다 (Play 없음 등): 다시 묻지 않도록 빈 값으로 표시
                    if (responseCode == FEATURE_NOT_SUPPORTED) "" else null
                }
                client.endConnection()
                if (continuation.isActive) continuation.resume(referrer)
            }

            override fun onInstallReferrerServiceDisconnected() {
                if (continuation.isActive) continuation.resume(null)
            }
        }
        runCatching { client.startConnection(listener) }
            .onFailure { if (continuation.isActive) continuation.resume(null) }
        continuation.invokeOnCancellation { client.endConnection() }
    }

    private companion object {
        const val TAG = "InstallReferrerInvites"
        const val PREFS = "install_referrer"
        const val KEY_CHECKED = "checked"
        const val INVITE_KEY = "invite"

        /** `invite=4KQ7PZ&utm_source=…` 에서 코드를 꺼낸다. */
        fun inviteCodeIn(referrer: String): String? = referrer.split('&')
            .map { it.split('=', limit = 2) }
            .firstOrNull { it.size == 2 && it[0] == INVITE_KEY }
            ?.let { InviteCode.normalize(it[1]) }
            ?.takeIf(InviteCode::isValid)
    }
}
