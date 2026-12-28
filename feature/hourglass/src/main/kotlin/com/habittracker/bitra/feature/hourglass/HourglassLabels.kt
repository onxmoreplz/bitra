package com.habittracker.bitra.feature.hourglass

import android.text.format.DateFormat
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.ink
import com.habittracker.bitra.core.designsystem.component.inkSoft
import com.habittracker.bitra.core.designsystem.theme.Fraunces
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.toTextDp
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 모래 윗면에 걸린 숫자. 가는 선이 모래에서 왼쪽으로 나와 숫자를 받치고, 모래가 오르내리면 함께 움직인다.
 * 정하는 동안과 다 흐른 뒤에는 아래 더미의 꼭대기에, 흐르는 동안에는 위 칸의 윗면에 걸린다.
 */
@Composable
internal fun SandLabels(
    state: HourglassState,
    scene: StillScene,
    motion: StageMotion,
    light: RoomLight,
    modifier: Modifier = Modifier,
) {
    Crossfade(
        targetState = state.phase,
        animationSpec = tween(LABEL_FADE_MILLIS),
        label = "sandLabel",
        modifier = modifier.fillMaxSize(),
    ) { phase ->
        if (phase == HourglassPhase.Running) {
            TimeLeft(left = state.left, scene = scene, motion = motion, ink = light.ink(Ink))
        } else {
            val note = state.hours?.takeIf { phase == HourglassPhase.Done }?.let { hoursText(it) }
            Minutes(
                minutes = state.minutes,
                note = note ?: stringResource(R.string.hourglass_hint),
                scene = scene,
                motion = motion,
                light = light,
            )
        }
    }
}

@Composable
private fun Minutes(
    minutes: Int,
    note: String,
    scene: StillScene,
    motion: StageMotion,
    light: RoomLight,
    modifier: Modifier = Modifier,
) {
    val ink = light.ink(Ink)
    val unit = scene.unit
    val peak = { scene.y(SandShape.peak(motion.lower.value)) }
    // 모래가 적으면 숫자가 나무 구슬과 겹치므로 선은 여기까지만 내려오고, 남은 만큼 꺾여 모래에 닿는다
    val line = { min(peak() - LINE_GAP * unit, scene.ledge - LOWEST_LINE * unit) }
    Box(
        modifier = modifier.fillMaxSize().drawBehind {
            val end = scene.centreX - LINE_SHORT * unit
            drawLine(ink, Offset(scene.margin, line()), Offset(end, line()), HAIRLINE * unit, alpha = LINE_ALPHA)
            val drop = peak() - LINE_GAP * unit
            if (drop - line() > unit) {
                drawLine(ink, Offset(end, line()), Offset(end, drop), HAIRLINE * unit, alpha = LINE_ALPHA)
            }
        },
    ) {
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = scene.dp(NOTE_TEXT).toTextDp()),
            color = light.inkSoft(SoftInk),
            maxLines = 1,
            modifier = Modifier.hung(scene.margin) { line() - NOTE_ABOVE * unit * scene.textScale },
        )
        Row(
            modifier = Modifier
                .hung(scene.margin) { line() - NUMBER_ABOVE * unit }
                .minutesSemantics(minutes),
        ) {
            Text(
                text = minutes.toString(),
                style = numberStyle(scene, SETTING_TEXT),
                color = ink,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                text = stringResource(R.string.hourglass_minutes),
                style = TextStyle(
                    fontFamily = MaruBuri,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = scene.dp(UNIT_TEXT).toTextDp(),
                ),
                color = ink,
                modifier = Modifier.alignByBaseline().padding(start = scene.dp(UNIT_GAP)),
            )
        }
    }
}

@Composable
private fun TimeLeft(
    left: Duration,
    scene: StillScene,
    motion: StageMotion,
    ink: Color,
    modifier: Modifier = Modifier,
) {
    val unit = scene.unit
    val level = { SandShape.upperLevel(motion.upper.value) }
    val line = { scene.y(GlassShape.MIDDLE + level()) }
    // 아직 다 지나지 않은 초는 남은 것으로 센다: 25분은 25:00 에서 시작해 0:00 에 끝난다
    val seconds = ((left.toMillis() + MILLIS - 1) / MILLIS).toInt()
    val spoken = stringResource(R.string.hourglass_time_left, seconds / MINUTE, seconds % MINUTE)
    Box(
        // 도는 유리가 숫자 자리를 지나가므로, 거의 다 돈 뒤에 나타난다
        modifier = modifier.fillMaxSize().graphicsLayer {
            alpha = SandPainter.fraction(motion.flip.value, LABEL_AFTER_FLIP, 1f)
        }.drawBehind {
            val end = scene.centreX - GlassShape.outside(level()) * scene.cm
            drawLine(ink, Offset(scene.margin, line()), Offset(end, line()), HAIRLINE * unit, alpha = LINE_ALPHA)
        },
    ) {
        Row(
            modifier = Modifier
                .hung(scene.margin) { line() - NUMBER_ABOVE * unit }
                .clearAndSetSemantics { contentDescription = spoken },
        ) {
            val style = numberStyle(scene, RUNNING_TEXT)
            // 이 글꼴에는 폭이 같은 숫자가 없다: 칸을 고정해 초가 바뀌어도 숫자가 흔들리지 않게 한다
            "%d:%02d".format(Locale.ROOT, seconds / MINUTE, seconds % MINUTE).forEach { letter ->
                val cell = scene.dp(RUNNING_TEXT * if (letter.isDigit()) DIGIT_CELL else COLON_CELL)
                Box(modifier = Modifier.alignByBaseline().width(cell), contentAlignment = Alignment.TopCenter) {
                    Text(text = letter.toString(), style = style, color = ink, softWrap = false, maxLines = 1)
                }
            }
        }
    }
}

