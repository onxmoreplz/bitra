package com.habittracker.bitra.core.data.billing

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.habittracker.bitra.core.domain.ServerClock
import com.habittracker.bitra.core.domain.VerifiedSubscription
import java.time.Instant

/** 서버가 마지막으로 확인해 준 구독과, 그 시각을 받은 순간의 기준점 ([ServerClock]). */
internal data class CachedSubscription(
    val uid: String,
    val subscription: VerifiedSubscription,
    val clock: ServerClock,
)

/**
 * 마지막으로 서버가 확인한 구독을 기기에 둔다 (SharedPreferences). 오프라인일 때 이어서 판단하는 용도다.
 * 계정마다 따로 쓰도록 uid 를 함께 저장하고, 다른 계정이면 쓰지 않는다 (같은 기기를 나눠 쓸 때 구독이 넘어가지 않게).
 * 기기 시계(`System.currentTimeMillis`)는 읽지 않는다: 부팅 후 경과 시간과 부팅 횟수만 쓴다.
 */
internal class SubscriptionCache(private val context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun read(): CachedSubscription? {
        val uid = prefs.getString(KEY_UID, null) ?: return null
        val expires = prefs.getLong(KEY_EXPIRES, NONE)
        val anchor = prefs.getLong(KEY_ANCHOR, NONE)
        return if (expires == NONE || anchor == NONE) {
            null
        } else {
            val subscription = VerifiedSubscription(
                expiresAt = Instant.ofEpochMilli(expires),
                autoRenewing = prefs.getBoolean(KEY_RENEWING, false),
                serverNow = Instant.ofEpochMilli(anchor),
            )
            val clock = ServerClock(subscription.serverNow, prefs.getLong(KEY_ELAPSED, 0L), prefs.getInt(KEY_BOOT, -1))
            CachedSubscription(uid, subscription, clock)
        }
    }

    fun write(uid: String, subscription: VerifiedSubscription) {
        prefs.edit()
            .putString(KEY_UID, uid)
            .putLong(KEY_EXPIRES, subscription.expiresAt.toEpochMilli())
            .putBoolean(KEY_RENEWING, subscription.autoRenewing)
            .putLong(KEY_ANCHOR, subscription.serverNow.toEpochMilli())
            .putLong(KEY_ELAPSED, elapsedMillis())
            .putInt(KEY_BOOT, bootCount())
            .apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    /** 캐시가 가리키는 서버 시각의 지금 추정값. */
    fun serverNow(cached: CachedSubscription): Instant = cached.clock.now(elapsedMillis(), bootCount())

    private fun elapsedMillis(): Long = SystemClock.elapsedRealtime()

    private fun bootCount(): Int = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)

    private companion object {
        const val PREFS = "subscription_cache"
        const val KEY_UID = "uid"
        const val KEY_EXPIRES = "expires"
        const val KEY_RENEWING = "renewing"
        const val KEY_ANCHOR = "anchor"
        const val KEY_ELAPSED = "elapsed"
        const val KEY_BOOT = "boot"
        const val NONE = -1L
    }
}
