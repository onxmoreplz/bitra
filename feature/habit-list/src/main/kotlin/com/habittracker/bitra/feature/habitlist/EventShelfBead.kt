package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.jarscene.EventBeadPicture
import com.habittracker.bitra.core.jarscene.beadName
import com.habittracker.bitra.core.jarscene.dayName
import com.habittracker.bitra.core.jarscene.rememberEventBeadPicture
import com.habittracker.bitra.core.model.EventBead
import kotlin.math.roundToInt

/**
 * 기념일에 맨 위 선반 가운데의 작은 그릇으로 떨어지는 그날의 구슬 (2026-12-29, 그릇과 작은 구슬은 2027-01-02 사용자 요청).
 * 오늘 받을 수 있는 구슬이 있다는 것을 팝업 없이 알린다: 벽에 "오늘의 구슬"과 무슨 날인지를 적고, 받기 전에는 뒤의 빛이 숨 쉰다.
 * 받은 뒤([earned])에도 그날은 남아 받았다고 적는다. 화면에 들어올 때마다 다시 떨어진다([drop]). 누르면 구슬 장식장이 열린다.
 */
@Composable
internal fun EventShelfBead(
    bead: EventBead,
    earned: Boolean,
    drop: ShelfDrop,
    light: RoomLight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val picture = rememberEventBeadPicture(bead)
    val bowl = ImageBitmap.imageResource(R.drawable.shelf_bowl)
    val front = ImageBitmap.imageResource(R.drawable.shelf_bowl_front)
    LaunchedEffect(drop.entry, picture != null) {
        if (picture != null) drop.play()
    }
    val description = stringResource(
        R.string.habit_list_event_bead, stringResource(bead.dayName), stringResource(bead.beadName),
    )
    // 받기 전에만 빛이 숨 쉰다
    val breath = if (earned) null else rememberBreath()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        EventLabel(bead = bead, earned = earned, light = light)
        Spacer(
            modifier = Modifier
                .offset(y = BowlSink)
                .size(BowlWidth, BowlHeight)
                .drawBehind { breath?.let { drawGlow(drop.fall.value, it.value) } }
                .drawBehind {
                    // 그릇 → 구슬 → 그릇의 앞쪽 벽 차례로 그려 구슬이 그릇 안에 담긴다
                    drawBowl(bowl, light.filter(near = true))
                    val side = BeadSide.toPx()
                    val rest = BeadRest.toPx()
                    val edge = (size.width - side) / 2f
                    inset(left = edge, top = size.height - rest - side, right = edge, bottom = rest) {
                        picture?.let { drawFallingBead(it, drop.fall.value, light.filter(near = true)) }
                    }
                    drawBowl(front, light.filter(near = true))
                },
        )
    }
}

/** 병 위의 이름처럼 벽에 적는다. 읽어 주기는 바깥의 설명이 맡는다. */
@Composable
private fun EventLabel(bead: EventBead, earned: Boolean, light: RoomLight, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        // 가운데 칸보다 조금 넓게 쓰되, 모래시계와 다이어리를 덮지 않는 폭에서 줄을 바꾼다
        modifier = modifier
            .wrapContentWidth(unbounded = true)
            .widthIn(max = LabelWidth)
            .clearAndSetSemantics {},
    ) {
        Text(
            text = stringResource(R.string.habit_list_event_label),
            style = LabelStyle,
            color = light.look.ink ?: BookInk,
        )
        Text(
            text = if (earned) {
                stringResource(R.string.habit_list_event_received, stringResource(bead.beadName))
            } else {
                stringResource(R.string.habit_list_event_waiting, stringResource(bead.dayName))
            },
            style = MaterialTheme.typography.labelSmall.copy(fontSize = SubSize, lineHeight = SubLine),
            color = light.look.inkSoft ?: BookInkSoft,
            textAlign = TextAlign.Center,
        )
    }
}

private fun DrawScope.drawBowl(image: ImageBitmap, filter: ColorFilter?) = drawImage(
    image = image,
    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
    colorFilter = filter,
    filterQuality = FilterQuality.High,
)

