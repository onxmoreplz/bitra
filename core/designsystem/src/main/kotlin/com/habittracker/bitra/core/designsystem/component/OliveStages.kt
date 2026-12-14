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
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * 메인 화면 올리브나무의 성장 13단계 (2026-12-14, 앱을 연 시간 수로 자람 — `OliveGrowth`).
 * 단계마다 그림이 따로 있고(`olive_stage_00..12.webp`, `scripts/olive/make_olive_stages.py` 가 만든다) 화분까지 한 장이다.
 * 처음 [LAST_SHELF_STAGE] 단계까지는 맨 위 선반에 서고, 그보다 큰 나무는 선반 높이를 넘어서 목록 끝 바닥에 선다.
 * 배율 상수는 그림 생성 스크립트의 `SCALE_MIN`/`SCALE_MAX`/`STAGES` 와 같아야 한다.
 */
object OliveStages {
    const val COUNT = 13

    /** 이 단계까지는 선반 위에 선다 (배율 약 1.2 — 위 머리줄과 다이어리 사이 여백에 들어가는 한계). */
    const val LAST_SHELF_STAGE = 6

    private const val MIN_SCALE = 0.55f
    private const val MAX_SCALE = 2.6f

    /** 배율 1.0 일 때 그림 높이(dp). 처음 올리브 그림(폭 96dp, 높이 163dp)에서 위를 8dp 덜어 낸 높이다. */
    private const val HEIGHT_DP = 155f

    /** 화분은 나무보다 덜 커진다: 그림 생성 스크립트의 `ps = s ** 0.55`. */
    private const val POT_GROWTH = 0.55f
    private const val POT_BODY_PX = 254f
    private const val PLANT_WIDTH_PX = 456f

    private val drawables = intArrayOf(
        R.drawable.olive_stage_00, R.drawable.olive_stage_01, R.drawable.olive_stage_02,
        R.drawable.olive_stage_03, R.drawable.olive_stage_04, R.drawable.olive_stage_05,
        R.drawable.olive_stage_06, R.drawable.olive_stage_07, R.drawable.olive_stage_08,
        R.drawable.olive_stage_09, R.drawable.olive_stage_10, R.drawable.olive_stage_11,
        R.drawable.olive_stage_12,
    )

    fun scale(stage: Int): Float = MIN_SCALE * (MAX_SCALE / MIN_SCALE).pow(clamp(stage) / (COUNT - 1).toFloat())

    fun heightDp(stage: Int): Float = HEIGHT_DP * scale(stage)

    fun isOnShelf(stage: Int): Boolean = clamp(stage) <= LAST_SHELF_STAGE

    /** 그림 폭 대비 화분 몸통 폭. 바닥 접촉 그림자 크기를 정한다. */
    fun potWidthRatio(stage: Int): Float = POT_BODY_PX / PLANT_WIDTH_PX * scale(stage).pow(POT_GROWTH - 1f)

    internal fun drawableOf(stage: Int): Int = drawables[clamp(stage)]

    private fun clamp(stage: Int): Int = stage.coerceIn(0, COUNT - 1)
}

@Composable
fun rememberOliveStage(stage: Int): ImageBitmap = ImageBitmap.imageResource(OliveStages.drawableOf(stage))

private const val STAGE_SHADOW_SHIFT = 34f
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
    val shift = if (shadow) STAGE_SHADOW_SHIFT * density * OliveStages.scale(stage) else 0f
    drawImage(
        image = image,
        dstOffset = IntOffset((base.x - size.width / 2f + shift).roundToInt(), (base.y - size.height).roundToInt()),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        filterQuality = FilterQuality.High,
        colorFilter = if (shadow) ColorFilter.tint(StageWallShadow, BlendMode.SrcIn) else null,
    )
}

/** 화분 바닥이 놓인 면에 닿는 작은 그림자. */
fun DrawScope.drawOliveStageContactShadow(image: ImageBitmap, base: Offset, stage: Int) {
    val width = stageSize(image, stage).width * OliveStages.potWidthRatio(stage)
    val height = STAGE_CONTACT_HEIGHT * density
    drawOval(StageContactShadow, Offset(base.x - width / 2f, base.y - height * STAGE_CONTACT_LIFT), Size(width, height))
}
