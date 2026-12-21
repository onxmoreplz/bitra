package com.habittracker.bitra.core.data.time

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.habittracker.bitra.core.domain.ServerClock
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** 부팅 후 경과 시간과 부팅 횟수. 사용자가 날짜·시각을 바꿔도 변하지 않는 단조 값이다. */
interface Uptime {
    fun elapsedMillis(): Long

    fun bootCount(): Int
}

/** 서버 시각을 받은 순간의 기준점 ([ServerClock]) 을 기기에 둔다. */
interface TimeAnchorStore {
    fun read(): ServerClock?

    fun write(anchor: ServerClock)
}

/**
 * 기기 시계 대신 서버 시각을 기준으로 가는 시계 (2026-12-22).
 *
 * 서버 시각을 한 번 받아 두면([TrustedClockSync]) 그 뒤 지난 시간은 단조 시계로 더한다. 사용자가 기기 날짜를
 * 앞으로 돌려도 하루 한도·연속일·일기 날짜·updatedAt 이 영향받지 않는다. 같은 부팅 안에서만 기준을 믿고,
 * 다시 부팅했으면(지난 시간을 알 수 없음) 기기 시계를 쓰되 기준점보다 뒤로는 가지 않는다.
 * 서버 시각을 한 번도 받지 못했으면(오프라인으로만 쓴 기기) 기기 시계 그대로다.
 *
 * 한계: 다시 부팅한 뒤 서버에 닿기 전까지, 그리고 서버 시각을 한 번도 못 받은 기기에서는 시계를 앞으로 돌리는 것을 막지 못한다.
 */
class TrustedClock(
    private val system: Clock,
    private val anchors: TimeAnchorStore,
    private val uptime: Uptime,
) : Clock() {
    override fun getZone(): ZoneId = system.zone

    override fun withZone(zone: ZoneId): Clock = TrustedClock(system.withZone(zone), anchors, uptime)

    override fun instant(): Instant {
        val systemNow = system.instant()
        val anchor = anchors.read() ?: return systemNow
        val elapsed = uptime.elapsedMillis()
        val boot = uptime.bootCount()
        val estimate = anchor.now(elapsed, boot)
        return if (anchor.isSameBoot(elapsed, boot)) estimate else maxOf(systemNow, estimate)
    }
}

internal class DeviceUptime(private val context: Context) : Uptime {
    override fun elapsedMillis(): Long = SystemClock.elapsedRealtime()

    override fun bootCount(): Int = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
}

internal class PreferencesTimeAnchorStore(context: Context) : TimeAnchorStore {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Volatile
    private var cached: ServerClock? = load()

    override fun read(): ServerClock? = cached

    override fun write(anchor: ServerClock) {
        cached = anchor
        prefs.edit()
            .putLong(KEY_SERVER, anchor.anchor.toEpochMilli())
            .putLong(KEY_ELAPSED, anchor.anchorElapsedMillis)
            .putInt(KEY_BOOT, anchor.anchorBootCount)
            .apply()
    }

    private fun load(): ServerClock? {
        val server = prefs.getLong(KEY_SERVER, NONE)
        return if (server == NONE) {
            null
        } else {
            ServerClock(Instant.ofEpochMilli(server), prefs.getLong(KEY_ELAPSED, 0L), prefs.getInt(KEY_BOOT, -1))
        }
    }

    private companion object {
        const val PREFS = "trusted_clock"
        const val KEY_SERVER = "server"
        const val KEY_ELAPSED = "elapsed"
        const val KEY_BOOT = "boot"
        const val NONE = Long.MIN_VALUE
    }
}
