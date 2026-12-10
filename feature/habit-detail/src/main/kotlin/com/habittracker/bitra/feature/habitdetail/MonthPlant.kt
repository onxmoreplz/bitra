package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate

// 월 보기 선반 위의 작은 필레아(동전 모양 잎) 화분. 시안 그림의 모양을 코드로 옮겼다.
// 좌표는 모두 시안 그림(너비 916px) 위의 점이고 [MockSpace] 가 화면 크기로 바꾼다.

/** 화분과 잎: 뒤쪽 잎 → 화분 → 앞쪽 잎 순서로 그린다. */
internal fun DrawScope.drawPilea(space: MockSpace) {
    drawPotShadow(space)
    Leaves.filterNot { it.front }.forEach { drawStemAndLeaf(space, it) }
    drawPot(space)
    Leaves.filter { it.front }.forEach { drawStemAndLeaf(space, it) }
}

private fun DrawScope.drawPotShadow(space: MockSpace) {
    val center = space.at(PotShadowCenter)
    val rx = space.len(POT_SHADOW_RX)
    val ry = space.len(POT_SHADOW_RY)
    for (layer in 1..POT_SHADOW_LAYERS) {
        val grow = 1f + layer * POT_SHADOW_GROW
        drawOval(
            color = ShadowInk.copy(alpha = POT_SHADOW_ALPHA / POT_SHADOW_LAYERS),
            topLeft = Offset(center.x - rx * grow, center.y - ry * grow),
            size = Size(rx * 2 * grow, ry * 2 * grow),
        )
    }
}

private fun DrawScope.drawPot(space: MockSpace) {
    val body = Path().apply {
        moveTo(space.at(PotLeftTop).x, space.at(PotLeftTop).y)
        cubicTo(
            space.at(PotLeftBulge).x, space.at(PotLeftBulge).y,
            space.at(PotLeftFoot).x, space.at(PotLeftFoot).y,
            space.at(PotBottomLeft).x, space.at(PotBottomLeft).y,
        )
        lineTo(space.at(PotBottomRight).x, space.at(PotBottomRight).y)
        cubicTo(
            space.at(PotRightFoot).x, space.at(PotRightFoot).y,
            space.at(PotRightBulge).x, space.at(PotRightBulge).y,
            space.at(PotRightTop).x, space.at(PotRightTop).y,
        )
        close()
    }
    val top = space.at(PotLeftTop).y
    val bottom = space.at(PotBottomLeft).y
    clipPath(body) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to Glaze,
                GLAZE_END to Glaze,
                GLAZE_END + GLAZE_BLEND to Clay,
                1f to Clay,
                startY = top,
                endY = bottom,
            ),
        )
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.White.copy(alpha = POT_LIGHT_ALPHA), Color.Transparent, PotShade),
                startX = space.at(PotLeftTop).x,
                endX = space.at(PotRightTop).x,
            ),
        )
        PotSpeckles.forEach {
            drawCircle(color = SpeckleInk, radius = space.len(SPECKLE_RADIUS), center = space.at(it))
        }
    }
    val rim = space.at(PotRimCenter)
    val rimRx = space.len(POT_RIM_RX)
    val rimRy = space.len(POT_RIM_RY)
    drawOval(color = GlazeRim, topLeft = Offset(rim.x - rimRx, rim.y - rimRy), size = Size(rimRx * 2, rimRy * 2))
    val soilRx = rimRx * SOIL_SHARE_X
    val soilRy = rimRy * SOIL_SHARE_Y
    drawOval(
        color = Soil,
        topLeft = Offset(rim.x - soilRx, rim.y - soilRy + soilRy * SOIL_DROP),
        size = Size(soilRx * 2, soilRy * 2),
    )
}

private fun DrawScope.drawStemAndLeaf(space: MockSpace, leaf: Leaf) {
    val from = space.at(SoilCenter)
    val to = space.at(leaf.center)
    drawLine(color = Stem, start = from, end = to, strokeWidth = space.len(STEM_WIDTH), cap = StrokeCap.Round)
    val rx = space.len(leaf.rx)
    val ry = space.len(leaf.ry)
    rotate(degrees = leaf.angle, pivot = to) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(LeafLight, LeafMid, LeafDark),
                center = to - Offset(rx * LEAF_LIGHT_SHIFT, ry * LEAF_LIGHT_SHIFT),
                radius = maxOf(rx, ry) * LEAF_REACH,
            ),
            topLeft = Offset(to.x - rx, to.y - ry),
            size = Size(rx * 2, ry * 2),
        )
        drawOval(
            color = Color.White.copy(alpha = LEAF_SHEEN_ALPHA),
            topLeft = Offset(to.x - rx * LEAF_SHEEN_X, to.y - ry * LEAF_SHEEN_Y),
            size = Size(rx * LEAF_SHEEN_SIZE, ry * LEAF_SHEEN_SIZE),
        )
        drawCircle(color = LeafDot, radius = space.len(LEAF_DOT_RADIUS), center = to)
    }
}

