package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.random.Random

// 월 달력의 판과 칩을 그린다 (2026-12-14 시안 "월별 조회", 담백하게 덜어낸 판).
// 칩은 매트한 원판 하나와 위쪽의 작은 나무 못, 그리고 칩 아래 부드러운 그림자(Modifier.shadow)뿐이다.

/** 판 위쪽은 빛을 받아 밝고 아래쪽은 살짝 그늘진다. */
internal fun DrawScope.drawBoardShade() {
    drawRect(brush = Brush.verticalGradient(listOf(BoardLightTop, Color.Transparent, BoardShadeBottom)))
    drawBoardBevel()
}

/** 연 보기 판과 같은 가장자리 모따기: 왼쪽 위는 밝고 오른쪽 아래는 어두우며, 맨 바깥에 가는 선을 둔다 (2026-12-14). */
private fun DrawScope.drawBoardBevel() {
    val width = BOARD_BEVEL.toPx()
    val corner = CornerRadius(BOARD_RADIUS.toPx())
    drawRoundRect(
        Brush.linearGradient(
            0f to MonthBevelLight,
            BEVEL_CLEAR_FROM to Color.Transparent,
            BEVEL_CLEAR_TO to Color.Transparent,
            1f to MonthBevelDark,
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        topLeft = Offset(width / 2, width / 2),
        size = Size(size.width - width, size.height - width),
        cornerRadius = corner,
        style = Stroke(width = width),
    )
    val hair = HAIRLINE.toPx()
    drawRoundRect(
        MonthHairline,
        topLeft = Offset(hair / 2, hair / 2),
        size = Size(size.width - hair, size.height - hair),
        cornerRadius = corner,
        style = Stroke(width = hair),
    )
}

private val BOARD_BEVEL = 2.dp
private val HAIRLINE = 0.75.dp
private val BOARD_RADIUS = 10.dp
private const val BEVEL_CLEAR_FROM = 0.38f
private const val BEVEL_CLEAR_TO = 0.62f
private val MonthBevelLight = Color(0xCCFFFBF0)
private val MonthBevelDark = Color(0x40604830)
private val MonthHairline = Color(0x2E604830)

/**
 * 칩 원판 (실사화): 아래로 두께가 보이는 옆면, 왼쪽 위가 밝은 윗면, 날짜마다 다른 나뭇결, 왼쪽 위 광택, 가장자리 림.
 * [seed] 로 결을 날짜마다 다르게 한다.
 */
internal fun DrawScope.drawChipDisc(tone: ChipTone, seed: Int) {
    val radius = size.minDimension / 2
    drawCircle(color = tone.side, radius = radius, center = Offset(center.x, center.y + THICKNESS.toPx()))
    val light = Offset(center.x - radius * LIGHT_SHIFT, center.y - radius * LIGHT_SHIFT)
    drawCircle(
        brush = Brush.radialGradient(listOf(tone.top, tone.bottom), center = light, radius = radius * FACE_REACH),
        radius = radius,
    )
    clipPath(Path().apply { addOval(Rect(center, radius)) }) {
        drawGrain(tone, seed, radius)
        drawSheen(radius, if (tone == ChipTone.Walnut) GLOSS_ALPHA else SHEEN_ALPHA)
        drawEdgeShade(radius)
    }
    drawRim(tone, radius)
}

private fun DrawScope.drawGrain(tone: ChipTone, seed: Int, radius: Float) {
    val random = Random(seed)
    val step = radius * 2 / GRAIN_LINES
    for (line in 0 until GRAIN_LINES) {
        val y = center.y - radius + step * (line + random.nextFloat())
        val bend = (random.nextFloat() - HALF) * radius * GRAIN_BEND
        val path = Path().apply {
            moveTo(center.x - radius, y)
            quadraticTo(center.x, y + bend, center.x + radius, y + bend * HALF)
        }
        drawPath(
            path = path,
            color = tone.grain.copy(alpha = GRAIN_ALPHA * (HALF + random.nextFloat())),
            style = Stroke(width = (GRAIN_WIDTH * (HALF + random.nextFloat())).dp.toPx()),
        )
    }
}

private fun DrawScope.drawSheen(radius: Float, alpha: Float) {
    val spot = Offset(center.x - radius * SHEEN_SHIFT_X, center.y - radius * SHEEN_SHIFT_Y)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = alpha), Color.Transparent),
            center = spot,
            radius = radius * SHEEN_REACH,
        ),
        radius = radius,
    )
}

private fun DrawScope.drawEdgeShade(radius: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(0f to Color.Transparent, EDGE_FROM to Color.Transparent, 1f to EdgeShade),
            center = center,
            radius = radius,
        ),
        radius = radius,
    )
}

