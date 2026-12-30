package com.habittracker.bitra.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.R
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.model.DayPart

/**
 * 방에 드는 빛 (2026-12-26, 사용자 요청: 채도를 빼고 밝기와 빛의 모양으로만 구분한다).
 * 벽은 [RoomLook] 의 색으로 칠하고, 선반·병·가구·마루는 [litBy] 로 같은 빛을 받는다. 글자와 버튼은 빛을 받지 않는다.
 * 시간대가 바뀌면 값이 서서히 넘어가며, 그 값은 그리기 단계에서만 읽는다 (CMP-03).
 * [closeUp] 은 물건 하나를 가까이 보는 상세 화면의 빛이다 ([rememberCloseUpLight]): 메인보다 밝고 [lampLit] 의 등이 켜진다.
 */
@Stable
class RoomLight internal constructor(
    val look: RoomLook,
    private val tint: State<Color>,
    private val grey: State<Float>,
    private val dark: State<Float>,
    private val sunlight: State<Float>,
    private val closeUp: Boolean = false,
) {
    /** 밤의 짙기 0~1. 병 둘레와 보관함의 불빛이 이만큼 드러난다. */
    val darkness: Float get() = dark.value

    /** 볕의 세기 0~1. 선반·병·나무가 벽에 드리우는 그림자가 이만큼 짙다 (2026-12-30). */
    val sun: Float get() = sunlight.value

    /** 이 빛을 받은 물건의 색. 밝은 낮이면 null 이라 아무것도 덧그리지 않는다. [near] 는 밤에도 또렷해야 하는 병과 모래시계다. */
    fun filter(near: Boolean = false): ColorFilter? = when {
        near && closeUp -> filterOf(lerp(tint.value, CloseUpNear, darkness), grey.value * (1f - darkness))
        near -> filterOf(lerp(tint.value, Color.White, NEAR_LIFT * darkness), grey.value)
        else -> filterOf(tint.value, grey.value)
    }

    /** 이 빛을 받은 단색. 그림 없이 칠하는 바탕과 선에 쓴다. */
    fun shade(color: Color): Color = color * tint.value

    /** 등 바로 아래의 물건에 거는 빛. */
    internal fun lampFilter(): ColorFilter? = filterOf(lampColor(), grey.value)

    /** 등에서 멀어진 곳은 등 아래보다 이만큼 어둡다 (곱하는 색). */
    internal fun lampFalloff(): Color {
        val lamp = lampColor()
        return Color(tint.value.red / lamp.red, tint.value.green / lamp.green, tint.value.blue / lamp.blue)
    }

    /** 등 아래에서 읽는 종이의 밝은 가운데와 어두운 가장자리 (곱하는 색). 종이는 밤에도 읽을 만큼 밝다. */
    internal fun paper(): Pair<Color, Color> {
        val dim = lerp(Color.White, tint.value, PAPER_DIM * (1f - darkness))
        return lerp(dim, PaperCentre, darkness) to lerp(dim, PaperEdge, darkness)
    }

    private fun lampColor(): Color = lerp(tint.value, CloseUpLamp, darkness)

    private fun filterOf(color: Color, grey: Float): ColorFilter? {
        if (color == Color.White && grey == 0f) return null
        return ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(1f - grey)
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
        /** 왼쪽 위 창에서 비스듬히 쏟아지는 아침 햇살과 따뜻한 회벽 (2026-12-30 시안). 밤낮 테마를 끄면 늘 이 빛이다. */
        val Morning = RoomLook(
            wall = Color(0xFFB9AFA1),
            lit = Color(0xFFF4EFE6),
            pattern = R.drawable.wall_light_morning,
            wallInk = DayWallInk,
        )
        val Noon = RoomLook(
            wall = Color(0xFFCEC6BB),
            lit = Color(0xFFF8F5EE),
            pattern = R.drawable.wall_light_noon,
            wallInk = DayWallInk,
        )
        val Evening = RoomLook(
            wall = Color(0xFFABA092),
            lit = Color(0xFFEFE3D2),
            pattern = R.drawable.wall_light_evening,
            tint = Color(0xFFF8ECDE),
            grey = 0.14f,
            wallInk = DayWallInk,
        )

        /** 상세 화면의 낮: 빛을 입히지 않는다. */
        val CloseUpDay = RoomLook(wall = Color.White, lit = Color.White, pattern = null)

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
            wallInk = NightWallInk,
        )

        /** 상세 화면의 땅거미와 밤 (2026-12-28 사용자 요청 "너무 어둡지 않게"). 낮에는 빛을 입히지 않는다. */
        val CloseUpDusk = RoomLook(
            wall = Color.White,
            lit = Color.White,
            pattern = null,
            tint = Color(0xFFDDD9D5),
            grey = 0.14f,
            wallInk = WallInk(soft = Color(0xFF55504A)),
        )
        val CloseUpNight = RoomLook(
            wall = Color.White,
            lit = Color.White,
            pattern = null,
            tint = Color(0xFF6E6B69),
            grey = 0.28f,
            wallInk = NightWallInk,
        )

        fun of(part: DayPart?): RoomLook = when (part) {
            null, DayPart.MORNING -> Morning
            DayPart.NOON -> Noon
            DayPart.EVENING -> Evening
            DayPart.DUSK -> Dusk
            DayPart.NIGHT -> Night
        }

        fun closeUp(part: DayPart?): RoomLook = when (part) {
            DayPart.DUSK -> CloseUpDusk
            DayPart.NIGHT -> CloseUpNight
            else -> CloseUpDay
        }
    }
}

