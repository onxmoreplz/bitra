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

private val TopHeight = 224.dp
private val PotColors = listOf(Color(0xFFB9784C), Color(0xFFD39A6E), Color(0xFF9E6038))
private val SoilColor = Color(0xFF3B2A1E)
private val StemColor = Color(0xFF2B4527)
private val LeafDark = Color(0xFF2C4A29)
private val LeafLight = Color(0xFF4F7845)
private val VeinColor = Color(0x66152A14)

/** 줄기 끝 위치(화분 입구 기준, dp), 잎이 기운 각도, 길이와 너비(dp). */
private data class Leaf(val tip: Offset, val angle: Float, val length: Float, val width: Float)

private val Leaves = listOf(
    Leaf(Offset(-38f, -66f), -52f, 62f, 36f),
    Leaf(Offset(34f, -80f), 38f, 66f, 38f),
    Leaf(Offset(-4f, -92f), -6f, 54f, 32f),
    Leaf(Offset(-58f, -30f), -84f, 44f, 26f),
    Leaf(Offset(56f, -42f), 74f, 44f, 26f),
)

/**
 * 책장 윗면(책이 들어가지 않는 곳)과 그 위의 큰 화분.
 * 화분은 윗면 판자의 윗면 위에 서서, 판자 위에 접촉 그림자를 드리운다.
 */
@Composable
internal fun BookcaseTop(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(TopHeight)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(TopHeight)) {
            val unit = density
            val base = Offset(size.width * POT_X, size.height - (PlankFront.toPx() + PlankFace.toPx() * POT_DEPTH))
            drawPlant(base, unit)
        }
        Plank(modifier = Modifier.align(Alignment.BottomCenter))
    }
}

private fun DrawScope.drawPlant(base: Offset, unit: Float) {
    val potTop = base.y - POT_HEIGHT * unit
    val mouth = Offset(base.x, potTop)
    // 판자에 드리운 접촉 그림자
    drawOval(
        color = ContactShadow,
        topLeft = Offset(base.x - POT_SHADOW_HALF * unit, base.y - SHADOW_RAISE * unit),
        size = Size(POT_SHADOW_HALF * 2 * unit, SHADOW_HEIGHT * unit),
    )
    Leaves.forEach { drawStem(mouth, it, unit) }
    Leaves.forEach { drawLeaf(mouth, it, unit) }
    drawPot(base, potTop, unit)
}

private fun DrawScope.drawStem(mouth: Offset, leaf: Leaf, unit: Float) {
    val tip = mouth + leaf.tip * unit
    val path = Path().apply {
        moveTo(mouth.x, mouth.y)
        val bend = Offset(leaf.tip.x * STEM_BEND_X, leaf.tip.y * STEM_BEND_Y) * unit
        quadraticTo(mouth.x + bend.x, mouth.y + bend.y, tip.x, tip.y)
    }
    drawPath(path, StemColor, style = Stroke(width = STEM_WIDTH * unit, cap = StrokeCap.Round))
}

private fun DrawScope.drawLeaf(mouth: Offset, leaf: Leaf, unit: Float) {
    val tip = mouth + leaf.tip * unit
    val length = leaf.length * unit
    val width = leaf.width * unit
    val shape = Path().apply {
        moveTo(0f, 0f)
        cubicTo(-width * LEAF_BASE_X, -length * LEAF_BASE_Y, -width, -length * LEAF_SHOULDER_Y, 0f, -length)
        cubicTo(width, -length * LEAF_SHOULDER_Y, width * LEAF_BASE_X, -length * LEAF_BASE_Y, 0f, 0f)
        close()
    }
    withTransform({
        translate(tip.x, tip.y)
        rotate(leaf.angle, pivot = Offset.Zero)
    }) {
        drawPath(shape, Brush.linearGradient(listOf(LeafDark, LeafLight), Offset(-width, 0f), Offset(width, -length)))
        val veinEnd = Offset(0f, -length * VEIN_LENGTH)
        drawLine(VeinColor, Offset.Zero, veinEnd, strokeWidth = VEIN_WIDTH * unit, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawPot(base: Offset, potTop: Float, unit: Float) {
    val topHalf = POT_TOP_HALF * unit
    val bottomHalf = POT_BOTTOM_HALF * unit
    val body = Path().apply {
        moveTo(base.x - topHalf, potTop)
        lineTo(base.x + topHalf, potTop)
        lineTo(base.x + bottomHalf, base.y)
        lineTo(base.x - bottomHalf, base.y)
        close()
    }
    drawPath(body, Brush.horizontalGradient(PotColors, startX = base.x - topHalf, endX = base.x + topHalf))
    // 입구 테와 흙
    val rimHeight = RIM_HEIGHT * unit
    drawOval(PotColors[2], Offset(base.x - topHalf, potTop - rimHeight / 2), Size(topHalf * 2, rimHeight))
    val soilHalf = topHalf * SOIL_SHARE
    val soilTop = Offset(base.x - soilHalf, potTop - rimHeight * SOIL_RISE)
    drawOval(SoilColor, soilTop, Size(soilHalf * 2, rimHeight * SOIL_SQUASH))
}

private val ContactShadow = Color(0x40000000)
private const val POT_X = 0.27f
private const val POT_DEPTH = 0.55f
private const val POT_HEIGHT = 54f
private const val POT_TOP_HALF = 34f
private const val POT_BOTTOM_HALF = 25f
private const val POT_SHADOW_HALF = 34f
private const val SHADOW_RAISE = 3f
private const val SHADOW_HEIGHT = 9f
private const val RIM_HEIGHT = 9f
private const val SOIL_SHARE = 0.86f
private const val SOIL_RISE = 0.36f
private const val SOIL_SQUASH = 0.7f
private const val STEM_BEND_X = 0.15f
private const val STEM_BEND_Y = 0.65f
private const val STEM_WIDTH = 2.4f
private const val LEAF_BASE_X = 0.95f
private const val LEAF_BASE_Y = 0.08f
private const val LEAF_SHOULDER_Y = 0.74f
private const val VEIN_LENGTH = 0.92f
private const val VEIN_WIDTH = 1.2f
