package com.habittracker.bitra.core.designsystem.component

import android.content.res.Resources
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.BeadColor

/**
 * 흰 바탕에 놓인 구슬 (2026-12-24, 기록 화면). 병 안에서 쓰는 구슬 사진에 오른쪽 아래로 번지는 옅은 그림자를 미리 붙여 둔다.
 * 한 해 치 수백 알을 8~40dp 로 그리므로, 줄여도 결이 거칠어지지 않게 절반씩 줄인 그림을 함께 만들어 가까운 크기를 쓴다.
 */
@Immutable
class BeadSprites internal constructor(
    private val wood: List<ImageBitmap>,
    private val white: List<ImageBitmap>,
) {
    /** [side] px 로 그릴 때 쓸 그림: 그보다 작지 않은 것 가운데 가장 작은 것. */
    internal fun pick(color: BeadColor, side: Float): ImageBitmap {
        val sizes = if (color == BeadColor.WOOD) wood else white
        return sizes.lastOrNull { it.width >= side } ?: sizes.first()
    }
}

@Composable
fun rememberBeadSprites(): BeadSprites {
    val resources = LocalContext.current.resources
    return remember(resources) {
        BeadSprites(
            wood = halves(withShadow(resources, R.drawable.bead_dot_wood)),
            white = halves(withShadow(resources, R.drawable.bead_dot_white)),
        )
    }
}

/** 지름 [diameter] px 인 구슬을 [center] 에 놓는다. 그림자는 지름 밖 오른쪽 아래로 조금 넘친다. [colorFilter] 로 물들일 수 있다. */
fun DrawScope.drawBead(
    sprites: BeadSprites,
    color: BeadColor,
    center: Offset,
    diameter: Float,
    colorFilter: ColorFilter? = null,
) {
    val side = diameter * SPRITE_SCALE
    // 그림 안에서 구슬은 왼쪽 위로 치우쳐 있다 (오른쪽 아래가 그림자 자리)
    val shift = (SPRITE_SCALE / 2f - BEAD_AT) * diameter
    drawCentered(sprites.pick(color, side), center + Offset(shift, shift), Size(side, side), colorFilter)
}

private fun withShadow(resources: Resources, image: Int): ImageBitmap {
    val bead = ImageBitmap.imageResource(resources, image)
    val diameter = bead.width.toFloat()
    val side = diameter * SPRITE_SCALE
    val art = ImageBitmap(side.toInt(), side.toInt())
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(art), Size(side, side)) {
        val center = Offset(BEAD_AT, BEAD_AT) * diameter
        val shadow = center + Offset(SHADOW_X, SHADOW_Y) * diameter
        val radius = diameter * SHADOW_RADIUS
        val fade = Brush.radialGradient(
            0f to ShadowInk.copy(alpha = SHADOW_CORE),
            SHADOW_KNEE to ShadowInk.copy(alpha = SHADOW_EDGE),
            1f to ShadowInk.copy(alpha = 0f),
            center = shadow,
            radius = radius,
        )
        drawCircle(brush = fade, radius = radius, center = shadow)
        drawImage(bead, topLeft = center - Offset(diameter, diameter) / 2f)
    }
    return art
}

private fun halves(image: ImageBitmap): List<ImageBitmap> =
    generateSequence(image) { larger ->
        val side = larger.width / 2
        if (side < SMALLEST_SPRITE) {
            null
        } else {
            Bitmap.createScaledBitmap(larger.asAndroidBitmap(), side, side, true).asImageBitmap()
        }
    }.toList()

/** 구슬 지름에 견준 그림 한 변의 길이와, 그 안에서 구슬 가운데의 자리. */
private const val SPRITE_SCALE = 1.6f
private const val BEAD_AT = 0.6f
private const val SMALLEST_SPRITE = 24

// 그림자 (구슬 지름의 배수)
private const val SHADOW_X = 0.13f
private const val SHADOW_Y = 0.2f
private const val SHADOW_RADIUS = 0.54f
private const val SHADOW_KNEE = 0.62f
private const val SHADOW_CORE = 0.36f
private const val SHADOW_EDGE = 0.14f
private val ShadowInk = Color(0xFF3C2A1A)