@Composable
private fun rememberBreath(): State<Float> = rememberInfiniteTransition(label = "event").animateFloat(
    initialValue = GLOW_REST,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(BREATH_MILLIS, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "glow",
)

/** 구슬이 앉으면 뒤로 번지는 따뜻한 빛. */
private fun DrawScope.drawGlow(progress: Float, breath: Float) {
    val alpha = ((progress - GLOW_FROM) / (1f - GLOW_FROM)).coerceIn(0f, 1f) * GLOW_ALPHA * breath
    if (alpha == 0f) return
    val radius = size.width * GLOW_REACH
    drawCircle(
        brush = Brush.radialGradient(
            listOf(GlowColor.copy(alpha = alpha), GlowColor.copy(alpha = alpha * HALF), Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
    )
}

private fun DrawScope.drawFallingBead(picture: EventBeadPicture, progress: Float, filter: ColorFilter?) {
    if (progress == 0f) return
    val height = bounceHeight(progress)
    // 바닥 그늘은 구슬이 가까워질수록 좁고 짙다
    val spread = SHADE_WIDTH * (1f + height)
    scale(spread, SHADE_FLAT, pivot = Offset(center.x, size.height)) {
        val radius = size.width * HALF
        drawCircle(
            brush = Brush.radialGradient(
                listOf(ShadeColor.copy(alpha = SHADE_ALPHA * (1f - height)), Color.Transparent),
                center = Offset(center.x, size.height),
                radius = radius,
            ),
            radius = radius,
            center = Offset(center.x, size.height),
        )
    }
    drawImage(
        image = picture.image,
        dstOffset = IntOffset(0, (size.height * (1f - picture.foot) - height * FallFrom.toPx()).roundToInt()),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        // 목록의 위 끝에서 잘려 보이지 않게, 그 아래로 들어서면서 나타난다
        alpha = ((HIDDEN_ABOVE - height) / FADE_IN).coerceIn(0f, 1f),
        colorFilter = filter,
        filterQuality = FilterQuality.Medium,
    )
}

/** 떨어져 두 번 튕기고 멎기까지의 높이 (1 = 떨어지기 시작한 곳, 0 = 선반). [progress] 는 시간의 0~1. */
internal fun bounceHeight(progress: Float): Float {
    var start = -FIRST_FALL
    var length = FIRST_FALL * 2
    var peak = 1f
    // 한 번 튕길 때마다 걸리는 시간은 절반, 높이는 4분의 1이 된다 (같은 중력)
    while (start + length < progress && peak > STILL) {
        start += length
        length *= HALF
        peak *= HALF * HALF
    }
    if (peak <= STILL) return 0f
    val u = (progress - start) / length
    return peak * FULL_ARC * u * (1f - u)
}

/** 전의 52dp 를 4분의 1로 줄였다 (2027-01-02 사용자 요청). */
private val BeadSide = 13.dp

/** 그릇 그림 아래에서 구슬이 앉는 바닥까지 (`render_props.py shelf_bowl`). */
private val BeadRest = 8.dp
private val BowlWidth = 52.dp
private val BowlHeight = 24.dp
private val BowlSink = 11.dp
private val FallFrom = 44.dp
private val LabelWidth = 172.dp
private val SubSize = 10.textDp
private val SubLine = 14.textDp

/** 첫 낙하가 전체 시간에서 차지하는 몫. */
private const val FIRST_FALL = 0.4f
private const val STILL = 0.01f
private const val FULL_ARC = 4f
private const val HALF = 0.5f
private const val HIDDEN_ABOVE = 0.95f
private const val FADE_IN = 0.3f
private const val GLOW_FROM = 0.45f

/** 앉은 뒤에는 빛이 숨처럼 천천히 짙어졌다 옅어져 눈길을 부른다 (2026-12-31). */
private const val GLOW_REST = 0.55f
private const val BREATH_MILLIS = 2_400
private val LabelStyle = TextStyle(
    fontFamily = MaruBuri,
    fontWeight = FontWeight.Bold,
    fontSize = 12.textDp,
    lineHeight = 18.textDp,
)
private const val GLOW_ALPHA = 0.8f
private const val GLOW_REACH = 0.62f
private val GlowColor = Color(0xFFFFD795)
private const val SHADE_WIDTH = 0.95f
private const val SHADE_FLAT = 0.16f
private const val SHADE_ALPHA = 0.5f
private val ShadeColor = Color(0xFF3A2614)
