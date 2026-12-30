package com.habittracker.bitra.feature.archive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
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
import com.habittracker.bitra.core.jarscene.beadName
import com.habittracker.bitra.core.jarscene.dayName
import com.habittracker.bitra.core.jarscene.rememberEventBeadImages
import com.habittracker.bitra.core.jarscene.shortDayName
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * 기념일 구슬 장식장 (2026-12-29 사용자 요청, 2026-12-30 가구 대신 벽을 파낸 칸). 받지 못한 칸은 등이 꺼져 어둡고, 받은 칸만 등이 켜진다.
 * 칸마다 눌러 구슬의 이름을 보고, 칸 아래 벽에 날짜를 적는다.
 */
@Composable
internal fun BeadCabinetView(
    cabinet: BeadCabinet,
    light: RoomLight,
    width: Dp,
    onChoose: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = width / BeadCabinetArt.WIDTH.dp
    val dark = ImageBitmap.imageResource(R.drawable.bead_cabinet)
    val night = nightImage(light, R.drawable.bead_cabinet_night)
    val lit = ImageBitmap.imageResource(R.drawable.bead_cabinet_lit)
    val cake = ImageBitmap.imageResource(R.drawable.bead_birthday_cake)
    val beads = rememberEventBeadImages()
    val labels = rememberCabinetLabels(cabinet)
    Box(modifier = modifier.requiredSize(width, BeadCabinetArt.HEIGHT.dp * scale)) {
        // 벽은 방의 빛을 받고, 등이 켜진 칸과 구슬은 밤에도 제 빛으로 밝다
        Spacer(
            modifier = Modifier.matchParentSize().drawBehind {
                drawDayAndNight(light, night) { image, tone -> drawArt(image ?: dark, Offset.Zero, size.width, tone) }
            },
        )
        Spacer(
            modifier = Modifier.matchParentSize().litBy(light, near = true).drawBehind {
                val unit = size.width / BeadCabinetArt.WIDTH
                scale(unit, pivot = Offset.Zero) {
                    drawLit(lit, BeadCabinetArt.Crown, BeadCabinetArt.CROWN_ROUND, CROWN_GLOW)
                    drawBead(cake, CAKE_FOOT, BeadCabinetArt.Crown, CROWN_BEAD, Waiting)
                    cabinet.slots.take(BeadCabinetArt.SLOTS).forEachIndexed { index, slot ->
                        drawSlot(slot, BeadCabinetArt.cell(index), lit, beads, light.darkness)
                    }
                    cabinet.chosenIndex()?.let { drawChosen(BeadCabinetArt.cell(it)) }
                }
            },
        )
        // 글자는 빛을 받지 않는다
        Spacer(
            modifier = Modifier.matchParentSize().drawBehind { labels.draw(this, size.width / BeadCabinetArt.WIDTH) },
        )
        SlotButtons(cabinet = cabinet, scale = scale, onChoose = onChoose)
    }
}