/** 벽 위에 바로 적는 글자의 색. null 이면 늘 쓰는 색이다. */
@Immutable
private class WallInk(val strong: Color? = null, val soft: Color? = null)

/** 볕이 들지 않은 회벽은 흰 벽보다 어두워, 흐린 글자를 한 단계 짙게 적는다 (2026-12-30). */
private val DayWallInk = WallInk(soft = Color(0xFF5A5048))
private val NightWallInk = WallInk(strong = NightTones.Ink, soft = NightTones.Soft)

/** [part] 의 빛. 밤낮 테마를 껐으면 null 을 넘긴다. */
@Composable
fun rememberRoomLight(part: DayPart?): RoomLight = rememberLight(RoomLook.of(part), part, closeUp = false)

/**
 * 상세 화면(습관 상세·보관함·다이어리·모래시계)의 빛 (2026-12-28). 메인과 같은 [part] 를 받아 땅거미와 밤에만 어두워진다.
 * 메인보다 한 단계 밝고, 보는 물건 곁에 등 하나를 켠다.
 */
@Composable
fun rememberCloseUpLight(part: DayPart?): RoomLight = rememberLight(RoomLook.closeUp(part), part, closeUp = true)

@Composable
private fun rememberLight(look: RoomLook, part: DayPart?, closeUp: Boolean): RoomLight {
    val tint = animateColorAsState(look.tint, tween(LIGHT_TURN_MILLIS), label = "roomTint")
    val grey = animateFloatAsState(look.grey, tween(LIGHT_TURN_MILLIS), label = "roomGrey")
    val dark = animateFloatAsState(if (part == DayPart.NIGHT) 1f else 0f, tween(LIGHT_TURN_MILLIS), label = "roomDark")
    val sun = animateFloatAsState(sunOf(part), tween(LIGHT_TURN_MILLIS), label = "roomSun")
    return remember(look, tint, grey, dark, sun) { RoomLight(look, tint, grey, dark, sun, closeUp) }
}

private fun sunOf(part: DayPart?): Float = when (part) {
    null, DayPart.MORNING, DayPart.EVENING -> 1f
    DayPart.NOON -> NOON_SUN
    DayPart.DUSK -> DUSK_SUN
    DayPart.NIGHT -> MOON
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

/** 시간대가 넘어가는 시간. */
internal const val LIGHT_TURN_MILLIS = 1_600

/** 한낮의 해는 높아 벽 그림자가 옅고, 해가 지면 거의 남지 않는다. */
private const val NOON_SUN = 0.55f
private const val DUSK_SUN = 0.35f
private const val MOON = 0.3f
private const val NEAR_LIFT = 0.36f
private const val RGB = 3

/** 그림자가 상자 밖으로 넘치는 물건을 위해 빛을 이만큼 넓게 입힌다. */
internal val LAYER_BLEED = 40.dp

/** 상세 화면의 밤: 바로 앞의 병, 등이 비춘 자리, 등 아래 종이의 가운데와 가장자리. */
private val CloseUpNear = Color(0xFFE6DFD6)
private val CloseUpLamp = Color(0xFFB0AAA1)
private val PaperCentre = Color(0xFFEDE9E3)
private val PaperEdge = Color(0xFFC2BFBB)

/** 밤이 아닐 때 종이는 방의 빛을 이만큼만 받는다. */
private const val PAPER_DIM = 0.35f

private operator fun Color.times(light: Color) = Color(red * light.red, green * light.green, blue * light.blue, alpha)
