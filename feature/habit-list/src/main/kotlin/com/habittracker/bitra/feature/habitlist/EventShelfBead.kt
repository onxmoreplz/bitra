package com.habittracker.bitra.feature.habitlist

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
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
 * 기념일에 맨 위 선반 가운데로 떨어져 앉는 그날의 구슬 (2026-12-29). 오늘 받을 수 있는 구슬이 있다는 것을 팝업 없이 알린다.
 * 받은 뒤([earned])에도 그날은 남아 받았다고 적고, 뒤의 빛만 거둔다 (2027-01-02 사용자 요청).
 * 앱을 열고 처음 볼 때 한 번만 떨어지고, 다른 화면에 다녀오면 앉아 있다. 누르면 구슬 장식장이 열린다.
 */
@Composable
internal fun EventShelfBead(
    bead: EventBead,
    earned: Boolean,
    light: RoomLight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val picture = rememberEventBeadPicture(bead)
    var landed by rememberSaveable(bead) { mutableStateOf(false) }
    val fall = remember(bead) { Animatable(if (landed) 1f else 0f) }
    LaunchedEffect(picture != null) {
        if (picture == null || landed) return@LaunchedEffect
        fall.animateTo(1f, tween(FALL_MILLIS, delayMillis = FALL_DELAY_MILLIS, easing = LinearEasing))
        landed = true
    }
    val description = stringResource(
        R.string.habit_list_event_bead, stringResource(bead.dayName), stringResource(bead.beadName),
    )
    // 받기 전에만 빛이 숨 쉰다
    val breath = if (earned) null else rememberBreath()
    val label = if (earned) R.string.habit_list_event_label_earned else R.string.habit_list_event_label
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
        // 병 위의 이름처럼 벽에 적는다. 구슬이 지나간 뒤에 나타난다
        Text(
            text = stringResource(label),
            style = LabelStyle,
            color = light.look.ink ?: BookInk,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentWidth(unbounded = true)
                .clearAndSetSemantics {}
                .graphicsLayer { alpha = ((fall.value - LABEL_FROM) / (1f - LABEL_FROM)).coerceIn(0f, 1f) },
        )
        Spacer(
            modifier = Modifier
                .offset(y = BeadSink)
                .size(BeadSide)
                .drawBehind { breath?.let { drawGlow(fall.value, it.value) } }
                .drawBehind { picture?.let { drawFallingBead(it, fall.value, light.filter(near = true)) } },
        )
    }
}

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

private val BeadSide = 52.dp
private val BeadSink = 7.dp
private val FallFrom = 120.dp
private const val FALL_MILLIS = 1_300
private const val FALL_DELAY_MILLIS = 450

/** 첫 낙하가 전체 시간에서 차지하는 몫. */
private const val FIRST_FALL = 0.4f
private const val STILL = 0.01f
private const val FULL_ARC = 4f
private const val HALF = 0.5f
private const val HIDDEN_ABOVE = 0.55f
private const val FADE_IN = 0.3f
private const val GLOW_FROM = 0.45f

/** 앉은 뒤에는 빛이 숨처럼 천천히 짙어졌다 옅어져 눈길을 부른다 (2026-12-31). */
private const val GLOW_REST = 0.55f
private const val BREATH_MILLIS = 2_400
private const val LABEL_FROM = 0.8f
private val LabelStyle = TextStyle(
    fontFamily = MaruBuri,
    fontWeight = FontWeight.Bold,
    fontSize = 12.textDp,
    lineHeight = 18.textDp,
)
private const val GLOW_ALPHA = 0.8f
private const val GLOW_REACH = 1.25f
private val GlowColor = Color(0xFFFFD795)
private const val SHADE_WIDTH = 0.95f
private const val SHADE_FLAT = 0.16f
private const val SHADE_ALPHA = 0.5f
private val ShadeColor = Color(0xFF3A2614)
