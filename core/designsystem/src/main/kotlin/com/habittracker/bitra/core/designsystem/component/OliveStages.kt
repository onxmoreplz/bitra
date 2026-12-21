package com.habittracker.bitra.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.habittracker.bitra.core.designsystem.R
import kotlin.math.roundToInt

/**
 * 메인 화면 올리브나무의 성장 21단계 (앱을 연 시간 수로 자람 — `OliveGrowth`). 코드의 단계 0~20 이 화면의 1~21단계다.
 * 그림은 `scripts/olive/make_olive_stages_from_sheet.py` 가 성장 시안(2026-12-21)에서 만든다. 1·4·7·10·13·17·21단계는
 * 시안 그대로이고 사이 단계는 잎·꽃·열매를 조금씩 더한다. 잎 양은 앞 단계보다 줄지 않게 맞춘다. 화분 밑동은 그림 가로 가운데에 있다.
 * 그림 높이가 곧 나무 높이이고, 화면에서는 나무 위에 24dp 만 남긴다.
 * 처음 [LAST_SHELF_STAGE] 단계까지는 맨 위 선반에 서고, 그보다 큰 나무는 목록 끝 바닥에 선다.
 * 높이·화분 폭(dp)은 그림 생성 스크립트가 출력한 표를 그대로 옮긴 값이다.
 */
object OliveStages {
    const val COUNT = 21

    /** 이 단계까지는 선반 위에 선다 (높이 190dp 이하 — 이전 선반 윗공간 한계와 같다). */
    const val LAST_SHELF_STAGE = 2

    private val heights = floatArrayOf(
        165.5f, 177.0f, 188.5f, 200.0f, 217.8f, 235.7f,
        253.5f, 273.3f, 293.2f, 313.0f, 333.3f, 353.7f,
        374.0f, 393.5f, 413.0f, 432.5f, 452.0f, 474.8f,
        497.5f, 520.2f, 543.0f,
    )

    private val potWidths = floatArrayOf(
        47.5f, 51.0f, 54.5f, 56.5f, 61.5f, 66.5f,
        65.0f, 70.0f, 75.5f, 79.0f, 84.0f, 89.0f,
        89.0f, 94.0f, 98.0f, 103.0f, 96.5f, 101.4f,
        106.0f, 111.6f, 101.5f,
    )

    private val drawables = intArrayOf(
        R.drawable.olive_stage_00, R.drawable.olive_stage_01, R.drawable.olive_stage_02, R.drawable.olive_stage_03, 
        R.drawable.olive_stage_04, R.drawable.olive_stage_05, R.drawable.olive_stage_06, R.drawable.olive_stage_07, 
        R.drawable.olive_stage_08, R.drawable.olive_stage_09, R.drawable.olive_stage_10, R.drawable.olive_stage_11, 
        R.drawable.olive_stage_12, R.drawable.olive_stage_13, R.drawable.olive_stage_14, R.drawable.olive_stage_15, 
        R.drawable.olive_stage_16, R.drawable.olive_stage_17, R.drawable.olive_stage_18, R.drawable.olive_stage_19, 
        R.drawable.olive_stage_20,
    )

    fun heightDp(stage: Int): Float = heights[clamp(stage)]

    fun isOnShelf(stage: Int): Boolean = clamp(stage) <= LAST_SHELF_STAGE

    /** 화분 윗폭(dp). 바닥 접촉 그림자 크기를 정한다. */
    fun potWidthDp(stage: Int): Float = potWidths[clamp(stage)]

    internal fun drawableOf(stage: Int): Int = drawables[clamp(stage)]

    private fun clamp(stage: Int): Int = stage.coerceIn(0, COUNT - 1)
}

@Composable
fun rememberOliveStage(stage: Int): ImageBitmap = ImageBitmap.imageResource(OliveStages.drawableOf(stage))

private const val STAGE_SHADOW_SHIFT = 34f

/** 그림자 밀림은 예전 배율 1.0(그림 높이 155dp)을 기준으로 나무 높이에 비례한다. */
private const val STAGE_SHADOW_REF_HEIGHT = 155f
private const val STAGE_CONTACT_HEIGHT = 12f
private const val STAGE_CONTACT_LIFT = 0.9f
// 벽에 비친 그림자는 중립 회색을 여러 번 조금씩 비켜 겹쳐 가장자리를 흐린다 (2026-12-16 시안, 갈색 한 장은 또렷하고 누렇게 보였다)
private val StageWallShadow = Color(0x04000000)
private val SHADOW_SPREAD = floatArrayOf(-2.5f, 0f, 2.5f)
private val StageContactShadow = Color(0x33000000)

private fun DrawScope.stageSize(image: ImageBitmap, stage: Int): Size {
    val height = OliveStages.heightDp(stage) * density
    return Size(height * image.width / image.height, height)
}

/** [base] 는 화분 바닥 가운데. [shadow] 면 벽에 비친 옅은 그림자(선반 위 나무만 쓴다). */
fun DrawScope.drawOliveStage(image: ImageBitmap, base: Offset, stage: Int, shadow: Boolean) {
    val size = stageSize(image, stage)
    if (!shadow) {
        drawStageImage(image, base, size, Offset.Zero, null)
        return
    }
    val shift = STAGE_SHADOW_SHIFT * density * OliveStages.heightDp(stage) / STAGE_SHADOW_REF_HEIGHT
    val tint = ColorFilter.tint(StageWallShadow, BlendMode.SrcIn)
    SHADOW_SPREAD.forEach { dx ->
        SHADOW_SPREAD.forEach { dy ->
            drawStageImage(image, base, size, Offset(shift + dx * density, dy * density), tint)
        }
    }
}

