package com.habittracker.bitra.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.habittracker.bitra.core.designsystem.R

private const val HUNDRED = 100
private const val TEN = 10
private const val TEENS_FROM = 11
private const val TEENS_TO = 13
private const val LAST_SPECIAL_DIGIT = 3

/**
 * 영어 서수 접미사 번호: 0 은 th, 1 은 st, 2 는 nd, 3 은 rd (`bead_ordinal_suffixes` 의 순서).
 * 11·12·13 은 예외로 th 다 (11th, 12th, 13th). 한국어 문자열은 네 칸이 모두 비어 있다.
 * 문자열 리소스의 plurals 는 서수를 지원하지 않아 코드로 고른다.
 */
internal fun ordinalSuffixIndex(number: Int): Int {
    if (number % HUNDRED in TEENS_FROM..TEENS_TO) return 0
    val digit = number % TEN
    return if (digit in 1..LAST_SPECIAL_DIGIT) digit else 0
}

/** "35번째 구슬" (영어 "35th bead"). */
@Composable
fun beadOrdinalText(number: Int): String {
    val suffixes = stringArrayResource(R.array.bead_ordinal_suffixes)
    return stringResource(R.string.bead_ordinal, "$number${suffixes[ordinalSuffixIndex(number)]}")
}
