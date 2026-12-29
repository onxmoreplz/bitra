package com.habittracker.bitra.core.designsystem.theme

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class FontLanguageTest {

    private fun of(tag: String) = FontLanguage.of(Locale.forLanguageTag(tag))

    @Test
    fun languagesWithoutTheirOwnFontsShareTheKoreanOnes() =
        assertEquals(setOf(FontLanguage.Korean), setOf(of("ko-KR"), of("en-US"), of("es-MX"), of("fr")))

    @Test
    fun japaneseHasItsOwnFonts() = assertEquals(FontLanguage.Japanese, of("ja-JP"))

    @Test
    fun chineseIsToldApartByScriptThenRegion() {
        val simplified = setOf(of("zh"), of("zh-CN"), of("zh-Hans-HK"))
        val traditional = setOf(of("zh-TW"), of("zh-HK"), of("zh-Hant"), of("zh-Hant-CN"))
        assertEquals(setOf(FontLanguage.SimplifiedChinese), simplified)
        assertEquals(setOf(FontLanguage.TraditionalChinese), traditional)
    }
}
