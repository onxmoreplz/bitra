package com.habittracker.bitra

import android.app.Activity
import android.content.Intent
import android.os.Process
import com.habittracker.bitra.core.designsystem.theme.FontLanguage

/**
 * 앱이 떠 있는 동안 글꼴이 다른 언어로 바뀌었으면 앱을 새로 시작한다 ([FontLanguage]). 새로 시작했으면 true.
 * 휴대폰 설정에서 언어를 바꾸고 돌아올 때 한 번만 일어난다. 열려던 곳(초대 링크·위젯)은 그대로 넘긴다.
 */
internal fun Activity.restartForNewFonts(): Boolean {
    val changed = FontLanguage.of(resources.configuration.locales[0]) != FontLanguage.atStart
    // 새로 시작했는데도 다르면 그대로 연다: 되풀이하느니 글꼴이 섞이는 편이 낫다
    if (!changed || intent.getBooleanExtra(EXTRA_RESTARTED, false)) return false
    startActivity(
        Intent(intent)
            .setComponent(componentName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            .putExtra(EXTRA_RESTARTED, true),
    )
    Process.killProcess(Process.myPid())
    return true
}

private const val EXTRA_RESTARTED = "com.habittracker.bitra.RESTARTED_FOR_FONTS"
