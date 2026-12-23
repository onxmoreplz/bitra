package com.habittracker.bitra.core.jarscene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.model.BeadColor
import kotlin.math.roundToInt

/**
 * 병 밖에 가만히 놓인 구슬 몇 알 (2026-12-23, 상세 화면의 접시). 병 안 구슬과 같은 그림이다.
 * 한 알을 가운데 두고 여섯 알이 둘러앉고, 여덟째부터는 그 위에 얹힌다. 움직이지 않으므로 물리를 돌리지 않는다.
 *
 * 구슬 밑이 닿는 바닥의 한가운데가 이 컴포저블의 가로 가운데, 위에서 [floor] 비율인 곳에 온다.
 */
@Composable
fun LooseBeads(pile: LoosePile, beadDiameter: Dp, floor: Float, modifier: Modifier = Modifier) {
    val colors = pile.colors
    val art = rememberJarArt().beads
    val places = remember(colors.size) { loosePlaces(colors.size) }
    val layer = Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    val drawn = modifier.then(layer).drawBehind {
        val r = beadDiameter.toPx() * HALF
        val origin = Offset(size.width * HALF, size.height * floor)
        places.filter { it.up == 0f }.forEach { drawFloorShade(origin + Offset(it.x * r, it.z * r * FLOOR_TILT), r) }
        // 뒤에서 앞으로, 아래에서 위로 그려 앞 구슬이 뒤 구슬을 가리게 한다
        places.indices.sortedWith(compareBy({ places[it].up }, { places[it].z })).forEach { i ->
            val place = places[i]
            val center = origin + Offset(place.x * r, place.z * r * FLOOR_TILT - (1f + place.up) * r)
            drawLooseBead(art, colors[i], i, center, r)
        }
    }
    Layout(modifier = drawn) { _, constraints -> layout(constraints.maxWidth, constraints.maxHeight) {} }
}

/** 병 밖에 놓인 구슬들의 색. 앞에서부터 놓이고, 맨 뒤 구슬부터 집어 간다. */
@Immutable
data class LoosePile(val colors: List<BeadColor>)

/** 구슬 한 알의 자리. 단위는 구슬 반지름: 오른쪽 [x], 앞쪽 [z], 바닥에서 위로 [up]. */
internal data class LoosePlace(val x: Float, val z: Float, val up: Float = 0f)

/** [count] 알의 자리. 바닥에 놓인 구슬들의 한가운데가 (0, 0) 이다. [MAX_LOOSE] 보다 많으면 거기까지만 놓는다. */
internal fun loosePlaces(count: Int): List<LoosePlace> {
    val taken = LoosePlaces.take(count)
    val onFloor = taken.filter { it.up == 0f }
    if (onFloor.isEmpty()) return emptyList()
    val midX = onFloor.map { it.x }.average().toFloat()
    val midZ = onFloor.map { it.z }.average().toFloat()
    return taken.map { it.copy(x = it.x - midX, z = it.z - midZ) }
}

/** 구슬이 바닥에 닿은 자리의 옅은 그늘. */
private fun DrawScope.drawFloorShade(at: Offset, r: Float) {
    repeat(SHADE_LAYERS) { layer ->
        val w = r * 2f * (1f - layer * SHADE_STEP)
        val h = w * SHADE_FLATTEN
        drawOval(ShadeColor, Offset(at.x - w * HALF, at.y - h * HALF), Size(w, h))
    }
}

private fun DrawScope.drawLooseBead(art: BeadArt, color: BeadColor, index: Int, center: Offset, r: Float) {
    fun side(scale: Float) = (r * 2f * scale).roundToInt()
    fun corner(x: Float, y: Float, side: Int) =
        IntOffset((x - side * HALF).roundToInt(), (y - side * HALF).roundToInt())
    val shadow = side(SHADOW_REACH)
    drawImage(
        image = art.shadow,
        dstOffset = corner(center.x + r * SHADOW_DX, center.y + r * SHADOW_DY, shadow),
        dstSize = IntSize(shadow, shadow),
        blendMode = BlendMode.SrcAtop,
    )
    val bead = side(SPRITE_SCALE)
    drawImage(
        image = art.image(color, index),
        dstOffset = corner(center.x, center.y, bead),
        dstSize = IntSize(bead, bead),
        filterQuality = FilterQuality.Medium,
    )
}

/** 접시에 놓을 수 있는 가장 많은 구슬 수 (하루 최대 구슬 수의 가장 큰 값과 같다). */
const val MAX_LOOSE = 10

/** 정삼각형으로 맞닿은 구슬 사이의 앞뒤 간격 √3, 세 알의 무게중심까지 √3/3, 그 위 구슬의 높이 2√(2/3). */
private const val ROW = 1.732f
private const val NEST = 0.577f
private const val SECOND_FLOOR = 1.633f

private val LoosePlaces = listOf(
    LoosePlace(0f, 0f),
    LoosePlace(2f, 0f),
    LoosePlace(1f, ROW),
    LoosePlace(-1f, ROW),
    LoosePlace(-2f, 0f),
    LoosePlace(-1f, -ROW),
    LoosePlace(1f, -ROW),
    LoosePlace(1f, NEST, SECOND_FLOOR),
    LoosePlace(-1f, NEST, SECOND_FLOOR),
    LoosePlace(0f, -2f * NEST, SECOND_FLOOR),
)

/** 상판을 내려다보는 기울기. 콘솔 그림의 카메라와 같다 (`scripts/main/render_console.py`). */
private const val FLOOR_TILT = 0.166f
private const val HALF = 0.5f
private const val SHADE_LAYERS = 3
private const val SHADE_STEP = 0.26f
private const val SHADE_FLATTEN = 0.3f
private val ShadeColor = Color(0x1A4A3A2A)
