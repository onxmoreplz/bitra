package com.habittracker.bitra.feature.archive

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.litBy
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.jarscene.EventBeadPicture
import com.habittracker.bitra.core.jarscene.EventBeadSize
import com.habittracker.bitra.core.jarscene.beadName
import com.habittracker.bitra.core.jarscene.dayName
import com.habittracker.bitra.core.jarscene.rememberEventBeadImages
import com.habittracker.bitra.core.model.EventBead
import kotlin.math.roundToInt

/**
 * 기념일 구슬 장식장 한 채 (2026-12-29 사용자 요청, 2026-12-30 시안대로 밝은 오크). 받지 못한 칸은 등이 꺼져 어둡고, 받은 칸만 등이 켜진다.
 * 다음에 올 구슬의 칸에는 등이 켜지려는 듯 빛이 숨 쉰다 (2027-01-01 사용자 요청 "획득하고 싶은 느낌").
 * [onIntent] 를 주면 칸마다 누를 수 있고 선반에 날짜를 새긴다. 보관함 벽에 걸린 낮은 장에는 주지 않는다.
 * [width] 는 둘레의 그림자까지 든 그림의 폭이다.
 */
@Composable
internal fun BeadCabinetView(
    cabinet: BeadCabinet,
    light: RoomLight,
    width: Dp,
    modifier: Modifier = Modifier,
    onIntent: ((ArchiveIntent) -> Unit)? = null,
) {
    val isNear = onIntent != null
    val art = if (isNear) BeadCabinetArt.Page else BeadCabinetArt.Shelf
    val scale = width / art.picture.width.dp
    val dark = ImageBitmap.imageResource(if (isNear) R.drawable.bead_cabinet else R.drawable.bead_cabinet_shelf)
    val lit = ImageBitmap.imageResource(if (isNear) R.drawable.bead_cabinet_lit else R.drawable.bead_cabinet_shelf_lit)
    val beads = rememberEventBeadImages(if (isNear) EventBeadSize.SLOT else EventBeadSize.SMALL)
    val next = cabinet.nextIndex()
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
                    val beadsShown = cabinet.slots.map { it.day.bead to it.isEarned } + cabinet.birthdayInvite()
                    repeat(BeadCabinetArt.CELLS) { index ->
                        val (bead, isEarned) = beadsShown.getOrNull(index) ?: (null to false)
                        drawSlot(art, art.cell(index), lit.takeIf { isEarned })
                        bead?.takeIf { index != next }?.let { beads[it] }?.let {
                            drawBead(it.image, it.foot, art, index, unearned.takeUnless { isEarned })
                        }
                    }
                    cabinet.chosenIndex()?.let { drawChosen(art.cell(it), art.round) }
                }
                labels?.draw(this, unit)
            },
        )
        cabinet.slots.getOrNull(next)?.let { slot -> AwaitedSlot(art, next, beads[slot.day.bead]) }
        if (onIntent != null) SlotButtons(cabinet = cabinet, scale = scale, onIntent = onIntent)
    }
}

