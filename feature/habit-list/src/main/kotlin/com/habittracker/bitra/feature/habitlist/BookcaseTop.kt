package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.atan2

private val TopHeight = 188.dp
private val PotColors = listOf(Color(0xFFD9D0BF), Color(0xFFF3EEE4), Color(0xFFC4BAA7))
private val RibColor = Color(0x553E3A33)
private val SoilColor = Color(0xFF3B2A1E)
private val BranchColor = Color(0xFF8A5A44)
private val LeafColors = listOf(Color(0xFF4E6E43), Color(0xFF6B8A56), Color(0xFF3A5535))
private val OliveColor = Color(0xFF2B2A22)

/** 가지의 시작과 끝 위치(화분 입구 기준, dp). y 는 위쪽이 음수. */
private data class Twig(val from: Offset, val to: Offset)

private val Trunk = Twig(Offset(0f, 0f), Offset(1f, -60f))

private val Twigs = listOf(
    Twig(Offset(0f, -22f), Offset(-24f, -42f)),
    Twig(Offset(0f, -28f), Offset(26f, -48f)),
    Twig(Offset(0.5f, -38f), Offset(-16f, -70f)),
    Twig(Offset(0.5f, -44f), Offset(18f, -76f)),
    Twig(Offset(1f, -60f), Offset(2f, -98f)),
)

/** 가지를 따라 잎이 달리는 위치(0~1). */
private val LeafSpots = listOf(0.3f, 0.52f, 0.74f, 0.94f)
private val Olives = listOf(Offset(-14f, -52f), Offset(22f, -60f), Offset(8f, -86f), Offset(-11f, -72f))

/**
 * 책장 윗면(책이 들어가지 않는 곳)과 그 위의 작은 올리브나무 화분.
 * 화분은 윗면 판자의 윗면 위에 서서, 판자 위에 접촉 그림자를 드리운다.
 */
