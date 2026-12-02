package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.habittracker.bitra.core.model.JarProgress

// 시안(Jar.dc.html)의 병 윤곽을 60×78 좌표계로 그린다
private const val VIEW_W = 60f
private const val VIEW_H = 78f
private const val INSIDE_TOP = 12f
private const val INSIDE_BOTTOM = 71f

private val GlassFill = Color(0x99FFFFFF)
private val GlassLine = Color(0xFFBDB3A6)
private val GlassHighlight = Color(0xCCFFFFFF)
private val Shadow = Color(0x29503C14)
private val WhiteBead = Color(0xFFF1EDE7)
private val WhiteBeadShade = Color(0xFFD9D3CA)
private val BlackBead = Color(0xFF3A3430)
private val BlackBeadShade = Color(0xFF2B2623)

/**
 * 목록 화면의 작은 유리병. 3D 장면 대신 2D로 그려 목록이 가볍다.
 * 병 안의 높이로 지금 병의 진행도(0~100)를 보여준다. 구슬을 한 알씩 그리지 않는다.
 */
@Composable
internal fun JarThumbnail(
    beadsInJar: Int,
    beadStyle: BeadStyle,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.aspectRatio(VIEW_W / VIEW_H)) {
        val scale = size.width / VIEW_W
        withTransform({ scale(scale, scale, pivot = Offset.Zero) }) {
            val fraction = beadsInJar.coerceIn(0, JarProgress.BEADS_PER_JAR) / JarProgress.BEADS_PER_JAR.toFloat()
            drawJar(fraction, beadStyle)
        }
    }
}

// 윤곽: 입구 왼쪽에서 시작해 바닥을 돌아 입구 오른쪽까지 (x, y 쌍)
private val OutlineStart = Offset(17f, 8f)
private class Curve(val c1: Offset, val c2: Offset, val end: Offset)

private val OutlineCurves = listOf(
    Curve(Offset(13f, 20f), Offset(12f, 34f), Offset(13f, 50f)),
    Curve(Offset(14f, 64f), Offset(17f, 71f), Offset(22f, 71f)),
)
private val OutlineBottomRight = Offset(38f, 71f)
private val OutlineCurvesUp = listOf(
    Curve(Offset(43f, 71f), Offset(46f, 64f), Offset(47f, 50f)),
    Curve(Offset(48f, 34f), Offset(47f, 20f), Offset(43f, 8f)),
)
private val ShadowTopLeft = Offset(11f, 69.4f)
private val ShadowSize = Size(38f, 5.2f)
private val HighlightTopLeft = Offset(15.5f, 18f)
private val HighlightSize = Size(1.6f, 34f)
private val RimTopLeft = Offset(17f, 6.2f)
private val RimSize = Size(26f, 3.6f)
private const val OUTLINE_WIDTH = 0.9f
private const val RIM_WIDTH = 0.8f
private const val BAND_HEIGHT = 9f
private const val SURFACE_LEFT = 13f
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

private fun DrawScope.drawJar(fraction: Float, beadStyle: BeadStyle) {
    val outline = jarOutline()
    drawOval(Shadow, topLeft = ShadowTopLeft, size = ShadowSize)
    drawPath(outline, GlassFill)
    clipPath(outline) { drawBeads(top = INSIDE_BOTTOM - (INSIDE_BOTTOM - INSIDE_TOP) * fraction, beadStyle) }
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
            color = if (white) WhiteBeadShade else BlackBeadShade,
            topLeft = Offset(0f, bandTop),
            size = Size(VIEW_W, y - bandTop),
        )
        y = bandTop
        band++
    }
    if (band == 0) return // 빈 병
    val topIsWhite = isWhiteBand(beadStyle, band - 1)
    drawOval(
        color = if (topIsWhite) WhiteBead else BlackBead,
        topLeft = Offset(SURFACE_LEFT, top - SURFACE_HEIGHT / 2f),
        size = Size(VIEW_W - 2 * SURFACE_LEFT, SURFACE_HEIGHT),
    )
}

private fun isWhiteBand(beadStyle: BeadStyle, band: Int) = when (beadStyle) {
    BeadStyle.WHITE -> true
    BeadStyle.BLACK -> false
    BeadStyle.ALTERNATING -> band % 2 == 0
}

@Preview(widthDp = 112)
@Composable
private fun JarThumbnailPreview() {
    JarThumbnail(beadsInJar = 34, beadStyle = BeadStyle.ALTERNATING)
}
