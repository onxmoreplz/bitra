package com.habittracker.bitra.core.data.billing

import android.content.Context

/**
 * "이 계정에는 유효한 구독이 없다"를 Play·서버에서 확인했다는 표시. 앱을 다시 켜거나 오프라인이어도 잠금이 풀렸다 잠겼다 하지 않게 남긴다.
 * 다시 구독이 확인되면 지운다. 구독 확인값([SubscriptionCache])과 달리 권한을 주는 데는 쓰지 않는다.
 */
internal class SubscriptionEndMemo(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnded(uid: String): Boolean = prefs.getString(KEY_UID, null) == uid

    fun mark(uid: String) {
        prefs.edit().putString(KEY_UID, uid).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val PREFS = "subscription_end"
        const val KEY_UID = "uid"
    }
}
