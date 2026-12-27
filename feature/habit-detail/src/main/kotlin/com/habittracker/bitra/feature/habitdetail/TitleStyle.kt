package com.habittracker.bitra.feature.habitdetail

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import com.habittracker.bitra.core.designsystem.theme.textDp

/**
 * 이름이 길면 글자를 조금씩 줄인다 (2026-12-17). 폰에서 15자까지는 큰 글자로 한 줄이고,
 * 가장 긴 이름(30자)은 두 줄이 된다 (2026-12-28, 벽 폭을 다 쓰게 되어 전보다 덜 줄인다).
 */
@Composable
internal fun titleStyleFor(length: Int): TextStyle {
    val scale = when {
        length <= TITLE_SHORT -> 1f
        length <= TITLE_MEDIUM -> TITLE_MEDIUM_SCALE
        else -> TITLE_LONG_SCALE
    }
    return MaterialTheme.typography.titleLarge.copy(fontSize = TitleSize * scale, lineHeight = TitleLine * scale)
}

internal const val TITLE_MAX_LINES = 2
private val TitleSize = 23.textDp
private val TitleLine = 32.textDp
private const val TITLE_SHORT = 15
private const val TITLE_MEDIUM = 18
private const val TITLE_MEDIUM_SCALE = 0.87f
private const val TITLE_LONG_SCALE = 0.8f
