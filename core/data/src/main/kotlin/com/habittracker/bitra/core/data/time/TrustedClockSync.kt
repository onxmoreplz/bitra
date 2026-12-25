package com.habittracker.bitra.core.data.time

import android.util.Log
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.habittracker.bitra.core.domain.ServerClock
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 서버 시각을 받아 [TrustedClock] 의 기준점으로 저장한다 (2026-12-22).
 * 우리 호스팅(HTTPS)에 본문 없는 HEAD 요청을 보내 응답 헤더의 Date 만 읽는다. 계정과 무관해 비로그인도 쓴다.
 * 앱이 떠 있는 동안 [REFRESH_MILLIS] 마다 다시 받는다. 실패하면 [FIRST_RETRY_MILLIS] 부터 간격을 늘려 다시 시도하고,
 * 화면에 다시 나타나면 기다리지 않고 바로 시도한다 (최근 [FRESH] 안에 받았으면 건너뛴다).
 */
@Singleton
class TrustedClockSync @Inject internal constructor(
    private val clock: TrustedClock,
    private val uptime: Uptime,
    private val corrections: TimeCorrections,
    private val repair: FutureBeadRepair,
    private val dayTurn: DayTurn,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private var started = false

    fun start() {
        if (started) return
        started = true
        // 서버에 닿기 전에도 지난번 기준을 이어 쓴다 (다시 부팅했어도)
        clock.hold()
        scope.launch {
            ProcessLifecycleOwner.get().lifecycle.currentStateFlow
                .map { it.isAtLeast(Lifecycle.State.STARTED) }
                .distinctUntilChanged()
                .collect { visible -> if (visible) wake.trySend(Unit) }
        }
        scope.launch {
            var retry = FIRST_RETRY_MILLIS
            while (true) {
                dayTurn.check()
                val known = clock.isVerifiedWithin(FRESH) || refresh()
                if (known) repairBeads()
                val wait = if (known) REFRESH_MILLIS else retry
                retry = if (known) FIRST_RETRY_MILLIS else (retry * 2).coerceAtMost(MAX_RETRY_MILLIS)
                // 켜 둔 채 자정을 넘기면 그때 깨어나 "오늘"을 바꾼다
                val nextDay = dayTurn.untilNext().toMillis() + DAY_TURN_MARGIN
                withTimeoutOrNull(minOf(wait, nextDay)) { wake.receive() }
            }
        }
    }

    /** 사용자가 기기 날짜·시각을 바꿨다. 시계는 그대로 두고, 다음 부팅에 쓸 차이만 새로 적는다. */
    fun onDeviceTimeChanged() = clock.hold()

    private fun refresh(): Boolean {
        val server = fetch() ?: return false
        if (clock.accept(server)) corrections.corrected()
        return true
    }

    private suspend fun repairBeads() {
        runCatching { repair.run() }.onFailure { Log.w(TAG, "뒷날로 적힌 구슬을 고치지 못했다", it) }
    }

    private fun fetch(): ServerClock? {
        val connection = URL(SERVER_URL).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "HEAD"
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.useCaches = false
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Cache-Control", "no-cache")
            // 상태 코드와 무관하게 응답 헤더의 Date 를 쓴다
            val date = connection.getHeaderField("Date")
            val age = connection.getHeaderField("Age")?.toLongOrNull() ?: 0L
            val elapsed = uptime.elapsedMillis()
            val boot = uptime.bootCount()
            date?.let {
                // CDN 이 캐시한 응답이면 Date 는 만든 시각이라 Age 를 더해야 지금이다
                val sent = ZonedDateTime.parse(it, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()
                ServerClock(sent.plusSeconds(age), elapsed, boot)
            }
        } catch (e: IOException) {
            Log.d(TAG, "서버 시각을 받지 못했다", e)
            null
        } catch (e: DateTimeParseException) {
            Log.d(TAG, "서버 시각 형식을 읽지 못했다", e)
            null
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val TAG = "TrustedClock"
        const val SERVER_URL = "https://bitra-e7025.web.app/"
        const val TIMEOUT_MILLIS = 5_000
        const val REFRESH_MILLIS = 6 * 60 * 60 * 1000L
        const val FIRST_RETRY_MILLIS = 10_000L
        const val MAX_RETRY_MILLIS = 5 * 60 * 1000L
        const val DAY_TURN_MARGIN = 200L
        val FRESH: Duration = Duration.ofHours(1)
    }
}
