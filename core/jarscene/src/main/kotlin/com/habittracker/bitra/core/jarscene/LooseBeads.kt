package com.habittracker.bitra.core.jarscene

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.EventBead
import kotlin.math.roundToInt

/**
 * 병 밖에 가만히 놓인 구슬 몇 알 (2026-12-23, 상세 화면의 오늘 담을 구슬). 병 안 구슬과 같은 그림이다.
 * 한 알을 가운데 두고 여섯 알이 둘러앉고, 여덟째부터는 그 위에 얹힌다. 가장 먼저 집어 갈 구슬은 늘 맨 앞에,
 * 다섯 알과 열 알이면 맨 위에 놓인다: 기념일 구슬이 그 자리에 온다 (2026-12-31 사용자 요청). 굴러다니지 않으므로 물리를 돌리지 않는다.
 * 집어 간 구슬은 그 자리에서 천천히 옅어지고, 남은 구슬은 놓인 자리를 지킨다 (2026-12-30 사용자 요청, 가운데로 모이던 것을 바꿈).
 *
 * 구슬 밑이 닿는 바닥의 한가운데([LoosePile.places] 를 다 놓았을 때)가 이 컴포저블의 가로 가운데, 위에서 [floor] 비율인 곳에 온다.
 */
@Composable
fun LooseBeads(pile: LoosePile, beadDiameter: Dp, floor: Float, modifier: Modifier = Modifier) {
    val count = pile.colors.size
    val fading = rememberFadingPile(pile)
    val colors = fading.colors
    val art = rememberJarArt().beads
    // 그리기 단계에서만 읽어, 옅어지는 동안 다시 구성하지 않는다
    val shown = List(MAX_LOOSE) { i ->
        animateFloatAsState(if (i < count) 1f else 0f, tween(FADE_MILLIS), label = "looseBead")
    }
    val places = remember(pile.places) { loosePlaces(pile.places) }
    val drawOrder = remember(places) { places.drawOrder() }
    val middle = places.middle()
    val layer = Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    val drawn = modifier.then(layer).drawBehind {
        val r = beadDiameter.toPx() * HALF
        val origin = Offset(size.width * HALF - middle.x * r, size.height * floor - middle.y * r * FLOOR_TILT)
        val visible = drawOrder.filter { it < colors.size && shown[it].value > 0f }
        visible.filter { places[it].up == 0f }.forEach { i ->
            val place = places[i]
            drawFloorShade(origin + Offset(place.x * r, place.z * r * FLOOR_TILT), r, shown[i].value)
        }
        visible.forEach { i ->
            val place = places[i]
            val center = origin + Offset(place.x * r, place.z * r * FLOOR_TILT - (1f + place.up) * r)
            val bead = art.image(colors[i], i, event = fading.events[i])
            drawLooseBead(art.shadow, bead, center, r, shown[i].value)
        }
    }
    Layout(modifier = drawn) { _, constraints -> layout(constraints.maxWidth, constraints.maxHeight) {} }
}

/**
 * 병 밖에 놓인 구슬들의 색과 기념일 구슬의 자리. 앞에서부터 놓이고, 맨 뒤 구슬부터 집어 간다.
 * [places] 는 하나도 집어 가지 않았을 때의 수다. 몇 알이 남든 이 수로 자리를 잡아 남은 구슬이 움직이지 않는다.
 */
@Immutable
data class LoosePile(
    val colors: List<BeadColor>,
    val places: Int = colors.size,
    val events: Map<Int, EventBead> = emptyMap(),
)

/** 지금 놓인 구슬의 색 뒤에, 방금 집어 간 구슬의 색과 모양을 이어 둔다. 옅어지는 동안에도 제 모습으로 그리기 위해서다. */
@Composable
private fun rememberFadingPile(pile: LoosePile): LoosePile {
    val last = remember { arrayOf(pile) }
    val left = pile.colors.size
    last[0] = LoosePile(
        colors = pile.colors + last[0].colors.drop(left),
        places = pile.places,
        events = last[0].events.filterKeys { it >= left } + pile.events,
    )
    return last[0]
}

/** 구슬 한 알의 자리. 단위는 구슬 반지름: 오른쪽 [x], 앞쪽 [z], 바닥에서 위로 [up]. */
internal data class LoosePlace(val x: Float, val z: Float, val up: Float = 0f)

/** 바닥에 놓인 구슬들의 한가운데 (x 는 오른쪽, y 는 앞쪽). */
internal fun List<LoosePlace>.middle(): Offset {
    val onFloor = filter { it.up == 0f }
    if (onFloor.isEmpty()) return Offset.Zero
    return Offset(onFloor.map { it.x }.average().toFloat(), onFloor.map { it.z }.average().toFloat())
}

/** 구슬이 바닥에 닿은 자리의 그늘과, 빛 반대쪽(오른쪽, 조금 뒤)으로 눕는 옅은 그림자 (2026-12-27). */
private fun DrawScope.drawFloorShade(at: Offset, r: Float, alpha: Float) {
    drawSoftShade(at + Offset(r * CAST_DX, -r * CAST_DY), Size(r * CAST_LENGTH, r * CAST_HEIGHT), CAST_ALPHA * alpha)
    drawSoftShade(at, Size(r * CONTACT_WIDTH, r * CONTACT_HEIGHT), CONTACT_ALPHA * alpha)
}

