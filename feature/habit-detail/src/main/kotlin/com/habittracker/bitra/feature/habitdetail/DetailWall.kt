package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OakWood
import com.habittracker.bitra.core.designsystem.component.WallBackdrop
import com.habittracker.bitra.core.jarscene.JarSceneLayout

private val ShadowTint = Color(0x40000000)
private val BackShade = Color(0x33000000)
private val FrontShade = Color(0x59000000)
private val HalfDepth = 20.dp
private val FrontHeight = 10.dp
private val ShadowHeight = 26.dp
private const val SHELF_LEFT = 0.06f
private const val SHELF_WIDTH = 0.88f
private const val FAR_INSET = 0.02f

/** 윗면: 뒤쪽이 조금 좁은 사다리꼴. */
private val TopFaceShape = GenericShape { size, _ ->
    val inset = size.width * FAR_INSET / SHELF_WIDTH
    moveTo(inset, 0f)
    lineTo(size.width - inset, 0f)
    lineTo(size.width, size.height)
    lineTo(0f, size.height)
    close()
}

/**
 * 상세 화면 바탕 (2026-12-10 시안): 크림색 벽과 빛줄기, 그 위에 벽에 걸린 오크 선반 하나.
 * 병 바닥(`JarSceneLayout.FLOOR_FRACTION`)이 선반 윗면 한가운데에 오도록 놓는다. 봉인 연출은 장면만 움직인다.
 * 선반은 앱의 다른 나무(`OakWood`)와 같은 나뭇결 사진을 쓰고, 윗면은 뒤쪽이, 앞면은 전체가 더 어둡다.
 */
@Composable
internal fun DetailWall(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier) {
        WallBackdrop(Modifier.size(maxWidth, maxHeight))
        val floor = maxHeight * JarSceneLayout.FLOOR_FRACTION
        val left = maxWidth * SHELF_LEFT
        val width = maxWidth * SHELF_WIDTH
        val far = floor - HalfDepth
        val near = floor + HalfDepth
        ShelfShadow(left = left, width = width, top = near + FrontHeight)
        ShelfTop(left = left, width = width, top = far)
        ShelfFront(left = left, width = width, top = near)
    }
}

@Composable
private fun ShelfShadow(left: Dp, width: Dp, top: Dp) {
    Canvas(Modifier.offset(left, top).size(width, ShadowHeight)) {
        drawRect(
            brush = Brush.verticalGradient(listOf(ShadowTint, Color.Transparent)),
            topLeft = Offset(size.width * FAR_INSET, 0f),
            size = Size(size.width * (1f - 2 * FAR_INSET), size.height),
        )
    }
}

@Composable
private fun ShelfTop(left: Dp, width: Dp, top: Dp) {
    Box(Modifier.offset(left, top).size(width, HalfDepth * 2).clip(TopFaceShape)) {
        OakWood(Modifier.size(width, HalfDepth * 2))
        Box(
            Modifier
                .size(width, HalfDepth * 2)
                .background(Brush.verticalGradient(listOf(BackShade, Color.Transparent))),
        )
    }
}

@Composable
private fun ShelfFront(left: Dp, width: Dp, top: Dp) {
    Box(Modifier.offset(left, top).size(width, FrontHeight)) {
        OakWood(Modifier.size(width, FrontHeight))
        Box(Modifier.size(width, FrontHeight).background(FrontShade))
    }
}
