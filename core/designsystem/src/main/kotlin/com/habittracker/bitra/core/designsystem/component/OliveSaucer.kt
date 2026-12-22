package com.habittracker.bitra.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.R
import kotlin.math.roundToInt

/** 화분 받침 그림 두 장: 화분 뒤에 까는 [whole] 과, 화분 밑동을 가리는 앞쪽 테두리 [front]. */
@Immutable
class OliveSaucer internal constructor(internal val whole: ImageBitmap, internal val front: ImageBitmap)

@Composable
fun rememberOliveSaucer(): OliveSaucer {
    val whole = ImageBitmap.imageResource(R.drawable.olive_saucer_back)
    val front = ImageBitmap.imageResource(R.drawable.olive_saucer_front)
    return remember(whole, front) { OliveSaucer(whole, front) }
}

/**
 * 토분 받침 (2026-12-22, `scripts/main/render_props.py` 가 렌더링): 화분 밑동보다 한 둘레 넓은 접시.
 * [front] 가 false 면 화분 뒤에 까는 전체, true 면 화분 밑동을 가리는 앞쪽 테두리다. [floor] 는 화분을 그리는
 * 기준(그림 가운데) 아래의 받침 바닥이고, 화분은 [OLIVE_SAUCER_LIFT] 만큼 올려 세운다.
 * 받침의 가운데·폭은 [plant] 그림에서 잰 화분 밑동에 맞춘다.
 */
fun DrawScope.drawOliveSaucer(saucer: OliveSaucer, plant: ImageBitmap, floor: Offset, stage: Int, front: Boolean) {
    val index = stage.coerceIn(0, POT_BOTTOM_CENTER.size - 1)
    val plantWidth = oliveStageSize(plant, stage).width
    val image = if (front) saucer.front else saucer.whole
    val scale = plantWidth * POT_BOTTOM_WIDTH[index] * SAUCER_WIDTH / SAUCER_ART_DIAMETER / image.width
    val centerX = floor.x + plantWidth * (POT_BOTTOM_CENTER[index] - HALF)
    drawImage(
        image = image,
        dstOffset = IntOffset(
            (centerX - image.width * scale / 2f).roundToInt(),
            (floor.y - image.height * scale * SAUCER_ART_FLOOR).roundToInt(),
        ),
        dstSize = IntSize((image.width * scale).roundToInt(), (image.height * scale).roundToInt()),
        filterQuality = FilterQuality.High,
    )
}

/** 화분을 받침 안에 앉힐 때 화분 바닥을 받침 바닥보다 올리는 양(dp). */
const val OLIVE_SAUCER_LIFT = 2f
private const val SAUCER_WIDTH = 1.8f
private const val HALF = 0.5f

/** 받침 그림(60×22dp)에서 접시 지름이 차지하는 비율과, 접시 바닥 가운데의 높이 비율. */
private const val SAUCER_ART_DIAMETER = 48f / 60f
private const val SAUCER_ART_FLOOR = 14f / 22f

// 단계 그림마다 잰 화분 밑동(맨 아래에서 그림 높이 2% 위)의 가운데·폭, 그림 폭에 대한 비율 (scripts/olive 그림이 바뀌면 다시 잰다)
private val POT_BOTTOM_CENTER = floatArrayOf(
    0.499f, 0.500f, 0.499f, 0.500f, 0.499f, 0.499f, 0.500f,
    0.500f, 0.500f, 0.499f, 0.499f, 0.499f, 0.499f, 0.499f,
    0.499f, 0.499f, 0.500f, 0.499f, 0.499f, 0.499f, 0.499f,
)
private val POT_BOTTOM_WIDTH = floatArrayOf(
    0.291f, 0.296f, 0.266f, 0.257f, 0.264f, 0.263f, 0.263f,
    0.265f, 0.263f, 0.267f, 0.266f, 0.271f, 0.271f, 0.274f,
    0.275f, 0.255f, 0.362f, 0.357f, 0.363f, 0.363f, 0.360f,
)
