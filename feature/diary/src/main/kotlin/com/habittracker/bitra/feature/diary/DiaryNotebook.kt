package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 점 노트 한 장 (2026-12-21 시안 "일기 작성"): 따뜻한 흰 종이에 아주 옅은 점 격자, 왼쪽은 제본 띠와 고무줄,
 * 오른쪽·아래로 표지가 얇게 비친다. 노트 밖으로는 부드러운 그림자가 퍼진다.
 * 본문 줄 밑에 깔리는 점선은 [dashedRules] 로 그린다.
 */
@Composable
internal fun DiaryNotebook(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = NotebookElevation,
                shape = NotebookShape,
                ambientColor = NotebookAmbient,
                spotColor = NotebookSpot,
            )
            .clip(NotebookShape)
            // 표지(오른쪽·아래로 얇게 보임)
            .background(Brush.horizontalGradient(listOf(CoverLight, CoverDark)))
            .padding(end = CoverEdge, bottom = CoverEdge),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(PageShape)
                .background(Brush.verticalGradient(listOf(PageTop, PageBottom)))
                .drawBehind {
                    drawDots()
                    drawSpine()
                }
                .padding(start = SpineWidth + TextStart, end = TextEnd, top = TextTop, bottom = TextBottom),
            content = content,
        )
    }
}

/** 본문 칸 뒤에 줄 높이마다 가는 점선을 깐다. [lineHeight] 는 글 한 줄의 높이(px). */
internal fun DrawScope.dashedRules(lineHeight: Float, lift: Float) {
    var y = lineHeight - lift
    val dash = PathEffect.dashPathEffect(floatArrayOf(DASH * density, DASH_GAP * density))
    while (y < size.height) {
        drawLine(RuleDash, Offset(0f, y), Offset(size.width, y), strokeWidth = density, pathEffect = dash)
        y += lineHeight
    }
}

private fun DrawScope.drawDots() {
    val step = DotStep.toPx()
    val points = ArrayList<Offset>()
    var y = step
    while (y < size.height) {
        var x = SpineWidth.toPx() + step
        while (x < size.width - step) {
            points += Offset(x, y)
            x += step
        }
        y += step
    }
    drawPoints(points, PointMode.Points, DotInk, strokeWidth = DotRadius.toPx() * 2, cap = StrokeCap.Round)
}

/** 왼쪽 제본 띠: 안쪽으로 갈수록 어두워지는 접힘, 홈, 위쪽에 걸린 고무줄. */
private fun DrawScope.drawSpine() {
    val width = SpineWidth.toPx()
    drawRect(
        Brush.horizontalGradient(
            listOf(SpineEdge, SpineMid, PageTop.copy(alpha = 0f)),
            startX = 0f,
            endX = width * SPINE_FADE,
        ),
        size = Size(width * SPINE_FADE, size.height),
    )
    val groove = width * GROOVE_AT
    drawLine(GrooveInk, Offset(groove, 0f), Offset(groove, size.height), strokeWidth = density)
    drawLine(GrooveLight, Offset(groove + density, 0f), Offset(groove + density, size.height), strokeWidth = density)
    // 고무줄: 세로 띠 하나와 그 위의 밝은 선
    val bandX = width * BAND_AT
    val bandTop = BandTop.toPx()
    val bandHeight = BandHeight.toPx()
    drawRoundRect(
        BandInk,
        topLeft = Offset(bandX, bandTop),
        size = Size(BandWidth.toPx(), bandHeight),
        cornerRadius = CornerRadius(BandWidth.toPx() / 2),
    )
    val shineX = bandX + density
    drawLine(BandShine, Offset(shineX, bandTop + density), Offset(shineX, bandTop + bandHeight - density), density)
}

private val NotebookShape = RoundedCornerShape(topStart = 3.dp, topEnd = 16.dp, bottomStart = 3.dp, bottomEnd = 16.dp)
private val PageShape = RoundedCornerShape(topStart = 3.dp, topEnd = 12.dp, bottomStart = 3.dp, bottomEnd = 12.dp)
private val NotebookElevation = 14.dp
private val NotebookAmbient = Color(0x38000000)
private val NotebookSpot = Color(0x4D000000)
private val CoverEdge = 5.dp
private val SpineWidth: Dp = 30.dp
private val TextStart = 10.dp
private val TextEnd = 22.dp
private val TextTop = 22.dp
private val TextBottom = 14.dp
private val DotStep = 7.dp
private val DotRadius = 0.6.dp
private val BandTop = 34.dp
private val BandHeight = 64.dp
private val BandWidth = 4.dp
private const val SPINE_FADE = 1.0f
private const val GROOVE_AT = 0.62f
private const val BAND_AT = 0.30f
private const val DASH = 3f
private const val DASH_GAP = 3f
private val PageTop = Color(0xFFFCFAF4)
private val PageBottom = Color(0xFFF6F1E5)
private val CoverLight = Color(0xFFD8CFC2)
private val CoverDark = Color(0xFFBDB3A5)
private val DotInk = Color(0xFFD9D1C2)
private val RuleDash = Color(0xFFD6CCBB)
private val SpineEdge = Color(0xFFD7CCBC)
private val SpineMid = Color(0xFFEAE2D3)
private val GrooveInk = Color(0x1F000000)
private val GrooveLight = Color(0x99FFFFFF)
private val BandInk = Color(0xFFC9BEAE)
private val BandShine = Color(0x99FFFFFF)
