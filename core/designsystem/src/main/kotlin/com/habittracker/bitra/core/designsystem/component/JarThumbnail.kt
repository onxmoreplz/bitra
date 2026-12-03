package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.tooling.preview.Preview
import com.habittracker.bitra.core.model.BeadStyle

// 시안(Jar.dc.html)의 병 윤곽을 60×78 좌표계로 그린다
private const val VIEW_W = JarArt.VIEW_W
private const val VIEW_H = JarArt.VIEW_H
private const val INSIDE_TOP = 12f
private const val INSIDE_BOTTOM = 71f

private val GlassFill = Color(0x99FFFFFF)
private val GlassLine = Color(0xFFBDBAB6)
private val GlassHighlight = Color(0xCCFFFFFF)
/** 목록·선반·빈 병 애니메이션이 함께 쓰는 병 그림의 좌표계와 구슬 색. */
object JarArt {
    const val VIEW_W = 60f
    const val VIEW_H = 78f
    val WhiteBead = Color(0xFFF4F3F1)
    val WhiteBeadShade = Color(0xFFDAD7D3)
    val WoodBead = Color(0xFFF0DDCC)
    val WoodBeadShade = Color(0xFFD9BEA6)
}

private val LidWood = Color(0xFFE3C6AC)
private val LidTopLeft = Offset(18.5f, 4.2f)
private val LidSize = Size(23f, 4.6f)
private const val LID_CORNER = 1.6f

private val Shadow = Color(0x1F2B2926)

/**
 * 목록 화면의 작은 유리병. 3D 장면 대신 2D로 그려 목록이 가볍다.
 * 병 안의 높이로 지금 병의 진행도(0~100)를 보여준다. 구슬을 한 알씩 그리지 않는다.
 */
@Composable
fun JarThumbnail(
    beadsInJar: Int,
    capacity: Int,
    beadStyle: BeadStyle,
    modifier: Modifier = Modifier,
    /** 다 채워 뚜껑을 닫은 병 (선반의 완성 병). */
    sealed: Boolean = false,
) {
    Canvas(modifier = modifier.aspectRatio(VIEW_W / VIEW_H)) {
        val scale = size.width / VIEW_W
        withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
            val fraction = beadsInJar.coerceIn(0, capacity) / capacity.toFloat()
            drawJar(fraction, beadStyle)
            if (sealed) drawRoundRect(LidWood, LidTopLeft, LidSize, CornerRadius(LID_CORNER))
        }
    }
}

// 윤곽: 물방울형 화병 (JarShape.teardrop 과 같은 비율). 좁은 입구에서 시작해 아래 30% 높이가 가장 넓고 둥글게 바닥으로 모인다.
private val OutlineStart = Offset(20f, 8f)
private class Curve(val c1: Offset, val c2: Offset, val end: Offset)

private val OutlineCurves = listOf(
    Curve(Offset(17f, 24f), Offset(10f, 36f), Offset(10f, 52f)),
    Curve(Offset(10f, 63f), Offset(13f, 71f), Offset(18.6f, 71f)),
)
private val OutlineBottomRight = Offset(41.4f, 71f)
private val OutlineCurvesUp = listOf(
    Curve(Offset(47f, 71f), Offset(50f, 63f), Offset(50f, 52f)),
    Curve(Offset(50f, 36f), Offset(43f, 24f), Offset(40f, 8f)),
)
private val ShadowTopLeft = Offset(14f, 69.4f)
private val ShadowSize = Size(32f, 5.2f)
private val HighlightTopLeft = Offset(15.5f, 24f)
private val HighlightSize = Size(1.6f, 24f)
private val RimTopLeft = Offset(20f, 6.2f)
private val RimSize = Size(20f, 3.6f)
private const val OUTLINE_WIDTH = 0.9f
private const val RIM_WIDTH = 0.8f
private const val BAND_HEIGHT = 9f
private const val SURFACE_LEFT = 10f
private const val SURFACE_HEIGHT = 3.4f

private fun Path.curveTo(curve: Curve) =
    cubicTo(curve.c1.x, curve.c1.y, curve.c2.x, curve.c2.y, curve.end.x, curve.end.y)

private fun jarOutline() = Path().apply {
    moveTo(OutlineStart.x, OutlineStart.y)
    OutlineCurves.forEach { curveTo(it) }
    lineTo(OutlineBottomRight.x, OutlineBottomRight.y)
    OutlineCurvesUp.forEach { curveTo(it) }
    close()
}

private fun DrawScope.drawJar(fraction: Float, beadStyle: BeadStyle) = drawJarGlass(
    inside = { drawBeads(top = INSIDE_BOTTOM - (INSIDE_BOTTOM - INSIDE_TOP) * fraction, beadStyle) },
)

/**
 * 60×78 좌표계의 유리병. [inside] 는 병 안쪽으로 잘라 그리고, [above] 는 자르지 않고 유리 앞에 그린다
 * (입구 위에서 떨어지는 구슬처럼 병 밖으로 나가는 것).
 */
internal fun DrawScope.drawJarGlass(inside: DrawScope.() -> Unit, above: DrawScope.() -> Unit = {}) {
    val outline = jarOutline()
    drawOval(Shadow, topLeft = ShadowTopLeft, size = ShadowSize)
    drawPath(outline, GlassFill)
    clipPath(outline) { inside() }
    above()
    drawPath(outline, GlassLine, style = Stroke(width = OUTLINE_WIDTH))
    drawRoundRect(GlassHighlight, topLeft = HighlightTopLeft, size = HighlightSize)
    drawOval(GlassLine, topLeft = RimTopLeft, size = RimSize, style = Stroke(width = RIM_WIDTH))
}

/**
 * 구슬을 한 알씩 그리지 않고, 바닥부터 [top] 높이까지 구슬 색의 덩어리로 채운다.
 * 작은 크기에서 구슬 격자는 오히려 어색해 보여서, 윗면의 얇은 타원 하나로 "쌓인 면"만 암시한다.
 * 두 가지 색은 [BAND_HEIGHT] 두께의 띠로 번갈아 칠한다.
 */
private fun DrawScope.drawBeads(top: Float, beadStyle: BeadStyle) {
    var band = 0
    var y = INSIDE_BOTTOM
    while (y > top) {
        val bandTop = maxOf(top, y - BAND_HEIGHT)
        val white = isWhiteBand(beadStyle, band)
        drawRect(
            color = if (white) JarArt.WhiteBeadShade else JarArt.WoodBeadShade,
            topLeft = Offset(0f, bandTop),
            size = Size(VIEW_W, y - bandTop),
        )
        y = bandTop
        band++
    }
    if (band == 0) return // 빈 병
    val topIsWhite = isWhiteBand(beadStyle, band - 1)
    drawOval(
        color = if (topIsWhite) JarArt.WhiteBead else JarArt.WoodBead,
        topLeft = Offset(SURFACE_LEFT, top - SURFACE_HEIGHT / 2f),
        size = Size(VIEW_W - 2 * SURFACE_LEFT, SURFACE_HEIGHT),
    )
}

private fun isWhiteBand(beadStyle: BeadStyle, band: Int) = when (beadStyle) {
    BeadStyle.WHITE -> true
    BeadStyle.WOOD -> false
    BeadStyle.ALTERNATING -> band % 2 == 0
}

@Preview(widthDp = 112)
@Composable
internal fun JarThumbnailPreview() {
    JarThumbnail(beadsInJar = 34, capacity = 100, beadStyle = BeadStyle.ALTERNATING)
}
