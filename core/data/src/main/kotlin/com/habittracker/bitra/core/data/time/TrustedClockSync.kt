package com.habittracker.bitra.core.data.time

import android.util.Log
import com.habittracker.bitra.core.domain.ServerClock
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 서버 시각을 받아 [TrustedClock] 의 기준점으로 저장한다 (2026-12-22).
 * 우리 호스팅(HTTPS)에 본문 없는 HEAD 요청을 보내 응답 헤더의 Date 만 읽는다. 계정과 무관해 비로그인도 쓴다.
 * 앱이 떠 있는 동안 [REFRESH_MILLIS] 마다 다시 받고, 실패하면 [RETRY_MILLIS] 뒤에 다시 시도한다.
 */
@Singleton
class TrustedClockSync @Inject constructor(
    private val anchors: TimeAnchorStore,
    private val uptime: Uptime,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            while (true) {
                val anchor = fetch()
                if (anchor != null) anchors.write(anchor)
                delay(if (anchor != null) REFRESH_MILLIS else RETRY_MILLIS)
            }
        }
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
        const val RETRY_MILLIS = 5 * 60 * 1000L
    }
}
