package com.habittracker.bitra.core.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import android.provider.Settings

/** 올리브나무 한 단계가 자라는 데 드는 시간대 수. */
internal const val TRIAL_STAGE_HOURS = 50

/** 마지막 단계 (첫 단계가 0). */
private const val LAST_STAGE = 20

/**
 * 임시 (2026-12-31 사용자 요청, 출시 전 제거 — docs/release-checklist.md 0번): debug 빌드에서는 앱을 켤 때마다
 * 올리브나무가 무작위 단계로 막 자란 것으로 보여 축하 창이 뜬다. release 빌드에서는 null 이다.
 *
 * 단계를 정하려면 `adb shell settings put global bitra_olive 13`(화면의 단계, 2~21), 끄려면 `off`, 다시 무작위는 `random`.
 */
internal fun Context.trialOliveStage(): Int? {
    val isDebug = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    val asked = Settings.Global.getString(contentResolver, "bitra_olive")
    if (!isDebug || asked == "off") return null
    return asked?.toIntOrNull()?.minus(1)?.coerceIn(1, LAST_STAGE) ?: (1..LAST_STAGE).random()
}