@Composable
internal fun BookcaseTop(growth: Float, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(TopHeight)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(TopHeight)) {
            val unit = density
            val base = Offset(size.width * POT_X, size.height - (PlankFront.toPx() + PlankFace.toPx() * POT_DEPTH))
            drawPlant(base, unit, growth)
        }
        Plank(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

private fun DrawScope.drawPlant(base: Offset, unit: Float, growth: Float) {
    val potTop = base.y - POT_HEIGHT * unit
    val mouth = Offset(base.x, potTop)
    // 판자에 드리운 접촉 그림자
    drawOval(
        color = ContactShadow,
        topLeft = Offset(base.x - POT_SHADOW_HALF * unit, base.y - SHADOW_RAISE * unit),
        size = Size(POT_SHADOW_HALF * 2 * unit, SHADOW_HEIGHT * unit),
    )
    // 나무만 화분 입구를 축으로 키운다. 화분은 그대로
    withTransform({ scale(growth, growth, pivot = mouth) }) {
        (Twigs + Trunk).forEach { drawBranch(mouth, it, unit) }
        Twigs.forEachIndexed { index, twig -> drawLeaves(mouth, twig, index, unit) }
        Olives.forEach { drawCircle(OliveColor, OLIVE_RADIUS * unit, mouth + it * unit) }
    }
    drawPot(base, potTop, unit)
}

private fun DrawScope.drawBranch(mouth: Offset, twig: Twig, unit: Float) {
    val from = mouth + twig.from * unit
    val to = mouth + twig.to * unit
    val width = if (twig == Trunk) TRUNK_WIDTH else BRANCH_WIDTH
    drawLine(BranchColor, from, to, strokeWidth = width * unit, cap = StrokeCap.Round)
}

/** 가지 양쪽에 좁은 잎을 번갈아 달고, 끝에 한 장을 더한다. */
private fun DrawScope.drawLeaves(mouth: Offset, twig: Twig, seed: Int, unit: Float) {
    val delta = twig.to - twig.from
    val heading = Math.toDegrees(atan2(delta.x, -delta.y).toDouble()).toFloat()
    LeafSpots.forEachIndexed { step, spot ->
        val at = mouth + (twig.from + delta * spot) * unit
        drawLeaf(at, heading - LEAF_SPREAD, LeafColors[(seed + step) % LeafColors.size], unit)
        drawLeaf(at, heading + LEAF_SPREAD, LeafColors[(seed + step + 1) % LeafColors.size], unit)
    }
    drawLeaf(mouth + twig.to * unit, heading, LeafColors[seed % LeafColors.size], unit)
}

private fun DrawScope.drawLeaf(at: Offset, angle: Float, color: Color, unit: Float) {
    val length = LEAF_LENGTH * unit
    val width = LEAF_WIDTH * unit
    val shape = Path().apply {
        moveTo(0f, 0f)
        quadraticTo(-width, -length * LEAF_BELLY, 0f, -length)
        quadraticTo(width, -length * LEAF_BELLY, 0f, 0f)
        close()
    }
    withTransform({
        translate(at.x, at.y)
        rotate(angle, pivot = Offset.Zero)
    }) {
        drawPath(shape, color)
    }
}

private fun DrawScope.drawPot(base: Offset, potTop: Float, unit: Float) {
    val topHalf = POT_TOP_HALF * unit
    val bottomHalf = POT_BOTTOM_HALF * unit
    val belly = POT_BELLY * unit
    val bellyY = potTop + POT_HEIGHT * unit * POT_BELLY_AT
    val footY = base.y - POT_FOOT * unit
    val body = Path().apply {
        moveTo(base.x - topHalf, potTop)
        lineTo(base.x + topHalf, potTop)
        cubicTo(base.x + belly, bellyY, base.x + bottomHalf, footY, base.x + bottomHalf, base.y)
        lineTo(base.x - bottomHalf, base.y)
        cubicTo(base.x - bottomHalf, footY, base.x - belly, bellyY, base.x - topHalf, potTop)
        close()
    }
    drawPath(body, Brush.horizontalGradient(PotColors, startX = base.x - topHalf, endX = base.x + topHalf))
    drawRibs(base, potTop, unit)
    // 입구 테와 흙
    val rimHeight = RIM_HEIGHT * unit
    drawOval(PotColors[2], Offset(base.x - topHalf, potTop - rimHeight / 2), Size(topHalf * 2, rimHeight))
    val soilHalf = topHalf * SOIL_SHARE
    val soilTop = Offset(base.x - soilHalf, potTop - rimHeight * SOIL_RISE)
    drawOval(SoilColor, soilTop, Size(soilHalf * 2, rimHeight * SOIL_SQUASH))
}

/** 화분 몸통을 가로로 두른 가는 홈. 아래로 살짝 처지게 그려 둥근 면처럼 보인다. */
private fun DrawScope.drawRibs(base: Offset, potTop: Float, unit: Float) {
    repeat(RIB_COUNT) { i ->
        val y = potTop + POT_HEIGHT * unit * (RIB_FIRST + RIB_STEP * i)
        val half = (POT_TOP_HALF - (POT_TOP_HALF - POT_BOTTOM_HALF) * (y - potTop) / (POT_HEIGHT * unit)) * unit
        val rib = Path().apply {
            moveTo(base.x - half, y)
            quadraticTo(base.x, y + RIB_SAG * unit, base.x + half, y)
        }
        drawPath(rib, RibColor, style = Stroke(width = RIB_WIDTH * unit))
    }
}

private val ContactShadow = Color(0x40000000)
private const val POT_X = 0.27f
private const val POT_DEPTH = 0.55f
private const val POT_HEIGHT = 38f
private const val POT_TOP_HALF = 24f
private const val POT_BOTTOM_HALF = 19f
private const val POT_BELLY = 26f
private const val POT_SHADOW_HALF = 25f
private const val SHADOW_RAISE = 3f
private const val SHADOW_HEIGHT = 8f
private const val RIM_HEIGHT = 7f
private const val SOIL_SHARE = 0.88f
private const val SOIL_RISE = 0.36f
private const val SOIL_SQUASH = 0.7f
private const val RIB_COUNT = 5
private const val RIB_FIRST = 0.2f
private const val RIB_STEP = 0.16f
private const val POT_BELLY_AT = 0.3f
private const val POT_FOOT = 6f
private const val LEAF_BELLY = 0.5f
private const val RIB_SAG = 2.5f
private const val RIB_WIDTH = 0.8f
private const val TRUNK_WIDTH = 3f
private const val BRANCH_WIDTH = 1.6f
private const val LEAF_LENGTH = 15f
private const val LEAF_WIDTH = 3.4f
private const val LEAF_SPREAD = 58f
private const val OLIVE_RADIUS = 2.2f
