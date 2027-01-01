package com.habittracker.bitra.feature.habitdetail

import org.junit.Assert.assertEquals
import org.junit.Test

class KoreanCopulaTest {
    @Test
    fun aWordWithAFinalConsonantKeepsTheLongForm() {
        assertEquals("오늘 3월 1일은 삼일절이에요.", "오늘 3월 1일은 삼일절이에요.".withKoreanCopula())
    }

    @Test
    fun aWordWithoutAFinalConsonantTakesTheShortForm() {
        assertEquals("오늘 12월 25일은 크리스마스예요.", "오늘 12월 25일은 크리스마스이에요.".withKoreanCopula())
    }

    @Test
    fun otherLanguagesStayAsTheyAre() {
        assertEquals("Today is December 25, Christmas.", "Today is December 25, Christmas.".withKoreanCopula())
    }
}
