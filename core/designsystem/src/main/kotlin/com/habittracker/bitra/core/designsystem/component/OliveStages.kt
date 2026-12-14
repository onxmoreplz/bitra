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
 * 메인 화면 올리브나무의 성장 22단계 (2026-12-14, 앱을 연 시간 수로 자람 — `OliveGrowth`).
 * 0단계는 안내 2장의 올리브(`olive_plant.webp`)를 그대로 쓰고, 나머지는 `scripts/olive/make_olive_giant_mock.py --emit` 가 만든다.
 * 그림 위쪽의 투명 여백은 잘라 두었으므로 그림 높이가 곧 나무 높이이고, 화면에서는 나무 위에 24dp 만 남긴다.
 * 처음 [LAST_SHELF_STAGE] 단계까지는 맨 위 선반에 서고, 그보다 큰 나무는 선반 높이를 넘어서 목록 끝 바닥에 선다.
 * 높이·화분 폭(dp)은 그림 생성 스크립트가 출력한 표를 그대로 옮긴 값이다.
 */
object OliveStages {
    const val COUNT = 22

    /** 이 단계까지는 선반 위에 선다 (높이 190dp 이하 — 이전 선반 윗공간 한계와 같다). */
    const val LAST_SHELF_STAGE = 2

    private val heights = floatArrayOf(
        163.0f, 169.6f, 178.2f, 201.1f, 211.6f, 224.4f,
        238.4f, 254.5f, 270.0f, 284.6f, 300.4f, 317.1f,
        334.6f, 352.2f, 369.8f, 388.6f, 406.5f, 425.2f,
        443.4f, 461.0f, 477.1f, 492.0f,
    )

    private val potWidths = floatArrayOf(
        56.0f, 80.3f, 82.1f, 84.2f, 86.5f, 89.0f,
        91.7f, 94.6f, 97.7f, 101.0f, 104.4f, 108.0f,
        111.6f, 115.4f, 119.2f, 123.0f, 126.7f, 130.4f,
        134.0f, 137.4f, 140.5f, 143.3f,
    )

    private val drawables = intArrayOf(
        R.drawable.olive_stage_00, R.drawable.olive_stage_01, R.drawable.olive_stage_02, R.drawable.olive_stage_03, 
        R.drawable.olive_stage_04, R.drawable.olive_stage_05, R.drawable.olive_stage_06, R.drawable.olive_stage_07, 
        R.drawable.olive_stage_08, R.drawable.olive_stage_09, R.drawable.olive_stage_10, R.drawable.olive_stage_11, 
        R.drawable.olive_stage_12, R.drawable.olive_stage_13, R.drawable.olive_stage_14, R.drawable.olive_stage_15, 
        R.drawable.olive_stage_16, R.drawable.olive_stage_17, R.drawable.olive_stage_18, R.drawable.olive_stage_19, 
        R.drawable.olive_stage_20, R.drawable.olive_stage_21,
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
private val StageWallShadow = Color(0x226E503D)
private val StageContactShadow = Color(0x33000000)

private fun DrawScope.stageSize(image: ImageBitmap, stage: Int): Size {
    val height = OliveStages.heightDp(stage) * density
    return Size(height * image.width / image.height, height)
}

/** [base] 는 화분 바닥 가운데. [shadow] 면 벽에 비친 옅은 그림자(선반 위 나무만 쓴다). */
fun DrawScope.drawOliveStage(image: ImageBitmap, base: Offset, stage: Int, shadow: Boolean) {
    val size = stageSize(image, stage)
    val shift = if (shadow) STAGE_SHADOW_SHIFT * density * OliveStages.heightDp(stage) / STAGE_SHADOW_REF_HEIGHT else 0f
    drawImage(
        image = image,
        dstOffset = IntOffset((base.x - size.width / 2f + shift).roundToInt(), (base.y - size.height).roundToInt()),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        filterQuality = FilterQuality.High,
        colorFilter = if (shadow) ColorFilter.tint(StageWallShadow, BlendMode.SrcIn) else null,
    )
}

/** 화분 바닥이 놓인 면에 닿는 작은 그림자. */
fun DrawScope.drawOliveStageContactShadow(base: Offset, stage: Int) {
    val width = OliveStages.potWidthDp(stage) * density
    val height = STAGE_CONTACT_HEIGHT * density
    drawOval(StageContactShadow, Offset(base.x - width / 2f, base.y - height * STAGE_CONTACT_LIFT), Size(width, height))
}
