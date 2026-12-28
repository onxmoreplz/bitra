package com.habittracker.bitra.core.designsystem.component

import org.junit.Assert.assertEquals
import org.junit.Test

class KeepWordsTest {

    private fun String.shown() = keepWords().replace(WORD_JOINER, '~')

    @Test
    fun syllablesOfAWordAreJoinedButWordsAreNot() = assertEquals("다~시 로~그~인~할 때", "다시 로그인할 때".shown())

    @Test
    fun numbersAndLatinStayWithTheirParticles() = assertEquals("병 1~개~에 Plus~를", "병 1개에 Plus를".shown())

    @Test
    fun lineBreaksWrittenByHandStay() = assertEquals("됐~어~요~.\n연~결", "됐어요.\n연결".shown())

    @Test
    fun textWithoutKoreanIsUntouched() = assertEquals("Sign in again.", "Sign in again.".shown())
}
