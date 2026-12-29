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
    fun japaneseBreaksOnlyAfterHiraganaOrPunctuation() =
        assertEquals("6~文~字~の|コ~ー~ド~を|入~力~、|次~へ", "6文字のコードを入力、次へ".phrases())

    @Test
    fun japanesePrefixStaysWithItsWord() = assertEquals("お~知~ら~せ~の|時~刻", "お知らせの時刻".phrases())

    /** 끊을 수 있는 자리를 | 로 보여 준다. */
    private fun String.phrases() = keepWords().replace(Regex("(?<=[^$WORD_JOINER])(?=[^$WORD_JOINER])"), "|")
        .replace(WORD_JOINER, '~')

    @Test
    fun textWithoutKoreanIsUntouched() = assertEquals("Sign in again.", "Sign in again.".shown())
}
