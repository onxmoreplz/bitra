package com.habittracker.bitra.feature.habitdetail

/** "크리스마스이에요"처럼 받침 없는 말 뒤에 온 "이에요"를 "예요"로 고친다. 한글이 아니면 그대로다. */
internal fun String.withKoreanCopula(): String = CopulaAfterHangul.replace(this) { match ->
    val (last) = match.destructured
    val hasFinal = (last.single() - FIRST_SYLLABLE) % FINALS != 0
    if (hasFinal) match.value else last + "예요"
}

private val CopulaAfterHangul = Regex("([가-힣])이에요")
private const val FIRST_SYLLABLE = '가'

/** 한글 한 글자에서 받침 자리에 올 수 있는 것의 수 (없음 포함). */
private const val FINALS = 28
