package com.habittracker.bitra.core.designsystem.component

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.model.DayPart

/**
 * 메인 화면의 방에 드는 빛 (2026-12-26, 사용자 요청: 채도를 빼고 밝기와 빛의 모양으로만 구분한다).
 * 벽은 [RoomLook] 의 색으로 칠하고, 선반·병·가구·마루는 [litBy] 로 같은 빛을 받는다. 글자와 버튼은 빛을 받지 않는다.
 * 시간대가 바뀌면 값이 서서히 넘어가며, 그 값은 그리기 단계에서만 읽는다 (CMP-03).
 */
@Stable
class RoomLight internal constructor(
    val look: RoomLook,
    private val tint: State<Color>,
    private val grey: State<Float>,
    private val dark: State<Float>,
) {
    /** 밤의 짙기 0~1. 병 둘레와 보관함의 불빛이 이만큼 드러난다. */
    val darkness: Float get() = dark.value

    /** 이 빛을 받은 물건의 색. 밝은 낮이면 null 이라 아무것도 덧그리지 않는다. [near] 는 밤에도 또렷해야 하는 병과 모래시계다. */
    fun filter(near: Boolean = false): ColorFilter? {
        val color = if (near) lerp(tint.value, Color.White, NEAR_LIFT * darkness) else tint.value
        if (color == Color.White && grey.value == 0f) return null
        return ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(1f - grey.value)
                listOf(color.red, color.green, color.blue).forEachIndexed { row, scale ->
                    repeat(RGB) { column -> this[row, column] *= scale }
                }
            },
        )
    }
}

/**
 * 한 시간대의 빛. [wall] 은 그늘진 벽, [lit] 은 빛이 닿은 벽이고 [pattern] 은 빛이 드는 모양이다.
 * [tint] 를 물건에 곱하고 [grey] 만큼 색을 덜어 낸다. [ink]·[inkSoft] 는 벽 위의 글자색이고, null 이면 늘 쓰는 색이다.
 */
@Immutable
class RoomLook private constructor(
    internal val wall: Color,
    internal val lit: Color,
    @DrawableRes internal val pattern: Int?,
    internal val tint: Color = Color.White,
    internal val grey: Float = 0f,
    private val wallInk: WallInk = WallInk(),
) {
    val ink: Color? get() = wallInk.strong
    val inkSoft: Color? get() = wallInk.soft

    internal companion object {
        /** 시간대 배경을 껐을 때: 늘 같은 아침 햇살 (2026-12-16 시안). */
        val Steady = RoomLook(wall = Color.White, lit = Color.White, pattern = R.drawable.wall_sunlight)
        val Morning = RoomLook(
            wall = Color(0xFFEAEAE9),
            lit = Color(0xFFFFFDF7),
            pattern = R.drawable.wall_light_morning,
        )
        val Noon = RoomLook(wall = Color.White, lit = Color.White, pattern = null)
        val Evening = RoomLook(
            wall = Color(0xFFECE5DD),
            lit = Color(0xFFFDF3E5),
            pattern = R.drawable.wall_light_evening,
            tint = Color(0xFFF8ECDE),
            grey = 0.14f,
        )

        /** 벽이 가라앉은 만큼 흐린 글자를 한 단계 짙게 적는다. */
        val Dusk = RoomLook(
            wall = Color(0xFFCBC7C2),
            lit = Color(0xFFE0D8CE),
            pattern = R.drawable.wall_light_dusk,
            tint = Color(0xFFD2CBC4),
            grey = 0.28f,
            wallInk = WallInk(soft = Color(0xFF55504A)),
        )
        val Night = RoomLook(
            wall = Color(0xFF4E4E51),
            lit = Color(0xFF68686B),
            pattern = R.drawable.wall_light_night,
            tint = Color(0xFF727172),
            grey = 0.36f,
            wallInk = WallInk(strong = Color(0xFFF4ECDE), soft = Color(0xFFCFC8BC)),
        )

        fun of(part: DayPart?): RoomLook = when (part) {
            null -> Steady
            DayPart.MORNING -> Morning
            DayPart.NOON -> Noon
            DayPart.EVENING -> Evening
            DayPart.DUSK -> Dusk
            DayPart.NIGHT -> Night
        }
    }
}

/** 벽 위에 바로 적는 글자의 색. null 이면 늘 쓰는 색이다. */
@Immutable
private class WallInk(val strong: Color? = null, val soft: Color? = null)

/** [part] 의 빛. 시간대 배경을 껐으면 null 을 넘긴다. */
@Composable
fun rememberRoomLight(part: DayPart?): RoomLight {
    val look = RoomLook.of(part)
    val tint = animateColorAsState(look.tint, tween(LIGHT_TURN_MILLIS), label = "roomTint")
    val grey = animateFloatAsState(look.grey, tween(LIGHT_TURN_MILLIS), label = "roomGrey")
    val dark = animateFloatAsState(if (part == DayPart.NIGHT) 1f else 0f, tween(LIGHT_TURN_MILLIS), label = "roomDark")
    return remember(look, tint, grey, dark) { RoomLight(look, tint, grey, dark) }
}

/** 그림에 방의 빛을 입힌다. 그림자가 상자 밖으로 넘치는 물건이 많아 [LAYER_BLEED] 만큼 넓게 받는다. */
fun Modifier.litBy(light: RoomLight?, near: Boolean = false): Modifier =
    if (light == null) this else drawWithContent { drawLit(light.filter(near)) }

/** 내용을 [filter] 를 거쳐 그린다. null 이면 그대로 그린다. */
fun ContentDrawScope.drawLit(filter: ColorFilter?) {
    if (filter == null) {
        drawContent()
        return
    }
    drawIntoCanvas { canvas ->
        val bounds = Rect(0f, 0f, size.width, size.height).inflate(LAYER_BLEED.toPx())
        canvas.saveLayer(bounds, Paint().apply { colorFilter = filter })
        drawContent()
        canvas.restore()
    }
}

/** 밤에는 벽이 어두워 상태 바와 내비게이션 바의 아이콘을 밝게 바꾼다. 화면을 떠나면 어두운 아이콘으로 되돌린다. */
@Composable
fun NightSystemBars(night: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, night) {
        val window = view.context.activity()?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        fun show(darkIcons: Boolean) {
            bars?.isAppearanceLightStatusBars = darkIcons
            bars?.isAppearanceLightNavigationBars = darkIcons
        }
        if (night) show(darkIcons = false)
        onDispose { if (night) show(darkIcons = true) }
    }
}

private tailrec fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.activity()
    else -> null
}

/** 시간대가 넘어가는 시간. */
internal const val LIGHT_TURN_MILLIS = 1_600
private const val NEAR_LIFT = 0.36f
private const val RGB = 3
private val LAYER_BLEED = 40.dp
