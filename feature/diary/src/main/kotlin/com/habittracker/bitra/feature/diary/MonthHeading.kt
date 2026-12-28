package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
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
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * 종이 맨 위에 눌러 찍은 해와 달, 양옆의 달 넘기기 (2026-12-22: 화면 제목으로 옮겼다가 종이에 있는 편이 낫다는 요청으로 되돌림).
 * 화면 왼쪽 위의 뒤로 가기(선으로 그린 꺾쇠)와 헷갈리지 않게 달 넘기기는 옅은 동그라미 안의 채운 세모로 그린다.
 */
@Composable
internal fun MonthHeading(
    month: YearMonth,
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxWidth().padding(top = HeadingTop).height(HeadingHeight),
    ) {
        PaperStep(
            forward = false,
            description = stringResource(R.string.diary_previous_month),
            enabled = state.canGoPrevious,
            onClick = { onIntent(DiaryListIntent.PreviousMonth) },
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(HeadingWidth)) {
            Text(
                text = month.year.toString(),
                style = MaterialTheme.typography.labelMedium.copy(
                    shadow = Pressed,
                    letterSpacing = YearSpacing,
                    fontSize = YearSize,
                    lineHeight = YearLine,
                ),
                color = PressSoft,
            )
            Text(
                text = month.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()),
                style = MaterialTheme.typography.titleLarge.copy(
                    shadow = Pressed,
                    fontSize = MonthSize,
                    lineHeight = MonthLine,
                ),
                color = PressInk,
                maxLines = 1,
            )
        }
        PaperStep(
            forward = true,
            description = stringResource(R.string.diary_next_month),
            enabled = state.canGoNext,
            onClick = { onIntent(DiaryListIntent.NextMonth) },
        )
    }
}

/** 종이 위의 넘기기: 옅은 동그라미 안의 채운 세모. 달력의 달과 글 화면의 앞뒤 글에 쓴다. */
@Composable
internal fun PaperStep(forward: Boolean, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = StepTouch, height = HeadingHeight)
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

private val HeadingTop = 6.dp
private val HeadingHeight = 38.dp
private val HeadingWidth = 112.dp
private val YearSize = 10.textDp
private val YearLine = 13.textDp
private val MonthSize = 18.textDp
private val MonthLine = 22.textDp
private val YearSpacing = 1.5.textDp
private val StepTouch = 48.dp
private val StepRadius = 11.dp
private val StepFill = Color(0x14523A22)
private val TriangleHalf = 3.1.dp
private val TriangleRound = 1.4.dp
private const val TRIANGLE_DEPTH = 0.75f
private const val TRIANGLE_SHIFT = 0.17f
private const val DISABLED_ALPHA = 0.35f
