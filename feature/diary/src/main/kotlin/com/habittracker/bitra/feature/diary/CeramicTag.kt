package com.habittracker.bitra.feature.diary

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.WEEK_DAYS
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * 한 달에 거는 도자기 이름표와 황동 핀 (2027-01-01 사용자 선택). 글을 쓴 날에는 흰 유약의 이름표가 걸린다.
 * 넷이 조금씩 달라 나란히 걸려도 찍어 낸 것처럼 보이지 않는다.
 */
@Stable
internal class CeramicTagArt(
    private val white: List<ImageBitmap>,
    val pin: ImageBitmap,
) {
    fun white(variant: Int): ImageBitmap = white[variant.mod(white.size)]
}

@Composable
internal fun rememberCeramicTagArt(): CeramicTagArt {
    val white = listOf(
        ImageBitmap.imageResource(R.drawable.diary_tag_white_1),
        ImageBitmap.imageResource(R.drawable.diary_tag_white_2),
        ImageBitmap.imageResource(R.drawable.diary_tag_white_3),
        ImageBitmap.imageResource(R.drawable.diary_tag_white_4),
    )
    val pin = ImageBitmap.imageResource(R.drawable.diary_pin)
    return remember(white, pin) { CeramicTagArt(white, pin) }
}

/**
 * 한 날에 무엇이 걸려 있는지. [variant] 는 넷 가운데 어느 이름표인지, [arrives] 는 방금 쓴 글이라 지금 걸리는 중인지다.
 * 오지 않은 날([isFuture])의 핀은 옅게 물러난다.
 */
internal data class DayTag(
    val written: Boolean,
    val picked: Boolean,
    val variant: Int,
    val arrives: Boolean = false,
    val isFuture: Boolean = false,
)

/** 마지막으로 본 뒤에 새로 쓴 글이 꼭 한 편이면 그 날짜. [hung] 은 그때 걸려 있던 날들이고, 처음 본 것이면 null 이다. */
internal fun newlyWritten(hung: LongArray?, written: Set<LocalDate>): LocalDate? =
    if (hung == null) null else written.filter { it.toEpochDay() !in hung }.singleOrNull()

/** 나란한 날과 위아래 날이 같은 이름표가 되지 않게 고른다. */
internal fun variantOf(date: LocalDate): Int =
    (date.toEpochDay() + date.toEpochDay() * VARIANT_STEP / WEEK_DAYS).toInt()

/**
 * 이름표 한 장의 움직임. [hung] 은 걸리는 동안 0(아직 없다)에서 1(멎었다)까지, [ring] 은 고른 날의 테가 나타난 정도다.
 * 두 값은 그리기 단계에서만 읽는다 (CMP-03).
 */
@Stable
internal class TagMotion(private val hanging: State<Float>, private val ringing: State<Float>) {
    val hung: Float get() = hanging.value
    val ring: Float get() = ringing.value
}

@Composable
internal fun rememberTagMotion(tag: DayTag): TagMotion {
    val hanging = remember { Animatable(if (tag.arrives) 0f else 1f) }
    val ringing = animateFloatAsState(
        targetValue = if (tag.picked) 1f else 0f,
        animationSpec = tween(RING_MILLIS),
        label = "pickedRing",
    )
    LaunchedEffect(hanging) {
        // 글 화면이 물러난 뒤에 걸린다
        if (hanging.value < 1f) hanging.animateTo(1f, tween(HANG_MILLIS, HANG_DELAY_MILLIS, LinearEasing))
    }
    return remember(hanging, ringing) { TagMotion(hanging.asState(), ringing) }
}

/**
 * 핀과 이름표를 그린다. 이름표의 가운데가 이 자리의 가운데에 온다. [scale] 은 좁은 칸에서 함께 줄이는 비율이다.
 * 이름표에 적는 숫자는 [swingingWith] 를 붙여 같이 흔들리게 한다.
 */
internal fun Modifier.ceramicTag(
    tag: DayTag,
    art: CeramicTagArt,
    light: RoomLight,
    motion: TagMotion,
    scale: Float,
): Modifier = drawBehind {
    val filter = light.filter(near = true)
    val pose = hangingPose(motion.hung)
    if (!tag.written || pose.alpha < 1f) drawHung(art.pin, scale, filter, if (tag.isFuture) FUTURE_PIN else 1f)
    if (!tag.written) return@drawBehind
    val pin = pinCenter(size, scale)
    withTransform({
        rotate(pose.degrees, pin)
        scale(pose.scale, pose.scale, pin)
    }) {
        drawHung(art.white(tag.variant), scale, filter, pose.alpha)
    }
}