/** 돌에 얕게 새긴 글자 버튼: 위쪽 모서리는 그늘지고 아래쪽 모서리는 빛을 받는다. */
@Composable
internal fun EngravedButton(
    text: String,
    scene: StillScene,
    light: RoomLight,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val style = TextStyle(
        fontFamily = MaruBuri,
        fontWeight = FontWeight.SemiBold,
        fontSize = scene.dp(ENGRAVED_TEXT).toTextDp(),
        letterSpacing = scene.dp(ENGRAVED_SPACING).toTextDp(),
    )
    val edge = scene.dp(ENGRAVED_EDGE)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .sizeIn(minWidth = 128.dp, minHeight = 56.dp)
            .padding(horizontal = 20.dp)
            .alpha(if (pressed) PRESSED_ALPHA else 1f),
    ) {
        // 밤에는 어두운 돌에 글자색을 채워 읽히게 하고, 아래 모서리에 닿던 햇빛은 지운다
        val lit = if (light.look.ink == null) EngravedLight else Color.Transparent
        Text(text, Modifier.offset(y = edge).clearAndSetSemantics {}, color = lit, style = style)
        Text(text, Modifier.offset(y = -edge / 2).clearAndSetSemantics {}, color = EngravedShade, style = style)
        Text(text = text, style = style, color = light.ink(EngravedInk))
    }
}

/** 왼쪽 [x] 에서 시작하고 글자의 밑선이 [baseline] 에 오게 놓는다. 자리는 배치 단계에서만 읽는다. */
private fun Modifier.hung(x: Float, baseline: () -> Float) = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    layout(placeable.width, placeable.height) {
        placeable.place(x.roundToInt(), (baseline() - placeable[FirstBaseline]).roundToInt())
    }
}

@Composable
private fun Modifier.minutesSemantics(minutes: Int): Modifier {
    val spoken = pluralStringResource(R.plurals.hourglass_minutes_spoken, minutes, minutes)
    return clearAndSetSemantics { contentDescription = spoken }
}

@Composable
private fun numberStyle(scene: StillScene, size: Float) = TextStyle(
    fontFamily = Fraunces,
    fontWeight = FontWeight.Light,
    fontSize = scene.dp(size).toTextDp(),
)

/** 시안의 dp 를 이 화면의 dp 로. 글과 글 사이 간격은 넓은 화면에서 조금 더 크다. */
@Composable
private fun StillScene.dp(value: Float): Dp = with(LocalDensity.current) { (value * unit * textScale).toDp() }

/** 뒤집은 시각과 다 떨어진 시각 "9:53 – 10:18". */
@Composable
private fun hoursText(hours: HourglassHours): String {
    val locale = LocalConfiguration.current.locales[0]
    val skeleton = if (DateFormat.is24HourFormat(LocalContext.current)) "Hm" else "hm"
    val format = remember(locale, skeleton) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale)
    }
    return stringResource(R.string.hourglass_hours, format.format(hours.from), format.format(hours.to))
}

private val Ink = Color(0xFF3A322B)
private val SoftInk = Color(0xFF685E54)

/** 새긴 글자: 파인 바닥의 색, 위쪽 모서리의 그늘, 아래쪽 모서리에 닿는 빛. */
private val EngravedInk = Color(0xFF625A50)
private val EngravedShade = Color(0x59362D25)
private val EngravedLight = Color(0xB3FFFFFF)

private const val LABEL_FADE_MILLIS = 500
private const val LABEL_AFTER_FLIP = 0.88f
private const val MILLIS = 1_000
private const val MINUTE = 60
private const val HAIRLINE = 0.7f
private const val LINE_ALPHA = 0.7f

/** 선은 모래 꼭대기에서 이만큼 위에, 이만큼 왼쪽에서 끝난다. */
private const val LINE_GAP = 2f
private const val LINE_SHORT = 6f

/** 숫자를 받치는 선의 가장 낮은 자리 (돌 모서리에서 위로). 나무 구슬 바로 위다. */
private const val LOWEST_LINE = 76f
private const val NUMBER_ABOVE = 12f
private const val NOTE_ABOVE = 84f
private const val SETTING_TEXT = 76f
private const val RUNNING_TEXT = 40f
private const val UNIT_TEXT = 17f
private const val UNIT_GAP = 7f
private const val NOTE_TEXT = 12.5f
private const val DIGIT_CELL = 0.6f
private const val COLON_CELL = 0.24f
private const val ENGRAVED_TEXT = 19f
private const val ENGRAVED_SPACING = 1.2f
private const val ENGRAVED_EDGE = 0.7f
private const val PRESSED_ALPHA = 0.55f

