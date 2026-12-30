package com.habittracker.bitra.core.designsystem.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import kotlin.math.roundToInt

/**
 * 맨 위 선반의 모래시계. 평소에는 모래가 모두 아래에 내려와 있다 (2026-12-27 사용자 결정, 시간대마다 내려가던 것을 바꿈).
 * 타이머가 흐르는 동안에는 위 칸에 남은 모래를 [quarters] 로 받아 4분의 1씩 줄어든다.
 * 그림은 `scripts/main/render_hourglass.py` 가 3D 로 만든다: 유리 뒤의 벽이 비치도록 투명하다.
 */
@Composable
fun Hourglass(quarters: Int, contentDescription: String?, modifier: Modifier = Modifier) {
    Crossfade(
        targetState = HourglassArt[quarters.coerceIn(HourglassArt.indices)],
        animationSpec = tween(LIGHT_TURN_MILLIS),
        label = "hourglass",
        modifier = modifier,
    ) { art ->
        Image(
            painter = painterResource(art),
            contentDescription = contentDescription,
            // 선반 칸보다 키가 크다: 줄이지 않고 바닥을 맞춘 채 위로 넘치게 둔다
            modifier = Modifier
                .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                .size(HourglassWidth, HourglassHeight),
        )
    }
}

/**
 * 볕이 든 벽에 비친 모래시계의 그림자 (2026-12-30 시안). [Hourglass] 와 같은 상자를 채우며, 선반 뒤 모서리 위에서 끝난다.
 */
@Composable
fun HourglassCast(light: RoomLight, modifier: Modifier = Modifier) {
    val cast = ImageBitmap.imageResource(R.drawable.hourglass_cast)
    Canvas(modifier = modifier) {
        val left = size.width / 2f - HourglassWidth.toPx() / 2f + CastRight.toPx()
        val top = size.height - HourglassHeight.toPx() + CastDown.toPx()
        val shelf = size.height - ShelfEdge.toPx()
        clipRect(left = -size.width, top = -size.height, right = size.width * 2f, bottom = shelf) {
            drawImage(
                image = cast,
                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(HourglassWidth.roundToPx(), HourglassHeight.roundToPx()),
                alpha = CAST_ALPHA * light.sun,
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/** 위 칸에 모래가 없는 것부터 가득 찬 것까지, 4분의 1씩. */
private val HourglassArt = listOf(
    R.drawable.hourglass_empty,
    R.drawable.hourglass_quarter,
    R.drawable.hourglass_half,
    R.drawable.hourglass_three_quarters,
    R.drawable.hourglass_full,
)

/** 둘레의 그림자까지 담은 그림 크기. 유리는 아래 줄의 병과 키가 비슷하다 (2026-12-27, 60×75 에서 키움). */
private val HourglassWidth = 72.dp
private val HourglassHeight = 90.dp

/** 그림자가 물건에서 오른쪽 아래로 밀린 거리와, 물건이 선 줄에서 선반 뒤 모서리까지의 높이. */
private val CastRight = 36.dp
private val CastDown = 12.dp
private val ShelfEdge = 10.dp
private const val CAST_ALPHA = 0.34f

/** 유리 바닥이 판자 윗면 가운데에 닿게 내리는 길이. */
val HourglassSink = 6.dp