/** 고른 날의 가는 테. 이름표와 조금 떨어져 두르고, 이름표가 흔들려도 제자리에 있다. 글이 없는 날도 자리와 크기가 같다. */
internal fun Modifier.pickedRing(motion: TagMotion, scale: Float, color: Color): Modifier = drawBehind {
    if (motion.ring <= 0f) return@drawBehind
    val ring = Size((RingSize.width * scale).toPx(), (RingSize.height * scale).toPx())
    drawRoundRect(
        color = color,
        topLeft = Offset((size.width - ring.width) / 2f, (size.height - ring.height) / 2f),
        size = ring,
        cornerRadius = CornerRadius((RingCorner * scale).toPx()),
        alpha = motion.ring,
        style = Stroke(RingLine.toPx()),
    )
}

/** 이름표에 적힌 글자를 이름표와 한 몸으로 움직인다. 이름표를 그리는 자리와 크기가 같아야 한다. */
internal fun Modifier.swingingWith(motion: TagMotion, scale: Float): Modifier = graphicsLayer {
    val pose = hangingPose(motion.hung)
    val pin = pinCenter(size, scale)
    transformOrigin = TransformOrigin(pin.x / size.width, pin.y / size.height)
    rotationZ = pose.degrees
    scaleX = pose.scale
    scaleY = pose.scale
    alpha = pose.alpha
}

internal class HangingPose(val degrees: Float, val scale: Float, val alpha: Float)

/** 손에서 떠난 이름표가 핀에 걸려 두어 번 흔들리다 멎는다. [progress] 가 1 이면 곧게 걸려 있다. */
internal fun hangingPose(progress: Float): HangingPose {
    if (progress >= 1f) return StillPose
    val set = (progress / SET_SHARE).coerceIn(0f, 1f)
    val settle = exp(-SWING_DAMPING * progress) * (1f - progress)
    return HangingPose(
        degrees = SWING_DEGREES * settle * cos(2 * PI.toFloat() * SWINGS * progress),
        scale = 1f + LIFT * (1f - set) * (1f - set),
        alpha = set,
    )
}

/** 이름표의 가운데가 자리의 가운데에 오게 할 때 핀이 놓이는 곳. */
private fun Density.pinCenter(size: Size, scale: Float): Offset =
    Offset(size.width / 2f, size.height / 2f - (PinAboveCenter * scale).toPx())

private fun DrawScope.drawHung(image: ImageBitmap, scale: Float, filter: ColorFilter?, alpha: Float = 1f) {
    val pin = pinCenter(size, scale)
    drawImage(
        image = image,
        dstOffset = IntOffset(
            (pin.x - (PinInPicture.x * scale).toPx()).roundToInt(),
            (pin.y - (PinInPicture.y * scale).toPx()).roundToInt(),
        ),
        dstSize = IntSize((PictureSize.width * scale).roundToPx(), (PictureSize.height * scale).roundToPx()),
        alpha = alpha,
        colorFilter = filter,
        filterQuality = FilterQuality.Medium,
    )
}

/** 그림의 크기와 그 안에서 핀이 있는 곳, 핀에서 이름표 가운데까지. `scripts/diary/render_ceramic_tags.py` 의 치수와 같다. */
private val PictureSize = DpSize(60.dp, 66.dp)
private val PinInPicture = DpOffset(27.dp, 13.dp)
private val PinAboveCenter = 15.1.dp

private val StillPose = HangingPose(degrees = 0f, scale = 1f, alpha = 1f)

private const val VARIANT_STEP = 2
private const val FUTURE_PIN = 0.45f

/** 고른 날의 테: 이름표(31×41.5dp)와 사이를 2.5dp 쯤 둔다. */
private val RingSize = DpSize(37.dp, 47.5.dp)
private val RingCorner = 9.5.dp
private val RingLine = 1.3.dp
private const val RING_MILLIS = 220
private const val HANG_MILLIS = 1_600
private const val HANG_DELAY_MILLIS = 360

/** 걸리는 시간 가운데 손이 이름표를 핀에 대는 앞부분의 몫과, 그동안 벽에서 떠 있어 커 보이는 만큼. */
private const val SET_SHARE = 0.16f
private const val LIFT = 0.14f
private const val SWING_DEGREES = 9f
private const val SWINGS = 2.5f
private const val SWING_DAMPING = 3.4f
