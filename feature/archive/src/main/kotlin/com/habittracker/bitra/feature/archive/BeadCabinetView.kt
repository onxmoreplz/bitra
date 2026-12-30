package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.EventBeadImages
import com.habittracker.bitra.core.jarscene.EventBeadSize
import com.habittracker.bitra.core.jarscene.beadName
import com.habittracker.bitra.core.jarscene.dayName
import com.habittracker.bitra.core.jarscene.rememberEventBeadImages
import com.habittracker.bitra.core.jarscene.shortDayName
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * 기념일 구슬 장식장 한 채 (2026-12-29 사용자 요청, 2026-12-30 시안대로 밝은 오크). 받지 못한 칸은 등이 꺼져 어둡고, 받은 칸만 등이 켜진다.
 * [onChoose] 를 주면 칸마다 누를 수 있고 선반에 날짜를 새긴다. 보관함 벽에 걸린 낮은 장에는 주지 않는다.
 * [width] 는 둘레의 그림자까지 든 그림의 폭이다.
 */
@Composable
internal fun BeadCabinetView(
    cabinet: BeadCabinet,
    light: RoomLight,
    width: Dp,
    modifier: Modifier = Modifier,
    onChoose: ((LocalDate) -> Unit)? = null,
) {
    val isNear = onChoose != null
    val art = if (isNear) BeadCabinetArt.Page else BeadCabinetArt.Shelf
    val scale = width / art.picture.width.dp
    val dark = ImageBitmap.imageResource(if (isNear) R.drawable.bead_cabinet else R.drawable.bead_cabinet_shelf)
    val lit = ImageBitmap.imageResource(if (isNear) R.drawable.bead_cabinet_lit else R.drawable.bead_cabinet_shelf_lit)
    val cake = ImageBitmap.imageResource(R.drawable.bead_birthday_cake)
    val beads = rememberEventBeadImages(if (isNear) EventBeadSize.SLOT else EventBeadSize.SMALL)
    val labels = rememberCabinetLabels(cabinet).takeIf { isNear }
    Box(modifier = modifier.size(width, art.picture.height.dp * scale)) {
        // 장은 방의 빛을 받고, 등이 켜진 칸과 구슬은 밤에도 제 빛으로 밝다
        Spacer(
            modifier = Modifier.matchParentSize().litBy(light).drawBehind {
                drawPicture(dark, Rect(0f, 0f, size.width, size.height))
            },
        )
        Spacer(
            modifier = Modifier.matchParentSize().drawBehind {
                val unit = size.width / art.picture.width
                val unearned = if (isNear) Unearned else UnearnedAfar
                scale(unit, pivot = Offset.Zero) {
                    cabinet.slots.take(BeadCabinetArt.BIRTHDAY).forEachIndexed { index, slot ->
                        drawSlot(art, art.cell(index), lit.takeIf { slot.isEarned })
                        beads[slot.day.bead]?.let {
                            drawBead(it.image, it.foot, art, index, if (slot.isEarned) null else unearned)
                        }
                    }
                    drawSlot(art, art.cell(BeadCabinetArt.BIRTHDAY), lit = null)
                    drawBead(cake, CAKE_FOOT, art, BeadCabinetArt.BIRTHDAY, unearned)
                    drawSlot(art, art.cell(BeadCabinetArt.BIRTHDAY + 1), lit = null)
                    cabinet.chosenIndex()?.let { drawChosen(art.cell(it), art.round) }
                }
                labels?.draw(this, unit)
            },
        )
        if (onChoose != null) SlotButtons(cabinet = cabinet, scale = scale, onChoose = onChoose)
    }
}

/** 칸마다 눌러 구슬의 이름을 본다. 읽어 주기는 "10월 31일, 핼러윈, 호박, 받았어요". */
@Composable
private fun SlotButtons(cabinet: BeadCabinet, scale: Float, onChoose: (LocalDate) -> Unit) {
    val date = rememberDateFormat(DAY_SKELETON)
    Box {
        cabinet.slots.take(BeadCabinetArt.BIRTHDAY).forEachIndexed { index, slot ->
            val cell = BeadCabinetArt.Page.cell(index)
            val (day, bead) = slot.day
            val status = slotStatus(slot, cabinet.today)
            val description = listOf(
                date.format(day), stringResource(bead.dayName), stringResource(bead.beadName), status,
            ).joinToString()
            Spacer(
                modifier = Modifier
                    .offset(cell.left.dp * scale, cell.top.dp * scale)
                    .size(cell.width.dp * scale, cell.height.dp * scale)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = { onChoose(day) },
                    )
                    .semantics { contentDescription = description },
            )
        }
    }
}

