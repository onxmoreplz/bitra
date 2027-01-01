package com.habittracker.bitra.core.designsystem.component

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * 나무가 벽에 드리우는 흐린 그림자 (2026-12-22). 나무 그림의 윤곽을 작게 줄여 한 번만 흐려 두고 늘여 그린다.
 * 전에는 그림을 아홉 번 비켜 겹쳐 가장자리가 층층이 보였다. blur 는 Android 12 부터라 쓰지 않는다.
 */
@Composable
fun rememberOliveWallShadow(plant: ImageBitmap): ImageBitmap = remember(plant) { softShadow(plant) }

/** [base] 는 화분 바닥 가운데. 빛이 왼쪽 위에서 와 그림자는 오른쪽으로 밀리고, [sun] 만큼 짙다. */
fun DrawScope.drawOliveWallShadow(shadow: ImageBitmap, plant: ImageBitmap, base: Offset, stage: Int, sun: Float = 1f) {
    val size = oliveStageSize(plant, stage)
    val unit = size.width / SHADOW_WIDTH
    val shift = SHADOW_SHIFT * density * OliveStages.heightDp(stage) / SHADOW_REF_HEIGHT
    drawImage(
        image = shadow,
        dstOffset = IntOffset(
            (base.x - size.width / 2f - SHADOW_PAD * unit + shift).roundToInt(),
            (base.y - size.height - SHADOW_PAD * unit).roundToInt(),
        ),
        dstSize = IntSize((shadow.width * unit).roundToInt(), (shadow.height * unit).roundToInt()),
        alpha = SHADOW_ALPHA * sun,
        filterQuality = FilterQuality.Medium,
    )
}

/**
 * 벽에 비친 나무 그림자 하나를 [height] 키로, 화분 바닥 가운데가 [foot] 에 오게 그린다 (2027-01-01).
 * 올리브나무 창에서 아직 오지 않은 모습을 미리 비춘다.
 */
fun DrawScope.drawOliveOmen(shadow: ImageBitmap, plant: ImageBitmap, foot: Offset, height: Float, tint: Color) {
    val width = height * plant.width / plant.height
    val unit = width / SHADOW_WIDTH
    drawImage(
        image = shadow,
        dstOffset = IntOffset(
            (foot.x - width / 2f - SHADOW_PAD * unit).roundToInt(),
            (foot.y - height - SHADOW_PAD * unit).roundToInt(),
        ),
        dstSize = IntSize((shadow.width * unit).roundToInt(), (shadow.height * unit).roundToInt()),
        colorFilter = ColorFilter.tint(tint, BlendMode.SrcIn),
        filterQuality = FilterQuality.Medium,
    )
}

private fun softShadow(plant: ImageBitmap): ImageBitmap {
    val height = SHADOW_WIDTH * plant.height / plant.width
    val small = Bitmap.createBitmap(
        SHADOW_WIDTH + SHADOW_PAD * 2,
        height + SHADOW_PAD * 2,
        Bitmap.Config.ARGB_8888,
    )
    val area = RectF(0f, 0f, SHADOW_WIDTH.toFloat(), height.toFloat()).apply {
        offset(SHADOW_PAD.toFloat(), SHADOW_PAD.toFloat())
    }
    Canvas(small).drawBitmap(plant.asAndroidBitmap(), null, area, Paint(Paint.FILTER_BITMAP_FLAG))
    val pixels = IntArray(small.width * small.height)
    small.getPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
    var alpha = IntArray(pixels.size) { pixels[it] ushr ALPHA_SHIFT }
    repeat(BLUR_PASSES) {
        // 가로로 흐리며 가로·세로를 바꿔 담으므로, 두 번 하면 제자리로 돌아온다
        alpha = blurTransposed(alpha, small.width, small.height)
        alpha = blurTransposed(alpha, small.height, small.width)
    }
    for (i in pixels.indices) pixels[i] = alpha[i] shl ALPHA_SHIFT
    small.setPixels(pixels, 0, small.width, 0, 0, small.width, small.height)
    return small.asImageBitmap()
}

/** [width]×[height] 를 가로로 평균 내어, 가로와 세로를 바꾼 배열로 돌려준다. */
private fun blurTransposed(source: IntArray, width: Int, height: Int): IntArray {
    val out = IntArray(source.size)
    for (y in 0 until height) {
        for (x in 0 until width) out[x * height + y] = rowAverage(source, y * width, width, x)
    }
    return out
}

/** [row] 에서 시작하는 줄의 [x] 둘레 평균. 그림 밖은 투명(0)으로 센다. */
private fun rowAverage(source: IntArray, row: Int, width: Int, x: Int): Int {
    var sum = 0
    for (k in maxOf(0, x - BLUR_RADIUS)..minOf(width - 1, x + BLUR_RADIUS)) sum += source[row + k]
    return sum / (BLUR_RADIUS * 2 + 1)
}

private const val SHADOW_WIDTH = 72
private const val SHADOW_PAD = 14
private const val SHADOW_SHIFT = 22f
private const val SHADOW_ALPHA = 0.12f

/** 그림자 밀림은 그림 높이 155dp 를 기준으로 나무 높이에 비례한다. */
private const val SHADOW_REF_HEIGHT = 155f
private const val BLUR_RADIUS = 2
private const val BLUR_PASSES = 2
private const val ALPHA_SHIFT = 24
