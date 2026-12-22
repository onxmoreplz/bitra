package com.habittracker.bitra.feature.diary

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 화면 제목 자리의 "2026년 12월" 과 양옆의 달 넘기기 (2026-12-22 요청). 맨 왼쪽의 뒤로 가기(선으로 그린 꺾쇠)와 헷갈리지 않게
 * 달 넘기기는 제목에 바로 붙인 옅은 동그라미 안의 채운 세모로 그린다.
 */
@Composable
internal fun MonthTitle(
    month: YearMonth,
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = Locale.getDefault()
    val label = remember(month, locale) {
        month.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "yMMMM"), locale))
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        MonthStep(
            forward = false,
            description = stringResource(R.string.diary_previous_month),
            enabled = state.canGoPrevious,
            onClick = { onIntent(DiaryListIntent.PreviousMonth) },
        )
        Text(text = label, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        MonthStep(
            forward = true,
            description = stringResource(R.string.diary_next_month),
            enabled = state.canGoNext,
            onClick = { onIntent(DiaryListIntent.NextMonth) },
        )
    }
}

@Composable
private fun MonthStep(forward: Boolean, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(StepTouch)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .drawBehind { drawStep(forward) },
    )
}

private fun DrawScope.drawStep(forward: Boolean) {
    drawCircle(StepFill, radius = StepRadius.toPx())
    val half = TriangleHalf.toPx()
    val tip = if (forward) half else -half
    // 세모의 무게중심이 동그라미 가운데에 오게 한다
    val shift = tip * TRIANGLE_SHIFT
    val path = Path().apply {
        moveTo(center.x + tip * TRIANGLE_DEPTH + shift, center.y)
        lineTo(center.x - tip * TRIANGLE_DEPTH + shift, center.y - half)
        lineTo(center.x - tip * TRIANGLE_DEPTH + shift, center.y + half)
        close()
    }
    drawPath(path, WalnutInk)
    drawPath(path, WalnutInk, style = Stroke(width = TriangleRound.toPx(), join = StrokeJoin.Round))
}

private val StepTouch = 48.dp
private val StepRadius = 13.dp
private val StepFill = Color(0xFFF2EEE8)
private val TriangleHalf = 3.6.dp
private val TriangleRound = 1.6.dp
private const val TRIANGLE_DEPTH = 0.75f
private const val TRIANGLE_SHIFT = 0.17f
private const val DISABLED_ALPHA = 0.35f