/** 다음에 올 구슬의 칸. 숨 쉬는 빛 때문에 장 전체를 다시 그리지 않게 따로 얹는다. */
@Composable
private fun BoxScope.AwaitedSlot(art: BeadCabinetArt, index: Int, bead: EventBeadPicture?) {
    val breath = rememberInfiniteTransition(label = "awaited").animateFloat(
        initialValue = BREATH_FROM,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(BREATH_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath",
    )
    Spacer(
        modifier = Modifier.matchParentSize().graphicsLayer().drawBehind {
            scale(size.width / art.picture.width, pivot = Offset.Zero) {
                drawAwaited(art.cell(index), art.round, breath.value)
                bead?.let { drawBead(it.image, it.foot, art, index, Awaited) }
            }
        },
    )
}

/** 생일을 아직 모르면 한 해의 구슬 뒤에 어두운 케이크를 두고, 누르면 생일을 묻는다. */
private fun BeadCabinet.birthdayInvite() =
    if (birthday == null) listOf(EventBead.BIRTHDAY to false) else emptyList()

/** 칸마다 눌러 구슬의 이름을 본다. 읽어 주기는 "10월 31일, 핼러윈, 호박, 받았어요". */
@Composable
private fun SlotButtons(cabinet: BeadCabinet, scale: Float, onIntent: (ArchiveIntent) -> Unit) {
    val date = rememberDateFormat(DAY_SKELETON)
    Box {
        cabinet.slots.forEachIndexed { index, slot ->
            val (day, bead) = slot.day
            val description = listOf(
                date.format(day),
                stringResource(bead.dayName),
                stringResource(bead.beadName),
                slotStatus(slot, cabinet.today),
            ).joinToString()
            SlotButton(index, scale, description, onClick = { onIntent(ArchiveIntent.ChooseBead(bead)) })
        }
        if (cabinet.birthday == null) {
            val ask = stringResource(R.string.archive_birthday_title)
            SlotButton(cabinet.slots.size, scale, ask, onClick = { onIntent(ArchiveIntent.AskBirthday) })
        }
    }
}

@Composable
private fun SlotButton(index: Int, scale: Float, description: String, onClick: () -> Unit) {
    val cell = BeadCabinetArt.Page.cell(index)
    Spacer(
        modifier = Modifier
            .offset(cell.left.dp * scale, cell.top.dp * scale)
            .size(cell.width.dp * scale, cell.height.dp * scale)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    )
}

/** 오늘이거나 다음에 올, 아직 받지 못한 구슬의 칸. 지난해의 장에는 없다. */
private fun BeadCabinet.nextIndex(): Int = slots.indexOfFirst { !it.isEarned && it.day.date >= today }

private fun BeadCabinet.chosenIndex(): Int? = slots.indexOfFirst { it.day.bead == chosen }.takeIf { it >= 0 }

/** 받은 칸은 등이 켜진 그림([lit])에서 그 칸만 오려 겹치고, 받지 못한 칸은 그늘을 한 겹 더 드리운다. */
private fun DrawScope.drawSlot(art: BeadCabinetArt, cell: Rect, lit: ImageBitmap?) {
    val carved = Path().apply { addRoundRect(RoundRect(cell, CornerRadius(art.round))) }
    if (lit == null) {
        drawPath(carved, SlotShade)
    } else {
        clipPath(carved) { drawPicture(lit, Rect(Offset.Zero, art.picture)) }
    }
}

/** 다음 구슬의 칸: 구슬 뒤에서 따뜻한 빛이 [breath] 만큼 번지고 가는 금빛 테가 돈다. */
private fun DrawScope.drawAwaited(cell: Rect, round: Float, breath: Float) {
    val carved = Path().apply { addRoundRect(RoundRect(cell, CornerRadius(round))) }
    val radius = cell.width * AWAITED_REACH
    clipPath(carved) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to AwaitedLight.copy(alpha = breath),
                1f to AwaitedLight.copy(alpha = 0f),
                center = cell.center,
                radius = radius,
            ),
            radius = radius,
            center = cell.center,
        )
    }
    val inside = cell.deflate(CHOSEN_LINE / 2)
    val rim = AwaitedLight.copy(alpha = breath)
    drawRoundRect(rim, inside.topLeft, inside.size, CornerRadius(round), Stroke(CHOSEN_LINE))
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

/** 나무에 되비친 빛. 아래의 필터들이 만들어질 때 읽으므로 먼저 있어야 한다. */
private val REFLECTED = floatArrayOf(20f, 15f, 11f)

/**
 * 아직 받지 못한 구슬: 색을 거의 다 빼고 윤곽만 남긴다 (2027-01-01 사용자 지적 "차이가 너무 없어서 획득하고 싶은 느낌이 덜 든다").
 * 무엇일지는 윤곽과 칸에 적힌 이름으로 짐작한다.
 */
private val Unearned = dimmed(saturation = 0.08f, brightness = 0.2f)

/** 벽에 걸린 작은 장에서는 윤곽이 뭉개지지 않게 아주 조금 밝다. */
private val UnearnedAfar = dimmed(saturation = 0.1f, brightness = 0.27f)

/** 다음에 올 구슬은 빛 앞에서 제 색이 반쯤 드러난다. */
private val Awaited = dimmed(saturation = 0.8f, brightness = 0.72f)

/** 검은 구슬도 어두운 칸에서 떠 보이게 나무에 되비친 빛([REFLECTED])을 조금 더한다. */
private fun dimmed(saturation: Float, brightness: Float) = ColorFilter.colorMatrix(
    ColorMatrix().apply {
        setToSaturation(saturation)
        repeat(RGB) { row ->
            repeat(RGB) { column -> this[row, column] *= brightness }
            this[row, OFFSET] = REFLECTED[row]
        }
    },
)
private const val OFFSET = 4
private const val RGB = 3
private val SlotShade = Color(0x59190F08)
private val AwaitedLight = Color(0xFFFFC872)
private const val AWAITED_REACH = 0.72f
private const val BREATH_FROM = 0.45f
private const val BREATH_MILLIS = 2_400
private val ContactShade = Color(0x4D2B1C10)
private const val CONTACT_WIDTH = 0.62f
private const val CONTACT_HEIGHT = 0.10f
private const val CONTACT_LIFT = 0.6f
private val ChosenLine = Color(0xFFFFF1D6)
private const val CHOSEN_LINE = 1.4f

internal const val DAY_SKELETON = "MMMMd"
