package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.OakShelfFrontImage
import com.habittracker.bitra.core.designsystem.component.OakShelfTopImage
import com.habittracker.bitra.core.jarscene.JarSceneLayout
import kotlin.math.hypot
import kotlin.math.min

private val ShadowTint = Color(0x01000000)
private val BackShade = Color(0x0F000000)
private val FrontShade = Color(0x14000000)
private val EdgeLight = Color(0x80FFFFFF)
private val FarDepth = 20.dp
private val NearDepth = 16.dp
private val FrontHeight = 12.dp
private val ShadowHeight = 22.dp
private const val SHELF_LEFT = 0.04f
private const val SHELF_WIDTH = 0.92f
private const val FAR_INSET = 0.08f
private const val SHADOW_LAYERS = 22
private val OutlineRadius = 6.dp
private const val SHADOW_STRETCH = 1.5f

/**
 * 상세 화면 바탕 (2026-12-15 시안): 흰 벽에 걸린 오크 선반 하나. 빛줄기는 두지 않는다.
 * 병 바닥(`JarSceneLayout.FLOOR_FRACTION`)이 선반 윗면에 오도록 놓는다. 봉인 연출은 장면만 움직인다.
 */
@Composable
internal fun DetailWall(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.background(Color.White)) {
        val floor = maxHeight * JarSceneLayout.FLOOR_FRACTION
        DetailShelf(
            topDepth = FarDepth + NearDepth,
            frontHeight = FrontHeight,
            modifier = Modifier.offset(maxWidth * SHELF_LEFT, floor - FarDepth).size(
                width = maxWidth * SHELF_WIDTH,
                height = FarDepth + NearDepth + FrontHeight,
            ),
        )
    }
}

/**
 * 선반 판자 하나: 뒤가 좁은 윗면, 앞면, 아래로 부드럽게 번지는 그림자. 큰 선반과 아래 보관 선반이 같이 쓴다.
 * 그림자는 [modifier] 가 정한 높이 밖으로 그린다.
 */
@Composable
internal fun DetailShelf(topDepth: Dp, frontHeight: Dp, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier) {
        val width = maxWidth
        ShelfShadow(width = width, top = topDepth + frontHeight)
        // 윗면과 앞면을 한 덩어리로 보고 바깥 윤곽의 여섯 모서리를 모두 둥글린다 (2026-12-15)
        Box(Modifier.size(width, topDepth + frontHeight).clip(ShelfOutline(topDepth, frontHeight, OutlineRadius))) {
            ShelfTop(width = width, depth = topDepth)
            ShelfFront(width = width, height = frontHeight, top = topDepth)
        }
    }
}

/** 뒤가 좁은 윗면 + 앞면의 윤곽. 뒤쪽 두 모서리, 윗면과 앞면이 만나는 두 모서리, 아래 두 모서리를 둥글린다. */
private data class ShelfOutline(val topDepth: Dp, val frontHeight: Dp, val radius: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val depth = with(density) { topDepth.toPx() }
        val bottom = depth + with(density) { frontHeight.toPx() }
        val inset = size.width * FAR_INSET
        val corners = listOf(
            Offset(inset, 0f),
            Offset(size.width - inset, 0f),
            Offset(size.width, depth),
            Offset(size.width, bottom),
            Offset(0f, bottom),
            Offset(0f, depth),
        )
        return Outline.Generic(Path().apply { addRoundedPolygon(corners, with(density) { radius.toPx() }) })
    }
}

/** 각 꼭짓점에서 두 변을 [radius] 만큼(변 길이의 반을 넘지 않게) 잘라 이차 곡선으로 잇는다. */
private fun Path.addRoundedPolygon(points: List<Offset>, radius: Float) {
    points.forEachIndexed { index, corner ->
        val before = points[(index + points.size - 1) % points.size]
        val after = points[(index + 1) % points.size]
        val toBefore = hypot(before.x - corner.x, before.y - corner.y)
        val toAfter = hypot(after.x - corner.x, after.y - corner.y)
        val cut = min(radius, min(toBefore, toAfter) / 2f)
        val start = corner + (before - corner) * (cut / toBefore)
        val end = corner + (after - corner) * (cut / toAfter)
        if (index == 0) moveTo(start.x, start.y) else lineTo(start.x, start.y)
        quadraticTo(corner.x, corner.y, end.x, end.y)
    }
    close()
}

/** 옅은 둥근 사각형을 겹쳐 가장자리가 흐린 그림자를 만든다 (blur 는 Android 12 부터라 쓰지 않는다). */
@Composable
private fun ShelfShadow(width: Dp, top: Dp) {
    Canvas(Modifier.offset(y = top).size(width, ShadowHeight)) {
        repeat(SHADOW_LAYERS) { layer ->
            val spread = size.height * (layer + 1) / SHADOW_LAYERS
            val inset = size.height - spread
            drawRoundRect(
                color = ShadowTint,
                topLeft = Offset(inset, -spread / 2),
                size = Size(size.width - inset * 2, spread * SHADOW_STRETCH),
                cornerRadius = CornerRadius(spread / 2),
            )
        }
    }
}

@Composable
private fun ShelfTop(width: Dp, depth: Dp) {
    Box(Modifier.size(width, depth)) {
        OakShelfTopImage(Modifier.size(width, depth))
        Box(Modifier.size(width, depth).background(Brush.verticalGradient(listOf(BackShade, Color.Transparent))))
    }
}

@Composable
private fun ShelfFront(width: Dp, height: Dp, top: Dp) {
    Box(Modifier.offset(y = top).fillMaxWidth().height(height)) {
        OakShelfFrontImage(Modifier.size(width, height))
        Box(Modifier.size(width, height).background(FrontShade))
        // 앞 모서리 윗단의 가는 빛 (모서리가 살짝 깎인 느낌)
        Box(Modifier.size(width, 1.dp).background(EdgeLight))
    }
}
