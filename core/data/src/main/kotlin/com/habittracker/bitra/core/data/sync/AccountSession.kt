package com.habittracker.bitra.core.data.sync

import android.util.Log
import com.habittracker.bitra.core.data.di.SignedInUid
import com.habittracker.bitra.core.data.notice.AppNotice
import com.habittracker.bitra.core.data.notice.AppNotices
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * 로그인이 이어지는 동안과 끝날 때 이 기기의 기록을 맡는다 (2026-12-28).
 *
 * 로그인은 사용자가 로그아웃하지 않아도 끝난다: 다른 기기에서 계정을 지웠거나, 계정이 중지됐거나, 로그아웃 도중 앱이 꺼졌을 때.
 * 전에는 그때 기록이 기기에 남아, 다음에 다른 계정으로 로그인하면 그 계정에 섞여 올라갔다.
 */
class AccountSession @Inject constructor(
    private val synchronizer: Synchronizer,
    private val device: AccountDevice,
    private val signedInUid: SignedInUid,
    private val notices: AppNotices,
) {
    /** 로그인했다. 이제부터 이 기기의 기록은 이 계정의 것이다. */
    fun opened(uid: String) {
        if (device.owner != uid) device.owner = uid
    }

    /** 로그아웃·계정 삭제가 스스로 끝낼 때. 부르는 쪽이 동기화를 멈춘 채 부른다. */
    suspend fun forgetDevice() = device.forget()

    /**
     * 계정의 기록이 있는데 로그인은 풀려 있으면 로그아웃과 똑같이 정리하고 알린다: 못 올린 기록은 그 계정의 것으로 치워 두고 기기를 비운다.
     * 비회원의 기록([AccountDevice.owner] 가 null)은 건드리지 않는다. 이미 정리했으면 아무것도 하지 않는다.
     */
    suspend fun endIfLost() {
        if (lostOwner() == null) return
        withContext(NonCancellable) {
            // 로그아웃·계정 삭제가 도는 중이면 끝나기를 기다렸다가 다시 본다. 그쪽이 비웠으면 할 일이 없다
            synchronizer.whilePaused { _ -> lostOwner()?.let { end(it) } }
        }
    }

    private fun lostOwner(): String? = if (signedInUid.get() == null) device.owner else null

    private suspend fun end(uid: String) {
        Log.w(TAG, "signed out by the server; clearing this phone")
        attempt { device.keepUnsent(uid) }.onFailure { Log.e(TAG, "unsent records could not be kept", it) }
        device.forget()
        notices.post(AppNotice.SessionEnded)
    }

    private companion object {
        const val TAG = "AccountSession"
    }
}
