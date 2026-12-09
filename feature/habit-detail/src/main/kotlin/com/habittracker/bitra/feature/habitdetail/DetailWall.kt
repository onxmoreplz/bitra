package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.matchParentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.WallBackdrop
import com.habittracker.bitra.core.jarscene.JarSceneLayout

private val ShelfTop = Color(0xFFE3CFB0)
private val ShelfTopFar = Color(0xFFD3BB98)
private val ShelfFront = Color(0xFFBFA27C)
private val ShelfShadow = Color(0x40000000)
private val HalfDepth = 20.dp
private val FrontHeight = 10.dp
private val ShadowHeight = 26.dp
private const val SHELF_LEFT = 0.06f
private const val SHELF_RIGHT = 0.94f
private const val FAR_INSET = 0.02f

/**
 * 상세 화면 바탕 (2026-12-10 시안): 크림색 벽과 빛줄기, 그 위에 벽에 걸린 오크 선반 하나.
 * 병 바닥(`JarSceneLayout.FLOOR_FRACTION`)이 선반 윗면 한가운데에 오도록 놓는다. 봉인 연출은 장면만 움직인다.
 */
@Composable
internal fun DetailWall(modifier: Modifier = Modifier) {
    Box(modifier = modifier) {
        WallBackdrop(Modifier.matchParentSize())
        Canvas(Modifier.matchParentSize()) { drawShelf() }
    }
}

private fun DrawScope.drawShelf() {
    val floor = size.height * JarSceneLayout.FLOOR_FRACTION
    val left = size.width * SHELF_LEFT
    val right = size.width * SHELF_RIGHT
    val inset = size.width * FAR_INSET
    val far = floor - HalfDepth.toPx()
    val near = floor + HalfDepth.toPx()
    val bottom = near + FrontHeight.toPx()
    // 판자 아래 벽에 드리운 그림자
    drawRect(
        brush = Brush.verticalGradient(
            listOf(ShelfShadow, Color.Transparent),
            startY = bottom,
            endY = bottom + ShadowHeight.toPx(),
        ),
        topLeft = Offset(left + inset, bottom),
        size = Size(right - left - inset * 2, ShadowHeight.toPx()),
    )
    // 윗면: 뒤쪽이 조금 좁고 어둡다
    val topFace = Path().apply {
        moveTo(left + inset, far)
        lineTo(right - inset, far)
        lineTo(right, near)
        lineTo(left, near)
        close()
    }
    drawPath(topFace, Brush.verticalGradient(listOf(ShelfTopFar, ShelfTop), startY = far, endY = near))
    drawRect(
        color = ShelfFront,
        topLeft = Offset(left, near),
        size = Size(right - left, FrontHeight.toPx()),
    )
}
