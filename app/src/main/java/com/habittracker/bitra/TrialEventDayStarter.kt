package com.habittracker.bitra

import android.content.Context
import android.content.pm.ApplicationInfo
import android.provider.Settings
import com.habittracker.bitra.core.data.time.TimeSource
import com.habittracker.bitra.core.model.EventBead
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.core.model.TrialEventDay

/**
 * 임시 (2026-12-31 사용자 요청, 출시 전 제거 — docs/release-checklist.md 0번): debug 빌드에서는 오늘이 늘 기념일이다.
 * 어떤 구슬인지는 앱을 켤 때마다 무작위로 정한다. release 빌드에서는 아무것도 하지 않는다.
 *
 * 구슬을 정하려면 `adb shell settings put global bitra_bead cat`, 끄려면 `off`, 다시 무작위는 `random`.
 */
internal fun Context.startTrialEventDay(timeSource: TimeSource) {
    if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
    val asked = Settings.Global.getString(contentResolver, "bitra_bead")
    if (asked == "off") return
    val bead = EventBead.entries.firstOrNull { it.name.equals(asked, ignoreCase = true) } ?: EventBead.entries.random()
    EventBeads.trial = TrialEventDay(bead) { timeSource.today() }
}
