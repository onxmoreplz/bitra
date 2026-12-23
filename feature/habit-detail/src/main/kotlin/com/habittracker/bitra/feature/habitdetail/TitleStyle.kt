package com.habittracker.bitra.feature.habitdetail

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle

/** 이름이 길면 글자를 줄여 윗부분이 넘치지 않게 한다 (2026-12-17). 글자 수 구간별로 한 단계씩 줄이고 세 줄까지 보인다 (서랍은 폭이 좁다, 2026-12-23). */
@Composable
internal fun titleStyleFor(length: Int): TextStyle {
    val base = MaterialTheme.typography.headlineMedium
    val scale = when {
        length <= TITLE_SHORT -> 1f
        length <= TITLE_MEDIUM -> TITLE_MEDIUM_SCALE
        else -> TITLE_LONG_SCALE
    }
    return if (scale == 1f) base else base.copy(fontSize = base.fontSize * scale, lineHeight = base.lineHeight * scale)
}

internal const val TITLE_MAX_LINES = 3
private const val TITLE_SHORT = 8
private const val TITLE_MEDIUM = 14
private const val TITLE_MEDIUM_SCALE = 0.8f
private const val TITLE_LONG_SCALE = 0.64f