/** 가운데가 짙고 둘레로 갈수록 스러지는 납작한 그늘. 겹쳐 그린 타원의 테가 층으로 보이던 것을 바꿈 (2026-12-28). */
private fun DrawScope.drawSoftShade(center: Offset, size: Size, alpha: Float) {
    val radius = size.width * HALF
    val fade = ShadeFade.map { (at, share) -> at to ShadeColor.copy(alpha = alpha * share) }.toTypedArray()
    withTransform({ scale(scaleX = 1f, scaleY = size.height / size.width, pivot = center) }) {
        drawCircle(
            brush = Brush.radialGradient(colorStops = fade, center = center, radius = radius),
            radius = radius,
            center = center,
        )
    }
}

private fun DrawScope.drawLooseBead(
    shadowImage: ImageBitmap,
    beadImage: ImageBitmap,
    center: Offset,
    r: Float,
    alpha: Float,
) {
    fun side(scale: Float) = (r * 2f * scale).roundToInt()
    fun corner(x: Float, y: Float, side: Int) =
        IntOffset((x - side * HALF).roundToInt(), (y - side * HALF).roundToInt())
    val shadow = side(SHADOW_REACH)
    drawImage(
        image = shadowImage,
        dstOffset = corner(center.x + r * SHADOW_DX, center.y + r * SHADOW_DY, shadow),
        dstSize = IntSize(shadow, shadow),
        alpha = alpha,
        blendMode = BlendMode.SrcAtop,
    )
    val bead = side(SPRITE_SCALE)
    drawImage(
        image = beadImage,
        dstOffset = corner(center.x, center.y, bead),
        dstSize = IntSize(bead, bead),
        alpha = alpha,
        filterQuality = FilterQuality.Medium,
    )
}

/** 병 밖에 놓을 수 있는 가장 많은 구슬 수 (하루 최대 구슬 수의 가장 큰 값과 같다). */
const val MAX_LOOSE = 10

/** 정삼각형으로 맞닿은 구슬 사이의 앞뒤 간격 √3, 세 알의 무게중심까지 √3/3, 그 위 구슬의 높이 2√(2/3). */
private const val ROW = 1.732f
private const val NEST = 0.577f
private const val SECOND_FLOOR = 1.633f

/** 바닥에 놓이는 자리: 한 알과 그 둘레의 여섯 알. */
private val FloorPlaces = listOf(
    LoosePlace(0f, 0f),
    LoosePlace(2f, 0f),
    LoosePlace(1f, ROW),
    LoosePlace(-1f, ROW),
    LoosePlace(-2f, 0f),
    LoosePlace(-1f, -ROW),
    LoosePlace(1f, -ROW),
)

/** 그 위에 얹히는 자리. 마지막 하나가 맨 앞이다. */
private val TopPlaces = listOf(
    LoosePlace(-1f, -NEST, SECOND_FLOOR),
    LoosePlace(1f, -NEST, SECOND_FLOOR),
    LoosePlace(0f, 2f * NEST, SECOND_FLOOR),
)

/** 다섯 알은 넷을 깔고 하나를 얹는다. 모두 깔면 마지막 구슬이 앞 구슬에 가린다. */
private const val PYRAMID = 5

/** 구슬 [count] 알의 자리. 뒤엣것부터 집어 가므로, 마지막 자리가 가장 잘 보이는 곳이다. */
internal fun loosePlaces(count: Int): List<LoosePlace> {
    val onTop = if (count == PYRAMID) 1 else (count - FloorPlaces.size).coerceIn(0, TopPlaces.size)
    return FloorPlaces.take(count - onTop) + TopPlaces.takeLast(onTop)
}

/** 뒤에서 앞으로, 아래에서 위로 그려 앞 구슬이 뒤 구슬을 가리게 한다. */
internal fun List<LoosePlace>.drawOrder(): List<Int> =
    indices.sortedWith(compareBy({ this[it].up }, { this[it].z }))

/** 집어 간 구슬이 옅어지는 시간. 담은 구슬이 병에 떨어져 멎을 즈음 다 사라진다. */
private const val FADE_MILLIS = 800

/** 돌을 내려다보는 기울기. 벽감 그림의 카메라와 같다 (`scripts/main/render_niche.py`). */
private const val FLOOR_TILT = 0.166f
private const val HALF = 0.5f

/** 바닥에 닿은 그늘과 눕는 그림자의 크기·짙기 (구슬 반지름의 배수). 눕는 쪽은 벽감 그림의 해와 같다. */
private const val CONTACT_WIDTH = 2.1f
private const val CONTACT_HEIGHT = 0.62f
private const val CONTACT_ALPHA = 0.62f
private const val CAST_LENGTH = 2.9f
private const val CAST_HEIGHT = 0.74f
private const val CAST_ALPHA = 0.34f
private const val CAST_DX = 0.75f
private const val CAST_DY = 0.12f
private val ShadeFade = listOf(0f to 1f, 0.35f to 0.82f, 0.6f to 0.42f, 0.82f to 0.1f, 1f to 0f)
private val ShadeColor = Color(0xFF4A3A2A)
