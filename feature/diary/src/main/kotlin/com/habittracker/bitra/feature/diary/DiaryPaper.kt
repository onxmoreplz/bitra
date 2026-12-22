package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

// 다이어리 화면의 종이와 잉크 (2026-12-22 사진 시안): 활판으로 눌러 찍은 흑연색 글자.
internal val WalnutInk = Color(0xFF4A3828)
internal val PressInk = Color(0xFF3B3733)
internal val PressFaint = Color(0xFFA9A49C)
internal val PressSoft = Color(0xFF77716A)

/** 종이에 눌린 글자: 아래쪽 가장자리에 빛이 걸린다. */
internal val Pressed = Shadow(color = Color.White, offset = Offset(0f, 1.6f), blurRadius = 0.6f)

/**
 * 받침에 꽂힌 종이의 치수(dp). `scripts/diary/render_diary_desk.py` 가 그림을 만들 때 출력하는 값과 같다.
 * 종이와 받침은 같은 자리에서 찍어 (0, 0) 에 그대로 겹치고 글자는 [paperLeft]·[paperTop] 부터 놓는다.
 */
@Immutable
internal data class DeskSize(
    val width: Dp,
    val height: Dp,
    val paperLeft: Dp,
    val paperTop: Dp,
    val paperWidth: Dp,
    /** 받침에 가리지 않고 보이는 종이 높이. */
    val paperHeight: Dp,
)

/**
 * 나무 받침에 꽂힌 종이. [content] 는 종이 위에 놓인다. 그림과 글자가 어긋나지 않게 장면 전체를 한 배율로 줄이고
 * (폭이 좁은 기기, 높이가 모자라면 [fit] 만큼 더), 종이 크기가 정해져 있어 글자 확대는 [MAX_PAPER_FONT_SCALE] 까지만 받는다.
 */
@Composable
internal fun PaperOnStand(
    card: ImageBitmap,
    stand: ImageBitmap,
    desk: DeskSize,
    modifier: Modifier = Modifier,
    fit: Float = 1f,
    content: @Composable BoxScope.() -> Unit,
) {
    BoxWithConstraints(contentAlignment = Alignment.TopCenter, modifier = modifier.fillMaxWidth()) {
        val scale = (maxWidth / desk.width).coerceAtMost(1f) * fit
        val base = LocalDensity.current
        val density = Density(base.density * scale, base.fontScale.coerceAtMost(MAX_PAPER_FONT_SCALE))
        CompositionLocalProvider(LocalDensity provides density) {
            Box(
                modifier = Modifier
                    .size(desk.width, desk.height)
                    .drawWithContent {
                        val unit = size.width / card.width
                        drawAt(card, top = 0f, unit = unit)
                        drawContent()
                        drawAt(stand, top = 0f, unit = unit)
                    },
            ) {
                Box(
                    modifier = Modifier
                        .offset(desk.paperLeft, desk.paperTop)
                        .size(desk.paperWidth, desk.paperHeight),
                    content = content,
                )
            }
        }
    }
}

private fun DrawScope.drawAt(image: ImageBitmap, top: Float, unit: Float) =
    drawImage(
        image = image,
        dstOffset = IntOffset(0, top.roundToInt()),
        dstSize = IntSize((image.width * unit).roundToInt(), (image.height * unit).roundToInt()),
        filterQuality = FilterQuality.Medium,
    )

/**
 * 달력과 책이 놓인 나무 책상. 결이 가로라 아래로는 뒤집어 이어 붙이고, 왼쪽 위 창빛이 오른쪽 아래로 갈수록 옅어진다.
 * 목록처럼 스크롤하는 화면은 [scrolled] 만큼 책상도 함께 올려 물건이 미끄러져 보이지 않게 한다.
 */
internal fun Modifier.onDesk(wood: ImageBitmap, scrolled: () -> Int = { 0 }): Modifier = drawBehind {
    val width = maxOf(size.width, DeskWidth.toPx())
    val height = (width * wood.height / wood.width).roundToInt()
    val top = -scrolled()
    var row = 0
    while (top + row * height < size.height) {
        val y = top + row * height
        scale(scaleX = 1f, scaleY = if (row % 2 == 0) 1f else -1f, pivot = Offset(0f, y + height / 2f)) {
            drawImage(wood, dstOffset = IntOffset(0, y), dstSize = IntSize(width.roundToInt(), height))
        }
        row++
    }
    drawRect(Brush.linearGradient(WindowLight, start = Offset.Zero, end = Offset(size.width, size.height)))
}

private val DeskWidth = 412.dp
private val WindowLight = listOf(Color(0x1FFFF6E6), Color(0x00FFF6E6), Color(0x24190D04))
internal const val MAX_PAPER_FONT_SCALE = 1.1f
