package com.habittracker.bitra.feature.reminder

import android.os.SystemClock
import com.habittracker.bitra.core.data.time.TimeSource
import java.time.Duration
import java.time.Instant

/**
 * [at] 이 되는 순간을 부팅 후 경과 시간으로 옮긴다 (AlarmManager.ELAPSED_REALTIME_WAKEUP 에 준다).
 * 기기 시각(RTC)으로 예약하면 사용자가 날짜를 바꿨을 때 알림이 일찍 오거나 오지 않는다 (2026-12-24).
 * 밀리초를 버리며 예약 시각보다 먼저 울리지 않게 1밀리초를 더한다. 이미 지난 시각이면 바로 울린다.
 */
internal fun TimeSource.elapsedAt(at: Instant): Long =
    SystemClock.elapsedRealtime() + Duration.between(now(), at).toMillis().coerceAtLeast(0) + 1