/** 잎 하나: 중심, 가로·세로 반지름, 기울기(도), 화분보다 앞에 그릴지. */
private class Leaf(val center: Offset, val rx: Float, val ry: Float, val angle: Float, val front: Boolean = false)

private const val POT_SHADOW_RX = 62f
private const val POT_SHADOW_RY = 9f
private const val POT_SHADOW_LAYERS = 4
private const val POT_SHADOW_GROW = 0.12f
private const val POT_SHADOW_ALPHA = 0.3f
private const val GLAZE_END = 0.68f
private const val GLAZE_BLEND = 0.03f
private const val POT_LIGHT_ALPHA = 0.18f
private const val SPECKLE_RADIUS = 1.6f
private const val POT_RIM_RX = 49f
private const val POT_RIM_RY = 8f
private const val SOIL_SHARE_X = 0.86f
private const val SOIL_SHARE_Y = 0.7f
private const val SOIL_DROP = 0.35f
private const val STEM_WIDTH = 1.7f
private const val LEAF_LIGHT_SHIFT = 0.3f
private const val LEAF_REACH = 1.5f
private const val LEAF_SHEEN_ALPHA = 0.14f
private const val LEAF_SHEEN_X = 0.7f
private const val LEAF_SHEEN_Y = 0.75f
private const val LEAF_SHEEN_SIZE = 0.9f
private const val LEAF_DOT_RADIUS = 1.7f
private val PotShadowCenter = Offset(212f, 1137f)
private val PotLeftTop = Offset(163f, 1052f)
private val PotLeftBulge = Offset(163f, 1096f)
private val PotLeftFoot = Offset(170f, 1128f)
private val PotBottomLeft = Offset(186f, 1135f)
private val PotBottomRight = Offset(238f, 1135f)
private val PotRightFoot = Offset(254f, 1128f)
private val PotRightBulge = Offset(261f, 1096f)
private val PotRightTop = Offset(261f, 1052f)
private val PotRimCenter = Offset(212f, 1052f)
private val SoilCenter = Offset(207f, 1050f)
private val PotSpeckles = listOf(
    Offset(190f, 1078f),
    Offset(224f, 1072f),
    Offset(206f, 1090f),
    Offset(240f, 1086f),
    Offset(176f, 1092f),
)
private val Leaves = listOf(
    Leaf(Offset(175f, 937f), rx = 26f, ry = 19f, angle = -20f),
    Leaf(Offset(272f, 944f), rx = 29f, ry = 22f, angle = 10f),
    Leaf(Offset(222f, 967f), rx = 16f, ry = 18f, angle = 20f),
    Leaf(Offset(176f, 975f), rx = 15f, ry = 13f, angle = 0f),
    Leaf(Offset(242f, 999f), rx = 25f, ry = 20f, angle = 5f),
    Leaf(Offset(114f, 1025f), rx = 26f, ry = 27f, angle = -10f),
    Leaf(Offset(316f, 1032f), rx = 22f, ry = 25f, angle = 15f),
    Leaf(Offset(139f, 991f), rx = 11f, ry = 15f, angle = 20f),
    Leaf(Offset(271f, 1059f), rx = 19f, ry = 22f, angle = 0f, front = true),
    Leaf(Offset(151f, 1076f), rx = 30f, ry = 30f, angle = 10f, front = true),
)
private val Glaze = Color(0xFFDDD3BF)
private val GlazeRim = Color(0xFFE9E1CF)
private val Clay = Color(0xFFC9A576)
private val SpeckleInk = Color(0xFFC9A576).copy(alpha = 0.5f)
private val PotShade = Color(0xFF2A1C10).copy(alpha = 0.22f)
private val Soil = Color(0xFF30251B)
private val Stem = Color(0xFF86A25A)
private val LeafLight = Color(0xFF8DBF7E)
private val LeafMid = Color(0xFF5C9559)
private val LeafDark = Color(0xFF356B3D)
private val LeafDot = Color(0xFFD7E6B0)
