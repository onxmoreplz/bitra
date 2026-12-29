package com.habittracker.bitra.core.designsystem.theme

import java.util.Locale

/**
 * 글꼴 파일이 언어 폴더(`font-ja`·`font-zh`·`font-b+zh+Hant`)마다 다르다 (2026-12-29).
 * Compose 는 한 번 읽은 글꼴을 앱이 살아 있는 동안 기억하고 비우는 길을 주지 않는다. 그래서 앱을 켜 둔 채 휴대폰 언어를 바꾸면
 * 일본어 화면이 한국어 글꼴로 그려지고 한자만 기기 글꼴로 섞인다. 글꼴이 달라지는 언어로 바뀌었으면 앱을 새로 시작한다.
 */
enum class FontLanguage {
    Korean,
    Japanese,
    SimplifiedChinese,
    TraditionalChinese,
    ;

    companion object {
        /** 앱이 켜질 때의 글꼴. `Application.onCreate` 에서 정한다. */
        var atStart: FontLanguage = Korean

        /** [locale] 의 화면이 쓰는 글꼴. 한국어 글꼴은 라틴 글자도 담아 그 밖의 언어가 모두 쓴다. */
        fun of(locale: Locale): FontLanguage = when (locale.language) {
            "ja" -> Japanese
            "zh" -> if (locale.isTraditional()) TraditionalChinese else SimplifiedChinese
            else -> Korean
        }

        private fun Locale.isTraditional() = script == "Hant" || (script.isEmpty() && country in TraditionalRegions)

        private val TraditionalRegions = setOf("TW", "HK", "MO")
    }
}