/** 칸마다 눌러 구슬의 이름을 본다. 읽어 주기는 "10월 31일, 핼러윈, 호박, 받았어요". */
@Composable
private fun SlotButtons(cabinet: BeadCabinet, scale: Float, onChoose: (LocalDate) -> Unit) {
    val date = rememberDateFormat(DAY_SKELETON)
    Box {
        cabinet.slots.take(BeadCabinetArt.SLOTS).forEachIndexed { index, slot ->
            val cell = BeadCabinetArt.cell(index)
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

/** 받은 칸은 등이 켜진 그림에서 그 칸만 오려 겹치고, 받지 못한 칸은 어두운 그대로 둔다. 밤에는 새까맣지 않게 아주 조금만 비친다. */
private fun DrawScope.drawSlot(
    slot: BeadSlot,
    cell: Rect,
    lit: ImageBitmap,
    beads: EventBeadImages,
    darkness: Float,
) {
    drawLit(lit, cell, BeadCabinetArt.ROUND, alpha = if (slot.isEarned) 1f else NIGHT_GLOW * darkness)
    beads[slot.day.bead]?.let {
        drawBead(it.image, it.foot, cell, SLOT_BEAD, filter = if (slot.isEarned) null else Unearned)
    }
}

/** 등이 켜진 그림에서 [cell] 만 오려 [alpha] 만큼 겹친다. */
private fun DrawScope.drawLit(lit: ImageBitmap, cell: Rect, round: Float, alpha: Float) {
    if (alpha == 0f) return
    val carved = Path().apply { addRoundRect(RoundRect(cell, CornerRadius(round))) }
    clipPath(carved) {
        drawPicture(lit, Rect(0f, 0f, BeadCabinetArt.WIDTH, BeadCabinetArt.HEIGHT), alpha = alpha)
    }
}

/** 구슬의 밑([foot])이 선반에 닿게 놓는다. */
private fun DrawScope.drawBead(image: ImageBitmap, foot: Float, cell: Rect, side: Float, filter: ColorFilter?) {
    val seat = BeadCabinetArt.seat(cell)
    // 선반에 닿은 자리의 그늘. 칸 밖의 벽에는 지지 않는다
    clipRect(cell.left, cell.top, cell.right, cell.bottom) {
        drawOval(
            color = ContactShade,
            topLeft = Offset(seat.x - side * CONTACT_WIDTH / 2, seat.y - side * CONTACT_HEIGHT * CONTACT_LIFT),
            size = Size(side * CONTACT_WIDTH, side * CONTACT_HEIGHT),
        )
    }
    drawPicture(image, Rect(Offset(seat.x - side / 2, seat.y - side * foot), Size(side, side)), filter)
}

/** 고른 칸에 두르는 가는 테. */
private fun DrawScope.drawChosen(cell: Rect) {
    val inside = cell.deflate(CHOSEN_LINE / 2)
    drawRoundRect(ChosenLine, inside.topLeft, inside.size, CornerRadius(BeadCabinetArt.ROUND), Stroke(CHOSEN_LINE))
}

private fun DrawScope.drawPicture(image: ImageBitmap, place: Rect, filter: ColorFilter? = null, alpha: Float = 1f) {
    // 그림 dp 단위의 작은 자리에도 정확히 놓이게, 정수로 자르지 않고 그림 크기를 배율로 맞춘다
    val ratio = Size(place.width / image.width, place.height / image.height)
    scale(ratio.width, ratio.height, pivot = place.topLeft) {
        drawImage(
            image = image,
            dstOffset = IntOffset(place.left.roundToInt(), place.top.roundToInt()),
            dstSize = IntSize(image.width, image.height),
            alpha = alpha,
            colorFilter = filter,
            filterQuality = FilterQuality.Medium,
        )
    }
}

/** 한 칸에 적는 글: 그날의 짧은 이름과 날짜. */
private class SlotLabel(val name: String, val date: String, val isEarned: Boolean)

/** 벽에 적은 날짜의 색: 받은 칸과 받지 못한 칸. */
private data class LabelInk(val lit: Color, val dim: Color)

/** 칸 아래 벽에 적은 날짜와 칸 속의 이름. */
private class CabinetLabels(
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val nameStyle: TextStyle,
    private val slots: List<SlotLabel>,
    private val birthday: String,
    private val ink: LabelInk,
) {
    fun draw(scope: DrawScope, unit: Float) = with(scope) {
        engrave(birthday, BeadCabinetArt.label(BeadCabinetArt.Crown) * unit, isEarned = false)
        slots.forEachIndexed { index, slot ->
            val cell = BeadCabinetArt.cell(index)
            engrave(slot.date, BeadCabinetArt.label(cell) * unit, slot.isEarned)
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
    val measurer = rememberTextMeasurer(cacheSize = BeadCabinetArt.SLOTS + 1)
    val style = MaterialTheme.typography.labelSmall.copy(
        fontSize = LabelSize,
        lineHeight = LabelLine,
        fontWeight = FontWeight.Medium,
    )
    val nameStyle = style.copy(fontSize = NameSize)
    val names = cabinet.slots.take(BeadCabinetArt.SLOTS).map { stringResource(it.day.bead.shortDayName) }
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

/** 구슬 그림의 한 변 (그림 dp). */
private const val SLOT_BEAD = 54f
private const val CROWN_BEAD = 84f
private const val CAKE_FOOT = 0.921f

/** 생일 칸과 밤의 꺼진 칸에 비치는 등빛. */
private const val CROWN_GLOW = 0.45f
private const val NIGHT_GLOW = 0.16f

/** 아직 받지 못한 구슬: 색과 밝기를 덜어 어두운 칸에 잠긴 듯 보인다. 무엇인지는 알아볼 수 있다. */
private val Unearned = dimmed(saturation = 0.42f, brightness = 0.52f)

/** 넓은 칸의 생일 구슬. 칸이 밝아 조금만 가라앉힌다. */
private val Waiting = dimmed(saturation = 0.45f, brightness = 0.62f)

private fun dimmed(saturation: Float, brightness: Float) = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(saturation)
        repeat(RGB) { row -> repeat(RGB) { column -> this[row, column] *= brightness } }
    },
)
private const val RGB = 3
private val ContactShade = Color(0x4D2B1C10)
private const val CONTACT_WIDTH = 0.62f
private const val CONTACT_HEIGHT = 0.10f
private const val CONTACT_LIFT = 0.6f
private val ChosenLine = Color(0xFF8A5C40)
private const val CHOSEN_LINE = 1.4f

// 칸 아래의 날짜는 흰 벽 위의 짙은 글자, 칸 속의 이름은 등이 켜졌는지에 따라 짙거나 옅다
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
