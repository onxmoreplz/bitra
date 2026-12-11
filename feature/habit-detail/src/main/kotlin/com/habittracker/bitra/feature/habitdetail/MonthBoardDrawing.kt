package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

// 월 달력의 판과 표시를 그린다 (2026-12-11 시안 "월별 조회").
// 칩 자체는 미리 그려 둔 그림(`ChipSprites`)을 돌려 쓰고, 여기서는 그림을 놓는 일과 오늘·고른 날 표시만 한다.

/** 판 위쪽은 빛을 받아 밝고 아래쪽은 그늘진다. */
internal fun DrawScope.drawBoardShade() {
    drawRect(brush = Brush.verticalGradient(listOf(BoardLightTop, Color.Transparent, BoardShadeBottom)))
}

/** 미리 그린 칩 한 장을 칩 자리(칸 가운데)에 놓는다. 그림 안의 칩 중심이 칸 가운데에 오게 한다. */
internal fun DrawScope.drawChipSprite(sprite: ChipSprite) {
    drawImage(
        image = sprite.image,
        dstOffset = IntOffset(
            (center.x - sprite.center.x).toInt(),
            (center.y - sprite.center.y).toInt(),
        ),
    )
}

/** 오늘 표시: 칩보다 한 칸 바깥에 진한 테를 두른다 (칩은 그대로 보인다). */
internal fun DrawScope.drawTodayRing() {
    val r = size.minDimension / 2 + RING_GAP.toPx()
    drawCircle(color = TodayInk, radius = r, style = Stroke(width = RING_WIDTH.toPx()))
}

/**
 * 지금 보고 있는 날: 칩 바깥 둘레에 구리색 테와 옅은 후광을 둘러, 오늘 테(짙은 선)와 겹쳐도 구분되게 한다.
 * 후광은 테 바깥쪽에서만 번지고 칩 위는 건드리지 않는다.
 */
internal fun DrawScope.drawSelectedMark() {
    val r = size.minDimension / 2
    val inner = r + SELECT_GAP.toPx()
    val outer = inner + HALO_REACH.toPx()
    val start = inner * HALO_START / outer
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0f to Color.Transparent,
                start to Color.Transparent,
                inner / outer to SelectInk.copy(alpha = HALO_ALPHA),
                1f to Color.Transparent,
            ),
            center = center,
            radius = outer,
        ),
        radius = outer,
    )
    drawCircle(color = SelectInk, radius = inner, style = Stroke(width = SELECT_WIDTH.toPx()))
}

private const val HALO_ALPHA = 0.28f
private const val HALO_START = 0.97f
private val RING_GAP = 2.8f.dp
private val RING_WIDTH = 1.8f.dp
private val SELECT_GAP = 5.dp
private val SELECT_WIDTH = 2.dp
private val HALO_REACH = 5.dp
internal val ShadowInk = Color(0xFF2A1C10)
private val TodayInk = Color(0xFF26231F)
private val SelectInk = Color(0xFFC07E5C)
private val BoardLightTop = Color.White.copy(alpha = 0.08f)
private val BoardShadeBottom = Color(0xFF2A1C10).copy(alpha = 0.1f)
