package com.habittracker.bitra.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.physics.JarShape

/**
 * 비어 있는 큰 유리병 그림 (계정 삭제 완료 등). 윤곽은 3D 병과 같은 물방울 프로필이다.
 * 좌표는 시안의 136×194 그림 그대로.
 */
@Composable
fun BitraEmptyJar(modifier: Modifier = Modifier) {
    val outline = remember { jarOutline() }
    Canvas(modifier = modifier.size(width = 136.dp, height = 194.dp)) {
        val unit = size.width / VIEW_W
        // 바닥 그림자
        val floorCenter = Offset(CENTER_X, FLOOR_Y) * unit
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(FloorShadow, Color.Transparent),
                center = floorCenter,
                radius = FLOOR_RX * unit,
            ),
            topLeft = floorCenter - Offset(FLOOR_RX, FLOOR_RY) * unit,
            size = Size(FLOOR_RX * 2, FLOOR_RY * 2) * unit,
        )
        val rim = Rect(CENTER_X - MOUTH, TOP_Y - RIM_RY, CENTER_X + MOUTH, TOP_Y + RIM_RY)
        val scaled = Rect(rim.left * unit, rim.top * unit, rim.right * unit, rim.bottom * unit)
        // 입구 뒤쪽 테 (옅게)
        drawArc(GlassBack, HALF_TURN, HALF_TURN, false, scaled.topLeft, scaled.size, style = Stroke(LINE * unit))
        val path = Path().apply {
            outline.forEachIndexed { i, point ->
                if (i == 0) moveTo(point.x * unit, point.y * unit) else lineTo(point.x * unit, point.y * unit)
            }
        }
        drawPath(path, GlassLine, style = Stroke(LINE * unit, join = StrokeJoin.Round))
        // 안쪽 바닥 곡선
        val base = Path().apply {
            moveTo(BASE_LEFT * unit, BASE_Y * unit)
            quadraticTo(CENTER_X * unit, BASE_CTRL_Y * unit, BASE_RIGHT * unit, BASE_Y * unit)
        }
        drawPath(base, GlassFaint, style = Stroke(BASE_LINE * unit))
        // 입구 앞쪽 테 (진하게)
        drawArc(GlassFront, 0f, HALF_TURN, false, scaled.topLeft, scaled.size, style = Stroke(LINE * unit))
        // 유리 반사 두 줄
        drawLine(Highlight, HighlightA.first * unit, HighlightA.second * unit, HIGHLIGHT_A * unit, StrokeCap.Round)
        drawLine(HighlightSoft, HighlightB.first * unit, HighlightB.second * unit, HIGHLIGHT_B * unit, StrokeCap.Round)
    }
}

/** 입구 왼쪽에서 시작해 왼쪽 벽 → 바닥 → 오른쪽 벽 → 입구 오른쪽으로 도는 윤곽. */
private fun jarOutline(): List<Offset> {
    val shape = JarShape.teardrop(height = SHAPE_HEIGHT, maxRadius = SHAPE_MAX_RADIUS)
    val scale = MAX_HALF_WIDTH / SHAPE_MAX_RADIUS
    val left = (0..STEPS).map { i ->
        val t = i / STEPS.toFloat()
        val radius = shape.innerRadiusAt(SHAPE_HEIGHT * (1 - t)) * scale
        Offset(CENTER_X - radius, TOP_Y + (BOTTOM_Y - TOP_Y) * t)
    }
    val right = left.reversed().map { Offset(CENTER_X * 2 - it.x, it.y) }
    return left + right
}

private const val VIEW_W = 136f
private const val CENTER_X = 68f
private const val TOP_Y = 10f
private const val BOTTOM_Y = 180f
private const val MOUTH = 24f
private const val MAX_HALF_WIDTH = 48f
private const val RIM_RY = 3.8f
private const val FLOOR_Y = 182f
private const val FLOOR_RX = 41.5f
private const val FLOOR_RY = 5.8f
private const val BASE_LEFT = 32.7f
private const val BASE_RIGHT = 103.3f
private const val BASE_Y = 168.1f
private const val BASE_CTRL_Y = 173.2f
private const val LINE = 1.4f
private const val BASE_LINE = 1.1f
private const val HIGHLIGHT_A = 2.4f
private const val HIGHLIGHT_B = 1.7f
private const val STEPS = 60
private const val HALF_TURN = 180f
private const val SHAPE_HEIGHT = 0.13f
private const val SHAPE_MAX_RADIUS = 0.0278f
private val HighlightA = Offset(48.4f, 27f) to Offset(29.7f, 132.4f)
private val HighlightB = Offset(107.1f, 103.5f) to Offset(106.6f, 149.4f)
private val GlassLine = Color(0x6B2B2926)
private val GlassBack = Color(0x4D2B2926)
private val GlassFront = Color(0x802B2926)
private val GlassFaint = Color(0x2E2B2926)
private val Highlight = Color(0x99FFFFFF)
private val HighlightSoft = Color(0x73FFFFFF)
private val FloorShadow = Color(0x292B2926)

@Preview
@Composable
internal fun BitraEmptyJarPreview() {
    BitraEmptyJar()
}
