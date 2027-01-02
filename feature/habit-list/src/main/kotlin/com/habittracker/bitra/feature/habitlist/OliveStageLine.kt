package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones

/**
 * 첫 묘목에서 다 자란 나무까지의 가는 선과 지금 자리의 점 (2027-01-02 사용자 시안, 올리브 가지를 바꿈).
 * [position] 은 0 에서 1 이고 그리기 단계에서만 읽는다 (CMP-03).
 */
@Composable
internal fun OliveStageLine(position: () -> Float, modifier: Modifier = Modifier) {
    val rest = Ahead.now
    val done = Walked.now
    val here = Here.now
    Canvas(modifier = modifier.widthIn(max = LineWidth).fillMaxWidth().height(DotSize)) {
        val dot = DotSize.toPx() / 2
        val y = size.height / 2
        val from = Offset(dot, y)
        val at = Offset(dot + (size.width - dot * 2) * position().coerceIn(0f, 1f), y)
        val stroke = LineStroke.toPx()
        drawLine(rest, from, Offset(size.width - dot, y), stroke, StrokeCap.Round)
        drawLine(done, from, at, stroke, StrokeCap.Round)
        drawCircle(here, radius = dot, center = at)
    }
}

private val LineWidth = 280.dp
private val LineStroke = 2.dp
private val DotSize = 10.dp
private val Ahead = DayNight(Color(0xFFE6E2DB), NightTones.Line)
private val Walked = DayNight(Color(0xFFB4AA9D), NightTones.Quiet)
private val Here = DayNight(Color(0xFF9C9082), NightTones.Ink)