private fun DrawScope.drawStageImage(image: ImageBitmap, base: Offset, size: Size, shift: Offset, tint: ColorFilter?) {
    drawImage(
        image = image,
        dstOffset = IntOffset(
            (base.x - size.width / 2f + shift.x).roundToInt(),
            (base.y - size.height + shift.y).roundToInt(),
        ),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        filterQuality = FilterQuality.High,
        colorFilter = tint,
    )
}

/**
 * 화분 받침 (2026-12-16 시안): 화분 밑동보다 한 둘레 넓은 토분 접시. [front] 가 false 면 화분 뒤에 깔리는 안쪽 면,
 * true 면 화분 밑동을 가리는 앞쪽 테두리다. [floor] 는 화분을 그리는 기준(그림 가운데) 아래의 받침 바닥이고,
 * 화분은 [OLIVE_SAUCER_LIFT] 만큼 올려 세운다.
 * 받침의 가운데·폭은 그림에서 잰 화분 밑동에 맞춘다.
 */
fun DrawScope.drawOliveSaucer(image: ImageBitmap, floor: Offset, stage: Int, front: Boolean) {
    val index = stage.coerceIn(0, POT_BOTTOM_CENTER.size - 1)
    val imageWidth = stageSize(image, stage).width
    val width = imageWidth * POT_BOTTOM_WIDTH[index] * SAUCER_WIDTH
    val centerX = floor.x + imageWidth * (POT_BOTTOM_CENTER[index] - HALF)
    val depth = SAUCER_DEPTH * density
    val rim = SAUCER_RIM * density
    val rimTop = floor.y - rim
    val left = centerX - width / 2f
    if (!front) {
        drawOval(
            StageContactShadow,
            Offset(left + 2 * density, floor.y - depth * SAUCER_SHADOW_RISE),
            Size(width, depth),
        )
        drawOval(SaucerRimTop, Offset(left, rimTop - depth / 2f), Size(width, depth))
        val inset = SAUCER_LIP * density
        drawOval(
            SaucerInside,
            Offset(left + inset, rimTop - depth / 2f + inset * SAUCER_INSIDE_DROP),
            Size(width - inset * 2, depth - inset),
        )
        return
    }
    val band = androidx.compose.ui.graphics.Path().apply {
        moveTo(left, rimTop)
        arcTo(
            androidx.compose.ui.geometry.Rect(left, rimTop - depth / 2f, left + width, rimTop + depth / 2f),
            HALF_TURN,
            -HALF_TURN,
            false,
        )
        lineTo(left + width - SAUCER_TAPER * density, floor.y)
        arcTo(
            androidx.compose.ui.geometry.Rect(
                left + SAUCER_TAPER * density,
                floor.y - depth / 2f,
                left + width - SAUCER_TAPER * density,
                floor.y + depth / 2f,
            ),
            0f,
            HALF_TURN,
            false,
        )
        close()
    }
    drawPath(
        path = band,
        brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
            listOf(SaucerLight, SaucerMid, SaucerDark),
            startX = left,
            endX = left + width,
        ),
    )
}

/** 화분을 받침 안에 앉힐 때 화분 바닥을 받침 바닥보다 올리는 양(dp). */
const val OLIVE_SAUCER_LIFT = 2f
private const val SAUCER_WIDTH = 1.8f
private const val HALF = 0.5f

// 단계 그림마다 잰 화분 밑동(맨 아래에서 그림 높이 2% 위)의 가운데·폭, 그림 폭에 대한 비율 (scripts/olive 그림이 바뀌면 다시 잰다)
private val POT_BOTTOM_CENTER = floatArrayOf(
    0.500f, 0.500f, 0.498f, 0.500f, 0.498f, 0.500f, 0.498f, 0.500f, 0.498f, 0.499f, 0.500f,
    0.501f, 0.499f, 0.499f, 0.501f, 0.500f, 0.499f, 0.501f, 0.499f, 0.500f, 0.501f,
)
private val POT_BOTTOM_WIDTH = floatArrayOf(
    0.283f, 0.289f, 0.264f, 0.362f, 0.352f, 0.371f, 0.335f, 0.320f, 0.326f, 0.298f, 0.280f,
    0.296f, 0.334f, 0.334f, 0.334f, 0.309f, 0.300f, 0.299f, 0.298f, 0.290f, 0.337f,
)
private const val SAUCER_DEPTH = 8f
private const val SAUCER_RIM = 4.5f
private const val SAUCER_LIP = 2.2f
private const val SAUCER_TAPER = 3f
private const val SAUCER_SHADOW_RISE = 0.45f
private const val SAUCER_INSIDE_DROP = 0.4f
private const val HALF_TURN = 180f
private val SaucerRimTop = Color(0xFFD4916A)
private val SaucerInside = Color(0xFFA9653F)
private val SaucerLight = Color(0xFFCB8862)
private val SaucerMid = Color(0xFFB9764F)
private val SaucerDark = Color(0xFF9C5E3C)

/** 화분 바닥이 놓인 면에 닿는 작은 그림자. */
fun DrawScope.drawOliveStageContactShadow(base: Offset, stage: Int) {
    val width = OliveStages.potWidthDp(stage) * density
    val height = STAGE_CONTACT_HEIGHT * density
    drawOval(StageContactShadow, Offset(base.x - width / 2f, base.y - height * STAGE_CONTACT_LIFT), Size(width, height))
}
