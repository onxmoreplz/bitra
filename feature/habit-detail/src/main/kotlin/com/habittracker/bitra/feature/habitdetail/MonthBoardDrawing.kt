package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

// 월 달력의 판과 칩을 그린다 (2026-12-11 시안 "월별 조회").
// 칩은 상아색 납작한 조각이고, 담은 날은 따뜻한 나무 구슬 모양 조각이다. 둘 다 위에 황동 핀이 박혀 있다.

/** 판 위쪽은 빛을 받아 밝고 아래쪽은 그늘진다. */
internal fun DrawScope.drawBoardShade() {
    drawRect(brush = Brush.verticalGradient(listOf(BoardLightTop, Color.Transparent, BoardShadeBottom)))
}

/** 상아색 칩. 아직 오지 않은 날([faded])은 조금 흐리게 가라앉는다. */
internal fun DrawScope.drawIvoryChip(faded: Boolean) {
    val r = size.minDimension / 2
    drawChipShadow(r)
    drawCircle(color = IvorySide, radius = r, center = center + Offset(0f, THICKNESS.toPx()))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(IvoryLight, IvoryBase, IvoryShade),
            center = center - Offset(r * LIGHT_SHIFT_X, r * LIGHT_SHIFT_Y),
            radius = r * LIGHT_REACH,
        ),
        radius = r,
    )
    if (faded) drawCircle(color = FadedVeil, radius = r)
    drawPin(Offset(center.x, center.y - r * PIN_OFFSET), r * PIN_RADIUS)
}

/**
 * 담은 날: 나뭇결 조각을 동그랗게 오려 쓴 따뜻한 나무 칩. 날짜마다 조각의 다른 자리를 써서 결이 조금씩 다르다.
 * 왼쪽 위는 밝고 가장자리는 어둡게 눌러 둥글어 보이게 하고, 위에 핀, 아래에 작은 황동 점이 있다.
 */
internal fun DrawScope.drawWoodChip(wood: ImageBitmap, grainSeed: Int) {
    val r = size.minDimension / 2
    drawChipShadow(r)
    val face = Path().apply { addOval(Rect(center, r)) }
    val side = (r * 2).toInt()
    val src = (side * GRAIN_SCALE).toInt().coerceIn(1, wood.width)
    val ox = (grainSeed * GRAIN_STEP_X) % (wood.width - src).coerceAtLeast(1)
    val oy = (grainSeed * GRAIN_STEP_Y) % (wood.height - src).coerceAtLeast(1)
    clipPath(face) {
        drawImage(
            image = wood,
            srcOffset = IntOffset(ox, oy),
            srcSize = IntSize(src, src),
            dstOffset = IntOffset((center.x - r).toInt(), (center.y - r).toInt()),
            dstSize = IntSize(side, side),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = HIGHLIGHT_ALPHA), Color.Transparent, WoodRim),
                center = center - Offset(r * LIGHT_SHIFT_X, r * LIGHT_SHIFT_Y),
                radius = r * LIGHT_REACH,
            ),
            radius = r,
        )
    }
    drawPin(Offset(center.x, center.y - r * PIN_OFFSET), r * PIN_RADIUS)
    drawPin(Offset(center.x, center.y + r * PIN_OFFSET), r * DOT_RADIUS)
}

/** 오늘 표시: 칩보다 한 칸 바깥에 진한 테를 두른다 (칩은 그대로 보인다). */
internal fun DrawScope.drawTodayRing() {
    val r = size.minDimension / 2 + RING_GAP.toPx()
    drawCircle(color = TodayInk, radius = r, style = Stroke(width = RING_WIDTH.toPx()))
}

/** 칩 아래로 번지는 옅은 그림자: 키운 반투명 원을 겹쳐 가장자리를 부드럽게 한다. */
private fun DrawScope.drawChipShadow(radius: Float) {
    val drop = Offset(SHADOW_X.toPx(), SHADOW_Y.toPx())
    for (layer in 1..SHADOW_LAYERS) {
        drawCircle(
            color = ShadowInk.copy(alpha = SHADOW_ALPHA / SHADOW_LAYERS),
            radius = radius + SHADOW_SPREAD.toPx() * layer / SHADOW_LAYERS,
            center = center + drop,
        )
    }
}

/** 황동 핀(또는 점): 아래에 짧은 그림자, 왼쪽 위에서 빛을 받는다. */
private fun DrawScope.drawPin(at: Offset, radius: Float) {
    drawCircle(
        color = ShadowInk.copy(alpha = PIN_SHADOW_ALPHA),
        radius = radius,
        center = at + Offset(0f, radius * PIN_SHADOW_DROP),
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(BrassLight, BrassMid, BrassDark),
            center = at - Offset(radius * PIN_LIGHT, radius * PIN_LIGHT),
            radius = radius * PIN_REACH,
        ),
        radius = radius,
        center = at,
    )
}

private const val SHADOW_LAYERS = 4
private const val SHADOW_ALPHA = 0.3f
private const val GRAIN_SCALE = 1.1f
private const val GRAIN_STEP_X = 53
private const val GRAIN_STEP_Y = 97
private const val HIGHLIGHT_ALPHA = 0.32f
private const val LIGHT_SHIFT_X = 0.3f
private const val LIGHT_SHIFT_Y = 0.35f
private const val LIGHT_REACH = 1.6f
private const val PIN_OFFSET = 0.68f
private const val PIN_RADIUS = 0.2f
private const val DOT_RADIUS = 0.15f
private const val PIN_SHADOW_ALPHA = 0.35f
private const val PIN_SHADOW_DROP = 0.5f
private const val PIN_LIGHT = 0.3f
private const val PIN_REACH = 1.7f
private val SHADOW_X = 1.dp
private val SHADOW_Y = 2.dp
private val SHADOW_SPREAD = 2.5f.dp
private val THICKNESS = 1.dp
private val RING_GAP = 2.8f.dp
private val RING_WIDTH = 1.8f.dp
internal val ShadowInk = Color(0xFF2A1C10)
private val TodayInk = Color(0xFF26231F)
private val IvoryLight = Color(0xFFFCF9F2)
private val IvoryBase = Color(0xFFF0EADC)
private val IvoryShade = Color(0xFFDDD5C4)
private val IvorySide = Color(0xFFC9BFAA)
private val FadedVeil = Color(0xFFB8AFA2).copy(alpha = 0.2f)
private val WoodRim = Color(0xFF6B4524).copy(alpha = 0.45f)
private val BrassLight = Color(0xFFEBCF8A)
private val BrassMid = Color(0xFFBE9448)
private val BrassDark = Color(0xFF7A5524)
private val BoardLightTop = Color.White.copy(alpha = 0.08f)
private val BoardShadeBottom = Color(0xFF2A1C10).copy(alpha = 0.1f)