private fun BeadCabinet.chosenIndex(): Int? = slots.indexOfFirst { it.day.date == chosen }.takeIf { it >= 0 }

/** 받은 칸은 등이 켜진 그림([lit])에서 그 칸만 오려 겹치고, 받지 못한 칸은 그늘을 한 겹 더 드리운다. */
private fun DrawScope.drawSlot(art: BeadCabinetArt, cell: Rect, lit: ImageBitmap?) {
    val carved = Path().apply { addRoundRect(RoundRect(cell, CornerRadius(art.round))) }
    if (lit == null) {
        drawPath(carved, SlotShade)
    } else {
        clipPath(carved) { drawPicture(lit, Rect(Offset.Zero, art.picture)) }
    }
}

/** 구슬의 밑([foot])이 선반에 닿게 놓는다. */
private fun DrawScope.drawBead(
    image: ImageBitmap,
    foot: Float,
    art: BeadCabinetArt,
    index: Int,
    filter: ColorFilter?,
) {
    val cell = art.cell(index)
    val seat = art.seat(cell)
    val side = art.bead
    // 선반에 닿은 자리의 그늘. 칸 밖의 선반 앞면에는 지지 않는다
    clipRect(cell.left, cell.top, cell.right, cell.bottom) {
        drawOval(
            color = ContactShade,
            topLeft = Offset(seat.x - side * CONTACT_WIDTH / 2, seat.y - side * CONTACT_HEIGHT * CONTACT_LIFT),
            size = Size(side * CONTACT_WIDTH, side * CONTACT_HEIGHT),
        )
    }
    drawPicture(image, Rect(Offset(seat.x - side / 2, seat.y - side * foot), Size(side, side)), filter)
}

/** 고른 칸의 안쪽에 두르는 가는 밝은 테. */
private fun DrawScope.drawChosen(cell: Rect, round: Float) {
    val inside = cell.deflate(CHOSEN_LINE / 2)
    drawRoundRect(ChosenLine, inside.topLeft, inside.size, CornerRadius(round), Stroke(CHOSEN_LINE))
}

private fun DrawScope.drawPicture(image: ImageBitmap, place: Rect, filter: ColorFilter? = null) {
    // 그림 dp 단위의 작은 자리에도 정확히 놓이게, 정수로 자르지 않고 그림 크기를 배율로 맞춘다
    val ratio = Size(place.width / image.width, place.height / image.height)
    scale(ratio.width, ratio.height, pivot = place.topLeft) {
        drawImage(
            image = image,
            dstOffset = IntOffset(place.left.roundToInt(), place.top.roundToInt()),
            dstSize = IntSize(image.width, image.height),
            colorFilter = filter,
            filterQuality = FilterQuality.Medium,
        )
    }
}

/** 한 칸에 적는 글: 그날의 짧은 이름과 날짜. */
private class SlotLabel(val name: String, val date: String, val isEarned: Boolean)

/** 선반에 새긴 날짜의 색: 받은 칸과 받지 못한 칸. */
private data class LabelInk(val lit: Color, val dim: Color)

