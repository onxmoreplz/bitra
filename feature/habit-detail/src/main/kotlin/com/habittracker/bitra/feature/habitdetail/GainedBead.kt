package com.habittracker.bitra.feature.habitdetail

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.ButtonBottomGap
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import com.habittracker.bitra.core.jarscene.beadName
import com.habittracker.bitra.core.jarscene.rememberEventBeadPicture
import com.habittracker.bitra.core.model.EventBeads
import com.habittracker.bitra.core.model.EventDay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * 기념일 구슬을 처음 받은 순간 (2026-12-29 사용자 승인): 구슬이 병에 떨어져 멎으면 둘레가 어두워지고,
 * 그 구슬이 커지며 따뜻한 빛과 금빛 가루가 천천히 떠오른다. 아무 데나 누르면 병으로 돌아간다.
 */
@Composable
internal fun GainedBeadOverlay(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gained = state.gained ?: return
    val show = remember(gained) { Animatable(0f) }
    LaunchedEffect(gained) {
        // 병에 떨어지는 모습을 먼저 다 본다
        show.animateTo(1f, tween(SHOW_MILLIS, delayMillis = WAIT_FOR_LANDING_MILLIS, easing = LinearEasing))
    }
    // 구슬이 떨어지는 동안에는 병을 가리지도, 누름을 막지도 않는다
    val visible by remember(gained) { derivedStateOf { show.value > 0f } }
    if (!visible) return
    BackHandler { onIntent(HabitDetailIntent.DismissGained) }
    GainedBead(
        gained = gained,
        // 막 담은 구슬이 저장되기 전이라도 이 구슬까지 센다
        count = remember(gained, state.earnedEventDays) {
            val earned = state.earnedEventDays + gained.date
            EventBeads.calendar(gained.date.year).count { it.date in earned }
        },
        progress = { show.value },
        onIntent = onIntent,
        modifier = modifier,
    )
}

@Composable
internal fun GainedBead(
    gained: EventDay,
    count: Int,
    progress: () -> Float,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = rememberEventBeadPicture(gained.bead)?.image
    val dust = remember(gained) { Dust.scatter() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawRect(Scrim.copy(alpha = SCRIM_ALPHA * part(progress(), 0f, SCRIM_END))) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onIntent(HabitDetailIntent.DismissGained) },
            ),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Spacer(
                modifier = Modifier.size(BeadSide).drawBehind { drawGained(image, dust, progress()) },
            )
            GainedWords(
                gained = gained,
                count = count,
                modifier = Modifier
                    .padding(top = 30.dp, start = 24.dp, end = 24.dp)
                    .graphicsLayer { alpha = part(progress(), WORDS_FROM, WORDS_END) },
            )
        }
        // 어두운 막 위라 밤의 버튼처럼 밝은 테를 두른다. 아래에 깔린 "구슬 담기"와 같은 자리다
        HabitTrackerTheme(night = true) {
            BitraButton(
                text = stringResource(R.string.habit_detail_gained_open),
                onClick = { onIntent(HabitDetailIntent.OpenBeadCabinet) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, bottom = ButtonBottomGap)
                    .graphicsLayer { alpha = part(progress(), WORDS_END, 1f) },
            )
        }
    }
}

@Composable
private fun GainedWords(gained: EventDay, count: Int, modifier: Modifier = Modifier) {
    val date = rememberDateFormat(DAY_SKELETON).format(gained.date)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(
            text = stringResource(gained.bead.beadName),
            style = MaterialTheme.typography.headlineMedium,
            color = Words,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.habit_detail_gained_day, date),
            style = MaterialTheme.typography.bodyMedium,
            color = WordsSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        val total = remember(gained.date.year) { EventBeads.calendar(gained.date.year).size }
        Text(
            text = stringResource(R.string.habit_detail_gained_count, gained.date.year, count, total),
            style = MaterialTheme.typography.bodyMedium,
            color = Gold,
            modifier = Modifier.padding(top = 22.dp),
        )
    }
}

