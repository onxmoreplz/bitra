package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// 월 달력의 판과 구슬을 그린다. 판은 무광, 구슬은 둥글게: 짧고 옅은 그림자만 쓴다.

/** 판 가장자리: 위에서 비추는 빛(위는 밝고 아래는 어둡게)과 윗변의 밝은 선, 바깥에 가는 어두운 선. */
internal fun DrawScope.drawBoardEdge() {
    drawRect(brush = Brush.verticalGradient(listOf(BoardLightTop, Color.Transparent, BoardShadeBottom)))
    drawLine(
        color = BoardHighlight,
        start = Offset(BOARD_CORNER_PX.dp.toPx(), 1.dp.toPx()),
        end = Offset(size.width - BOARD_CORNER_PX.dp.toPx(), 1.dp.toPx()),
        strokeWidth = 1.dp.toPx(),
    )
    val stroke = 1.dp.toPx()
    drawRoundRect(
        color = EdgeLine,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = size.copy(width = size.width - stroke, height = size.height - stroke),
        cornerRadius = CornerRadius(BOARD_CORNER_PX.dp.toPx()),
        style = Stroke(width = stroke),
    )
}

/**
 * 담은 날: 판에 판 홈 위에 구슬이 얹혀 있다. 구슬은 모두 같은 나무(나뭇결 사진을 구슬 모양으로 오려 쓴다)이고,
 * 날짜마다 사진의 다른 자리를 써서 결이 조금씩 다르다. 왼쪽 위는 밝고 가장자리는 어둡게 눌러 둥글어 보이게 한다.
 * 오른쪽 아래로 짧은 그림자. 고른 날은 진한 테.
 */
internal fun DrawScope.drawBeadInHole(wood: ImageBitmap, grainSeed: Int, selected: Boolean) {
    drawEngraved()
    val bead = size.minDimension / 2 * BEAD_SHARE
    val c = center - Offset(0f, BEAD_LIFT.toPx())
    val shadowAt = c + Offset(SHADOW_X.toPx(), SHADOW_Y.toPx())
    drawCircle(color = ShadowInk.copy(alpha = SHADOW_ALPHA), radius = bead, center = shadowAt)
    val face = Path().apply { addOval(Rect(c, bead)) }
    val src = (bead * 2 * GRAIN_SCALE).toInt().coerceAtMost(wood.width)
    val ox = (grainSeed * GRAIN_STEP_X) % (wood.width - src).coerceAtLeast(1)
    val oy = (grainSeed * GRAIN_STEP_Y) % (wood.height - src).coerceAtLeast(1)
    clipPath(face) {
        drawImage(
            image = wood,
            srcOffset = IntOffset(ox, oy),
            srcSize = IntSize(src, src),
            dstOffset = IntOffset((c.x - bead).toInt(), (c.y - bead).toInt()),
            dstSize = IntSize((bead * 2).toInt(), (bead * 2).toInt()),
        )
        drawRect(color = BeadCream)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = HIGHLIGHT_ALPHA), Color.Transparent, BeadRim),
                center = c - Offset(bead * LIGHT_SHIFT_X, bead * LIGHT_SHIFT_Y),
                radius = bead * LIGHT_REACH,
            ),
            radius = bead,
            center = c,
        )
    }
    if (selected) {
        val ring = size.minDimension / 2 - 1.dp.toPx()
        drawCircle(color = SelectedLine, radius = ring, style = Stroke(width = SELECT_BORDER.toPx()))
    }
}

/** 지났는데 담지 않은 날: 조각이 빠진 자리로 판을 살짝 판 홈. 위쪽 안쪽에 그늘, 아래쪽에 옅은 빛만 있다. */
internal fun DrawScope.drawEngraved() {
    val r = size.minDimension / 2
    val rim = ENGRAVE_RIM.toPx()
    drawCircle(color = EngraveFill, radius = r)
    drawCircle(
        brush = Brush.verticalGradient(listOf(EngraveShade, Color.Transparent, EngraveLight)),
        radius = r - rim / 2,
        style = Stroke(width = rim),
    )
}

/** 오늘 표시: 아직 담지 않은 오늘만 홈 위에 진한 테를 두른다. */
internal fun DrawScope.drawTodayMark() {
    val r = size.minDimension / 2
    drawCircle(
        color = BoardInk.copy(alpha = TODAY_ALPHA),
        radius = r - 1.dp.toPx(),
        style = Stroke(width = TODAY_RING.toPx()),
    )
}

internal const val BOARD_CORNER_PX = 6
private const val SHADOW_ALPHA = 0.26f
private const val BEAD_SHARE = 0.86f
private const val GRAIN_SCALE = 1.1f
private const val GRAIN_STEP_X = 53
private const val GRAIN_STEP_Y = 97
private const val HIGHLIGHT_ALPHA = 0.35f
private const val LIGHT_SHIFT_X = 0.35f
private const val LIGHT_SHIFT_Y = 0.4f
private const val LIGHT_REACH = 1.7f
private val BEAD_LIFT = 1.dp
private val SHADOW_X = 1.5f.dp
private val SHADOW_Y = 2.5f.dp
private const val TODAY_ALPHA = 0.75f
private val ENGRAVE_RIM = 2.dp
private val EngraveFill = Color(0xFF2A1C10).copy(alpha = 0.05f)
private val EngraveShade = Color(0xFF2A1C10).copy(alpha = 0.16f)
private val EngraveLight = Color.White.copy(alpha = 0.28f)
private val SELECT_BORDER = 2.dp
private val TODAY_RING = 1.5f.dp
internal val BoardInk = Color(0xFF3E2C1E)
internal val ShadowInk = Color(0xFF2A1C10)
private val EdgeLine = Color(0xFF2A1C10).copy(alpha = 0.18f)
private val BoardLightTop = Color.White.copy(alpha = 0.1f)
private val BoardShadeBottom = Color(0xFF2A1C10).copy(alpha = 0.09f)
private val BoardHighlight = Color.White.copy(alpha = 0.3f)
private val BeadCream = Color(0xFFFFF1D6).copy(alpha = 0.3f)
private val BeadRim = Color(0xFF6B4524).copy(alpha = 0.34f)
private val SelectedLine = Color(0xFF5B4330)
