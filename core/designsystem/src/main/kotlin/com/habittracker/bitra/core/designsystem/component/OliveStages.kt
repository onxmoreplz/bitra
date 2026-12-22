package com.habittracker.bitra.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
 * 그림은 `scripts/olive/render_olive_stages.py` 가 3D 로 만들어 실사 렌더링한다 (2026-12-22). 같은 뼈대에 곁가지와 잎이 늘어
 * 한 그루로 이어지고, 8~12단계는 꽃, 12단계부터 초록 열매, 14단계부터 검은 열매, 17단계부터 석분이다. 화분 밑동은 그림 가로 가운데에 있다.
 * 그림 높이가 곧 나무 높이이고, 화면에서는 나무 위에 24dp 만 남긴다.
 * 처음 [LAST_SHELF_STAGE] 단계까지는 맨 위 선반에 서고, 그보다 큰 나무는 목록 끝 바닥에 선다.
 * 화분 폭(dp)과 밑동 표는 `scripts/olive/pack_olive_stages.py` 가 그림을 재어 고친다.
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
        43.7f, 46.0f, 48.8f, 51.3f, 54.4f, 57.3f, 60.7f,
        63.7f, 66.5f, 69.5f, 72.9f, 76.2f, 79.4f, 82.1f,
        84.7f, 88.1f, 109.1f, 112.6f, 115.7f, 119.1f, 122.6f,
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

private const val STAGE_CONTACT_HEIGHT = 12f
private const val STAGE_CONTACT_LIFT = 0.9f
private val StageContactShadow = Color(0x33000000)

internal fun DrawScope.oliveStageSize(image: ImageBitmap, stage: Int): Size {
    val height = OliveStages.heightDp(stage) * density
    return Size(height * image.width / image.height, height)
}

/** [base] 는 화분 바닥 가운데. */
fun DrawScope.drawOliveStage(image: ImageBitmap, base: Offset, stage: Int) {
    val size = oliveStageSize(image, stage)
    drawImage(
        image = image,
        dstOffset = IntOffset((base.x - size.width / 2f).roundToInt(), (base.y - size.height).roundToInt()),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        filterQuality = FilterQuality.High,
    )
}

/** 화분 바닥이 놓인 면에 닿는 작은 그림자. */
fun DrawScope.drawOliveStageContactShadow(base: Offset, stage: Int) {
    val width = OliveStages.potWidthDp(stage) * density
    val height = STAGE_CONTACT_HEIGHT * density
    drawOval(StageContactShadow, Offset(base.x - width / 2f, base.y - height * STAGE_CONTACT_LIFT), Size(width, height))
}
