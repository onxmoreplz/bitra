package com.habittracker.bitra.feature.hourglass

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.min

/**
 * 렌더링한 정물(벽·돌·유리)을 화면에 놓는 자리. 치수는 `scripts/main/render_hourglass_still.py` 와 같다:
 * 그림은 모래시계 가운데와 돌 앞 모서리를 원점으로 dp 로 적혀 있고, 화면 높이에 맞춰 같은 비율로 줄이고 늘린다.
 * 모래는 앱이 그리므로 카메라와 같은 원근으로 높이(cm)를 화면의 y 로 옮긴다.
 */
internal class StillScene(size: Size, density: Float) {
    /** 펼친 폴드·태블릿: 여백을 넓게 두고 모래시계를 더 오른쪽에 놓는다. */
    val wide: Boolean = size.width / size.height > WIDE_RATIO

    /** 시안의 1dp 가 화면에서 차지하는 px. 아주 큰 화면에서는 물건이 지나치게 커지지 않게 멈춘다. */
    val unit: Float = if (wide) {
        min(size.height / WIDE_HEIGHT * WIDE_SCALE, MAX_SCALE * density)
    } else {
        minOf(size.height / PHONE_HEIGHT, size.width / PHONE_MIN_WIDTH, MAX_SCALE * density)
    }

    /** 돌 앞 모서리의 y 와 모래시계 가운데의 x. */
    val ledge: Float = size.height - (if (wide) WIDE_STONE else PHONE_STONE) * unit
    val centreX: Float = size.width / 2f + (if (wide) WIDE_SHIFT else PHONE_SHIFT) * unit

    /** 글이 시작하는 왼쪽 여백. */
    val margin: Float = (if (wide) WIDE_MARGIN else PHONE_MARGIN) * unit
    val textScale: Float = if (wide) WIDE_TEXT else 1f

    /** 돌에 새긴 글자의 가운데. */
    val engraving: Offset = Offset(size.width / 2f, ledge + (size.height - ledge) * ENGRAVED_AT)

    /** 모래시계 자리에서 1cm 의 px. */
    val cm: Float = CM * DISTANCE / (DISTANCE + DEPTH) * unit
    val neck: Offset = Offset(centreX, y(GlassShape.MIDDLE))

    /** 돌 위 [z] cm 의 y. */
    fun y(z: Float): Float = ledge + CM * DISTANCE * unit * ((EYE - z) / (DISTANCE + DEPTH) - EYE / DISTANCE)

    /** 그 높이에 놓인 원이 얼마나 납작해 보이는가 (세로/가로). */
    fun flatness(z: Float): Float = (EYE - z) / (DISTANCE + DEPTH)

    private companion object {
        const val CM = 17.2f
        const val DISTANCE = 330f
        const val EYE = 62f
        const val DEPTH = 8f
        const val WIDE_RATIO = 0.62f
        const val PHONE_HEIGHT = 915f
        const val PHONE_MIN_WIDTH = 372f
        const val PHONE_STONE = 275f
        const val PHONE_SHIFT = 58f
        const val PHONE_MARGIN = 24f
        const val WIDE_HEIGHT = 841f
        const val WIDE_SCALE = 0.96f
        const val WIDE_STONE = 262f
        const val WIDE_SHIFT = 125f
        const val WIDE_MARGIN = 42f
        const val WIDE_TEXT = 1.3f
        const val MAX_SCALE = 1.3f
        const val ENGRAVED_AT = 0.47f
    }
}

/** 렌더링한 배경 한 장의 틀 (dp). [px] 는 1dp 의 픽셀이다. */
internal data class StillFrame(val left: Float, val above: Float, val px: Float)

internal val PhoneFrame = StillFrame(left = 290f, above = 720f, px = 2.25f)
internal val WideFrame = StillFrame(left = 560f, above = 720f, px = 1.6f)

/** 유리 그림의 틀 (dp): 가운데에서 좌우 [GLASS_HALF], 돌 모서리에서 위로 [GLASS_ABOVE]. */
internal const val GLASS_HALF = 125f
internal const val GLASS_ABOVE = 500f
internal const val GLASS_TALL = 520f