private fun DrawScope.drawGained(image: ImageBitmap?, dust: List<Dust>, progress: Float) {
    val grown = part(progress, SCRIM_END * HALF, GROWN)
    if (grown == 0f || image == null) return
    val glow = size.width * GLOW_REACH
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = GlowFade.map { (at, share) -> at to Gold.copy(alpha = GLOW_ALPHA * share * grown) }
                .toTypedArray(),
            center = center,
            radius = glow,
        ),
        radius = glow,
    )
    dust.forEach { drawDust(it, progress) }
    val reach = FIRST_SIZE + (1f - FIRST_SIZE) * grown
    scale(reach, center) {
        drawImage(
            image = image,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            alpha = (grown / QUICK_FADE).coerceAtMost(1f),
            filterQuality = FilterQuality.High,
        )
    }
}

/** 구슬 둘레에서 떠올라 스러지는 금빛 가루 한 톨. 자리는 구슬 크기의 배수다. */
private fun DrawScope.drawDust(grain: Dust, progress: Float) {
    val life = part(progress, grain.from, 1f, eased = false)
    val shine = sin(life * PI.toFloat() * LAST_SHINE)
    if (life == 0f) return
    val at = center + Offset(grain.x, grain.y - DUST_RISE * life) * size.width
    drawCircle(DustColor.copy(alpha = shine.coerceIn(0f, 1f)), radius = grain.size.dp.toPx(), center = at)
}

internal class Dust(val x: Float, val y: Float, val size: Float, val from: Float) {
    companion object {
        /** 늘 같은 자리에 흩뿌린다. 화면을 다시 그려도 가루가 튀지 않는다. */
        fun scatter(): List<Dust> {
            val random = Random(SEED)
            return List(GRAINS) {
                Dust(
                    x = random.nextFloat() * SPREAD - SPREAD / 2,
                    y = random.nextFloat() * SPREAD - SPREAD / 2,
                    size = SMALLEST + random.nextFloat() * SMALLEST,
                    from = SCRIM_END + random.nextFloat() * LATEST,
                )
            }
        }
    }
}

/** 전체 [progress] 에서 [from]~[to] 구간의 0~1. 천천히 시작해 천천히 멎는다. */
private fun part(progress: Float, from: Float, to: Float, eased: Boolean = true): Float {
    val t = ((progress - from) / (to - from)).coerceIn(0f, 1f)
    return if (eased) t * t * (SMOOTH - 2 * t) else t
}

private val BeadSide = 210.dp

/** 구슬이 병에 떨어져 멎기까지. */
private const val WAIT_FOR_LANDING_MILLIS = 1_500
private const val SHOW_MILLIS = 2_600
private const val DAY_SKELETON = "MMMMd"

private const val SCRIM_END = 0.3f
private const val GROWN = 0.5f
private const val WORDS_FROM = 0.42f
private const val WORDS_END = 0.62f
private const val FIRST_SIZE = 0.35f
private const val QUICK_FADE = 0.4f
private const val HALF = 0.5f
private const val SMOOTH = 3f

private const val GLOW_REACH = 1.1f
private const val GLOW_ALPHA = 0.5f
private val GlowFade = listOf(0f to 1f, 0.4f to 0.7f, 0.7f to 0.2f, 1f to 0f)

private const val SEED = 27
private const val GRAINS = 34
private const val SPREAD = 1.9f
private const val SMALLEST = 0.8f
private const val LATEST = 0.4f
private const val DUST_RISE = 0.22f

/** 가루는 다 스러지지 않고 조금 남아 반짝인다. */
private const val LAST_SHINE = 0.72f

private const val SCRIM_ALPHA = 0.78f
private val Scrim = Color(0xFF2B2420)
private val Words = Color(0xFFFBF4E8)
private val WordsSoft = Color(0xFFDCD0C0)
private val Gold = Color(0xFFF0C987)
private val DustColor = Color(0xFFFFE3A8)