/** 가장자리 림: 왼쪽 위는 빛을 받아 밝고 오른쪽 아래는 어둡다. */
private fun DrawScope.drawRim(tone: ChipTone, radius: Float) {
    val width = RIM_WIDTH.toPx()
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = RIM_LIGHT), Color.Transparent, tone.edge),
            start = Offset(center.x - radius, center.y - radius),
            end = Offset(center.x + radius, center.y + radius),
        ),
        radius = radius - width / 2,
        style = Stroke(width = width),
    )
}

/** 칩 위쪽에 박힌 나무 못: 칩에 닿는 곳의 접촉 그림자, 둥근 원통(양옆이 어둡고 왼쪽이 밝다), 윗면 광택. */
internal fun DrawScope.drawChipPeg(tone: ChipTone) {
    val width = PEG_WIDTH.toPx()
    val height = PEG_HEIGHT.toPx()
    val left = center.x - width / 2
    val top = center.y - size.minDimension / 2 - PEG_RISE.toPx()
    val dark = lerp(tone.pegShade, Color.Black, PEG_DARKEN)
    drawOval(
        color = PegShadow,
        topLeft = Offset(left - width * PEG_FOOT, top + height - PEG_FOOT_RISE.toPx()),
        size = Size(width * (1 + 2 * PEG_FOOT), PEG_FOOT_HEIGHT.toPx()),
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(
            colorStops = arrayOf(0f to tone.pegShade, PEG_LIGHT_AT to tone.peg, 1f to dark),
            startX = left,
            endX = left + width,
        ),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(width / 2),
    )
    drawOval(
        color = Color.White.copy(alpha = PEG_GLINT),
        topLeft = Offset(left + width * PEG_GLINT_X, top + PEG_GLINT_Y.toPx()),
        size = Size(width * PEG_GLINT_WIDTH, PEG_GLINT_HEIGHT.toPx()),
    )
}

/**
 * 판의 두께: 판 바로 아래에 어두운 갈색 띠를 아주 얇게 깔아, 판 아래 가장자리에 미세한 옆면이 보이게 한다.
 * 월 보기와 연 보기 판이 함께 쓴다 ([corner] 는 판의 둥근 모서리 반지름).
 */
internal fun Modifier.boardThickness(corner: Dp): Modifier = drawBehind {
    drawRoundRect(
        color = BoardEdge,
        topLeft = Offset(0f, BOARD_THICKNESS.toPx()),
        size = size,
        cornerRadius = CornerRadius(corner.toPx()),
    )
}

private const val HALF = 0.5f
private const val LIGHT_SHIFT = 0.45f
private const val FACE_REACH = 1.9f
private const val GRAIN_LINES = 9
private const val GRAIN_BEND = 0.5f
private const val GRAIN_ALPHA = 0.12f
private const val GRAIN_WIDTH = 0.9f
private const val SHEEN_SHIFT_X = 0.32f
private const val SHEEN_SHIFT_Y = 0.42f
private const val SHEEN_REACH = 0.85f
private const val SHEEN_ALPHA = 0.24f
private const val GLOSS_ALPHA = 0.42f
private const val EDGE_FROM = 0.78f
private const val RIM_LIGHT = 0.45f
private const val PEG_DARKEN = 0.3f
private const val PEG_FOOT = 0.35f
private const val PEG_LIGHT_AT = 0.3f
private const val PEG_GLINT = 0.4f
private const val PEG_GLINT_X = 0.2f
private const val PEG_GLINT_WIDTH = 0.5f
private val THICKNESS = 0.8f.dp
private val RIM_WIDTH = 1.2f.dp
private val PEG_FOOT_RISE = 1.5f.dp
private val PEG_FOOT_HEIGHT = 3.dp
private val PEG_GLINT_Y = 0.6f.dp
private val PEG_GLINT_HEIGHT = 2.dp
private val EdgeShade = Color(0xFF2A1C10).copy(alpha = 0.22f)
private val PEG_WIDTH = 6.dp
private val PEG_HEIGHT = 14.dp
private val PEG_RISE = 10.5f.dp
/** 지금 보는 날: 연 보기와 같이 칸 전체 뒤에 은은한 원목색 영역을 깐다 (테두리 원은 쓰지 않는다). */
internal fun DrawScope.drawSelectionArea() {
    drawRoundRect(color = SelectionArea, cornerRadius = CornerRadius(SELECTION_CORNER.toPx()))
}

private val SELECTION_CORNER = 14.dp
private val SelectionArea = Color(0x3A8B6A50)
private val BOARD_THICKNESS = 1.5f.dp
internal val ShadowInk = Color(0xFF2A1C10)
private val PegShadow = Color(0xFF2A1C10).copy(alpha = 0.35f)
private val BoardEdge = Color(0xFF5A3B22).copy(alpha = 0.5f)
private val BoardLightTop = Color.White.copy(alpha = 0.08f)
private val BoardShadeBottom = Color(0xFF2A1C10).copy(alpha = 0.08f)
