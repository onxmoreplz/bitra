package com.habittracker.bitra.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp

/** 상세 화면에서 물건 곁에 켠 등 하나. 빛은 [center] 에서 시작해 [radius] 에서 방의 어둠과 같아진다. */
class Lamp(val center: Offset, val radius: Float)

/**
 * 벽과 가구에 밤의 빛을 입힌다 (2026-12-28): [lamp] 가까이는 밝고 멀어질수록 방의 어둠으로 사그라든다.
 * 등은 밤에만 켜진다. 땅거미에는 고르게 가라앉고 낮에는 아무것도 하지 않는다. 벽 위의 글자는 이 안에 두지 않는다 ([RoomInk]).
 * [bleed] 는 그림자가 상자 밖으로 넘치는 길이다.
 */
fun Modifier.lampLit(light: RoomLight, bleed: Dp = LAYER_BLEED, lamp: DrawScope.() -> Lamp): Modifier =
    drawWithContent { drawUnderLamp(light.lampFilter(), light.lampFalloff(), bleed, lamp) }

/**
 * 등 아래에 놓인 종이와 책 (탁상 달력, 노트). 종이에 적힌 글자까지 함께 받으므로 글자색을 바꾸지 않아도 낮처럼 읽힌다.
 * 둘레가 비치는 그림에 쓴다. 화면을 가득 채운 종이는 [pageLit] 이 가볍다.
 */
fun Modifier.paperLit(light: RoomLight, lamp: DrawScope.() -> Lamp): Modifier = drawWithContent {
    val (centre, edge) = light.paper()
    val filter = if (centre == Color.White) null else ColorFilter.tint(centre, BlendMode.Modulate)
    val falloff = Color(edge.red / centre.red, edge.green / centre.green, edge.blue / centre.blue)
    drawUnderLamp(filter, falloff, LAYER_BLEED, lamp)
}

/** 화면을 가득 채운 불투명한 종이(일기 한 쪽, 모아보기, 기록)를 등 아래에 둔다. 층을 따로 만들지 않아 스크롤이 가볍다. */
fun Modifier.pageLit(light: RoomLight): Modifier = drawWithContent {
    drawContent()
    val (centre, edge) = light.paper()
    if (edge == Color.White) return@drawWithContent
    val center = Offset(size.width / 2f, size.height * PAGE_LAMP)
    drawRect(lampBrush(centre, edge, Lamp(center, size.maxDimension * PAGE_REACH)), blendMode = BlendMode.Modulate)
}

/**
 * 밤에는 병·모래시계·다이어리처럼 눌러 여는 물건이 어두운 벽에 묻히지 않게 뒤에 은은한 빛을 둔다 (2026-12-26).
 * [room] 은 바닥에서 위로 빛이 번질 수 있는 높이다. 목록의 위 끝처럼 그 너머가 잘리는 곳에서는, 빛이 일직선으로
 * 끊겨 보이지 않게 납작하게 줄인다 (2026-12-28).
 */
fun DrawScope.drawNightHalo(floor: Float, height: Float, strength: Float, room: Float = Float.MAX_VALUE) {
    if (strength == 0f) return
    val rise = height * HALO_CENTER
    val center = Offset(size.width / 2f, floor - rise)
    scale(scaleX = 1f, scaleY = ((room - rise) / height).coerceIn(0f, 1f), pivot = center) {
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = HaloFade.map { (at, share) -> at to HaloLight.copy(alpha = HALO_ALPHA * share * strength) }
                    .toTypedArray(),
                center = center,
                radius = height,
            ),
            radius = height,
            center = center,
        )
    }
}

/**
 * 밤의 벽처럼 층을 만들어 빛을 입히는 큰 그림을 한 번 그려 두고 다시 쓴다. 앞에서 구슬이 떨어지는 동안에도 다시 계산하지 않는다.
 * 상자 밖으로 넘치는 그림에는 쓰지 않는다 (잘린다).
 */
fun Modifier.restAtNight(light: RoomLight): Modifier = graphicsLayer {
    compositingStrategy = if (light.filter() == null) CompositingStrategy.Auto else CompositingStrategy.Offscreen
}

private fun ContentDrawScope.drawUnderLamp(
    filter: ColorFilter?,
    falloff: Color,
    bleed: Dp,
    lamp: DrawScope.() -> Lamp,
) {
    if (filter == null) {
        drawContent()
        return
    }
    drawIntoCanvas { canvas ->
        val bounds = Rect(Offset.Zero, size).inflate(bleed.toPx())
        canvas.saveLayer(bounds, Paint().apply { colorFilter = filter })
        drawContent()
        if (falloff != Color.White) {
            drawRect(
                brush = lampBrush(Color.White, falloff, lamp()),
                topLeft = bounds.topLeft,
                size = bounds.size,
                blendMode = BlendMode.Modulate,
            )
        }
        canvas.restore()
    }
}

/** 가운데 색에서 가장자리 색으로 부드럽게 넘어가는 둥근 빛. */
private fun lampBrush(centre: Color, edge: Color, lamp: Lamp): Brush = Brush.radialGradient(
    colorStops = LampFade.map { (at, share) -> at to lerp(edge, centre, share) }.toTypedArray(),
    center = lamp.center,
    radius = lamp.radius,
)

private val LampFade = listOf(0f to 1f, 0.2f to 0.90f, 0.4f to 0.65f, 0.6f to 0.35f, 0.8f to 0.10f, 1f to 0f)
private val HaloLight = Color(0xFFFFF4E6)
private val HaloFade = listOf(0f to 1f, 0.25f to 0.80f, 0.5f to 0.40f, 0.75f to 0.11f, 1f to 0f)
private const val HALO_ALPHA = 0.28f
private const val HALO_CENTER = 0.42f

/** 가득 찬 종이에서 등이 비추는 높이와 닿는 거리 (화면에 대한 비율). */
private const val PAGE_LAMP = 0.36f
private const val PAGE_REACH = 0.8f