/** 선반 앞면에 새긴 날짜. */
private class CabinetLabels(
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val nameStyle: TextStyle,
    private val slots: List<SlotLabel>,
    private val birthday: String,
    private val ink: LabelInk,
) {
    fun draw(scope: DrawScope, unit: Float) = with(scope) {
        val art = BeadCabinetArt.Page
        name(birthday, art.cell(BeadCabinetArt.BIRTHDAY), unit, isEarned = false)
        slots.forEachIndexed { index, slot ->
            val cell = art.cell(index)
            engrave(slot.date, art.label(cell) * unit, slot.isEarned)
            name(slot.name, cell, unit, slot.isEarned)
        }
    }

    private fun DrawScope.engrave(text: String, center: Offset, isEarned: Boolean) {
        val layout = measurer.measure(text, style)
        drawText(
            textLayoutResult = layout,
            color = if (isEarned) ink.lit else ink.dim,
            topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f),
        )
    }

    /** 칸 위쪽에 적는 그날의 이름. 등이 켜진 칸은 밝아 짙은 글자, 어두운 칸은 옅은 글자다. */
    private fun DrawScope.name(text: String, cell: Rect, unit: Float, isEarned: Boolean) {
        val layout = measurer.measure(
            text = text,
            style = nameStyle,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            constraints = Constraints(maxWidth = (cell.width * unit).roundToInt()),
        )
        val center = Offset(cell.center.x, cell.top + NAME_DROP) * unit
        drawText(
            textLayoutResult = layout,
            color = if (isEarned) NameLit else NameDim,
            topLeft = center - Offset(layout.size.width / 2f, layout.size.height / 2f),
        )
    }
}

@Composable
private fun rememberCabinetLabels(cabinet: BeadCabinet): CabinetLabels {
    val measurer = rememberTextMeasurer(cacheSize = 2 * BeadCabinetArt.BIRTHDAY + 1)
    val style = MaterialTheme.typography.labelSmall.copy(
        fontSize = LabelSize,
        lineHeight = LabelLine,
        fontWeight = FontWeight.Medium,
    )
    val nameStyle = style.copy(fontSize = NameSize)
    val names = cabinet.slots.take(BeadCabinetArt.BIRTHDAY).map { stringResource(it.day.bead.shortDayName) }
    val format = rememberShortDate()
    val birthday = stringResource(R.string.archive_beads_birthday)
    val ink = LabelInk(lit = LabelLit.now, dim = LabelDim.now)
    return remember(measurer, style, names, format, birthday, cabinet.slots, ink) {
        val labels = names.zip(cabinet.slots) { name, slot ->
            SlotLabel(name, format.format(slot.day.date), slot.isEarned)
        }
        CabinetLabels(measurer, style, nameStyle, labels, birthday, ink)
    }
}

/** 생일 케이크 그림에서 바닥이 닿는 줄. */
private const val CAKE_FOOT = 0.921f

/** 아직 받지 못한 구슬: 색과 밝기를 덜어 어두운 칸에 잠긴 듯 보인다. 무엇인지는 알아볼 수 있다. */
private val Unearned = dimmed(saturation = 0.42f, brightness = 0.52f)

/** 벽에 걸린 작은 장에서는 덜 가라앉힌다. 어떤 구슬을 받을 수 있는지 멀리서도 알아보아야 한다. */
private val UnearnedAfar = dimmed(saturation = 0.6f, brightness = 0.66f)

private fun dimmed(saturation: Float, brightness: Float) = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(saturation)
        repeat(RGB) { row -> repeat(RGB) { column -> this[row, column] *= brightness } }
    },
)
private const val RGB = 3
private val SlotShade = Color(0x2E2E2018)
private val ContactShade = Color(0x4D2B1C10)
private const val CONTACT_WIDTH = 0.62f
private const val CONTACT_HEIGHT = 0.10f
private const val CONTACT_LIFT = 0.6f
private val ChosenLine = Color(0xFFFFF1D6)
private const val CHOSEN_LINE = 1.4f

// 선반 앞면에 새긴 날짜는 밝은 오크 위의 짙은 글자, 칸 속의 이름은 등이 켜졌는지에 따라 짙거나 옅다
private val LabelLit = DayNight(day = Color(0xFF3E2718), night = NightTones.Ink)
private val LabelDim = DayNight(day = Color(0xFF634731), night = NightTones.Faint)
private val NameDim = Color(0xD9F0E2CC)
private val NameLit = Color(0xFF432B1B)
private val LabelSize = 9.5.textDp
private val NameSize = 8.textDp

/** 칸 윗변에서 이름 한가운데까지 (그림 dp). */
private const val NAME_DROP = 9f
private val LabelLine = 12.textDp
internal const val DAY_SKELETON = "MMMMd"
