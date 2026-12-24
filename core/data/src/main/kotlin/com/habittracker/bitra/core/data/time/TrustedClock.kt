package com.habittracker.bitra.core.data.time

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.habittracker.bitra.core.domain.ServerClock
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** 부팅 후 경과 시간과 부팅 횟수. 사용자가 날짜·시각을 바꿔도 변하지 않는 단조 값이다. */
interface Uptime {
    fun elapsedMillis(): Long

    fun bootCount(): Int
}

/**
 * 시계의 기준점. 기기에 둔다.
 * @property deviceOffsetMillis 기준 시각 − 기기 시각. 다시 부팅해 지난 시간을 모를 때 기기 시각에 더해 이어 쓴다.
 * @property fromServer 서버에서 받은 기준이다. false 면 다시 부팅한 뒤 [deviceOffsetMillis] 로 이어 붙인 것이라 서버에 다시 묻는다.
 */
data class TimeAnchor(
    val clock: ServerClock,
    val deviceOffsetMillis: Long = 0L,
    val fromServer: Boolean = true,
)

interface TimeAnchorStore {
    fun read(): TimeAnchor?

    fun write(anchor: TimeAnchor)
}

/** 기기 시계. 시간대는 볼 때마다 다시 읽는다 (앱을 켜 둔 채 다른 나라로 가면 바뀐다). */
internal object DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = Clock.system(zone)

    override fun instant(): Instant = Instant.now()
}

/**
 * 기기 시계 대신 서버 시각을 기준으로 가는 시계 (2026-12-22, 2026-12-24 재부팅까지 이어지게 함).
 *
 * 서버 시각을 한 번 받아 두면([TrustedClockSync]) 그 뒤 지난 시간은 단조 시계로 더한다. 사용자가 기기 날짜를
 * 앞뒤로 돌려도 하루 한도·연속일·일기 날짜·알림·updatedAt 이 영향받지 않는다.
 * 다시 부팅하면 지난 시간을 알 수 없으므로, 꺼지기 전에 적어 둔 기기 시계와의 차이([TimeAnchor.deviceOffsetMillis])를
 * 더해 이번 부팅의 기준점을 새로 만들고([hold]) 서버에 다시 묻는다. 기준점보다 뒤로는 가지 않는다.
 *
 * 한계: 서버 시각을 한 번도 받지 못한 기기(설치 뒤 줄곧 오프라인)는 기기 시계 그대로다.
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
        val estimate = anchor.clock.now(elapsed, boot)
        return if (anchor.clock.isSameBoot(elapsed, boot)) {
            estimate
        } else {
            maxOf(systemNow.plusMillis(anchor.deviceOffsetMillis), estimate)
        }
    }

    /** 서버 시각을 받았다. 지금까지의 시각과 [NOTICEABLE] 넘게 달랐으면 true: "오늘"을 계산해 둔 곳이 다시 계산해야 한다. */
    @Synchronized
    fun accept(server: ServerClock): Boolean {
        val before = instant()
        val now = server.now(uptime.elapsedMillis(), uptime.bootCount())
        anchors.write(TimeAnchor(server, offsetFrom(now), fromServer = true))
        return Duration.between(before, now).abs() > NOTICEABLE
    }

    /**
     * 지금 시각을 이번 부팅의 기준으로 붙잡는다. 앱 프로세스가 뜰 때와 기기 시각이 바뀌었다는 방송을 받을 때 부른다.
     * 이 뒤로는 기기 날짜를 바꿔도 이 시계가 움직이지 않고, 다음 부팅에 쓸 기기 시계와의 차이도 새로 적힌다.
     */
    @Synchronized
    fun hold() {
        val anchor = anchors.read() ?: return
        val now = instant()
        val elapsed = uptime.elapsedMillis()
        val boot = uptime.bootCount()
        val sameBoot = anchor.clock.isSameBoot(elapsed, boot)
        anchors.write(
            TimeAnchor(
                clock = if (sameBoot) anchor.clock else ServerClock(now, elapsed, boot),
                deviceOffsetMillis = offsetFrom(now),
                fromServer = sameBoot && anchor.fromServer,
            ),
        )
    }

    /** 이번 부팅에서 서버 시각을 받은 지 [maxAge] 안이다. */
    fun isVerifiedWithin(maxAge: Duration): Boolean {
        val anchor = anchors.read()?.takeIf { it.fromServer } ?: return false
        val elapsed = uptime.elapsedMillis()
        return anchor.clock.isSameBoot(elapsed, uptime.bootCount()) &&
            elapsed - anchor.clock.anchorElapsedMillis <= maxAge.toMillis()
    }

    private fun offsetFrom(now: Instant): Long = Duration.between(system.instant(), now).toMillis()

    private companion object {
        /** 이보다 작은 차이는 시계가 조금 빠르거나 느린 것이라 화면을 다시 계산하지 않는다. */
        val NOTICEABLE: Duration = Duration.ofMinutes(1)
    }
}

internal class DeviceUptime(private val context: Context) : Uptime {
    override fun elapsedMillis(): Long = SystemClock.elapsedRealtime()

    override fun bootCount(): Int = Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
}

internal class PreferencesTimeAnchorStore(context: Context) : TimeAnchorStore {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @Volatile
    private var cached: TimeAnchor? = load()

    override fun read(): TimeAnchor? = cached

    override fun write(anchor: TimeAnchor) {
        cached = anchor
        prefs.edit()
            .putLong(KEY_SERVER, anchor.clock.anchor.toEpochMilli())
            .putLong(KEY_ELAPSED, anchor.clock.anchorElapsedMillis)
            .putInt(KEY_BOOT, anchor.clock.anchorBootCount)
            .putLong(KEY_OFFSET, anchor.deviceOffsetMillis)
            .putBoolean(KEY_FROM_SERVER, anchor.fromServer)
            .apply()
    }

    private fun load(): TimeAnchor? {
        val server = prefs.getLong(KEY_SERVER, NONE)
        if (server == NONE) return null
        return TimeAnchor(
            ServerClock(Instant.ofEpochMilli(server), prefs.getLong(KEY_ELAPSED, 0L), prefs.getInt(KEY_BOOT, -1)),
            prefs.getLong(KEY_OFFSET, 0L),
            prefs.getBoolean(KEY_FROM_SERVER, true),
        )
    }

    private companion object {
        const val PREFS = "trusted_clock"
        const val KEY_SERVER = "server"
        const val KEY_ELAPSED = "elapsed"
        const val KEY_BOOT = "boot"
        const val KEY_OFFSET = "device_offset"
        const val KEY_FROM_SERVER = "from_server"
        const val NONE = Long.MIN_VALUE
    }
}
