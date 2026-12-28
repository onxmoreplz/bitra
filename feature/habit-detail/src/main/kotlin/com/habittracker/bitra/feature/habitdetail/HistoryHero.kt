package com.habittracker.bitra.feature.habitdetail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadSprites
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.drawBead
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.BeadColor
import java.text.NumberFormat
import java.time.format.TextStyle as DateTextStyle

/** 기록 화면의 머리: 습관 이름, 구슬로 마침표를 찍은 큰 숫자, 며칠 담았는지. 올해면 최근 2주의 실이 이어진다. */
@Composable
internal fun HistoryHero(
    state: HabitDetailState,
    history: HistoryYear,
    sprites: BeadSprites,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = HERO_TOP)) {
        Column(modifier = Modifier.padding(horizontal = HISTORY_SIDE).semantics(mergeDescendants = true) {}) {
            Text(
                text = state.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = NameSize),
                color = HistoryInk.quiet,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BeadTotal(beads = history.beads, color = state.beadStyle.colorAt(0), sprites = sprites)
            Text(
                text = totalText(history),
                style = MaterialTheme.typography.bodyLarge,
                color = HistoryInk.quiet,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        SharedTotals(state = state, history = history, modifier = Modifier.padding(horizontal = HISTORY_SIDE))
        if (history.beads > 0) {
            if (history.isThisYear) {
                RecentThread(history = history, sprites = sprites, modifier = Modifier.padding(top = 30.dp))
            }
            HistoryFacts(history = history, modifier = Modifier.padding(top = 30.dp))
        }
    }
}

/** "421" 다음에 마침표 대신 구슬 한 알이 숫자의 밑선에 앉는다. */
@Composable
private fun BeadTotal(beads: Int, color: BeadColor, sprites: BeadSprites, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    Row(modifier = modifier.padding(top = 4.dp)) {
        Text(
            text = remember(beads, locale) { NumberFormat.getIntegerInstance(locale).format(beads) },
            style = TotalStyle,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            // 큰 숫자는 글자 왼쪽에 빈 곳이 있어 아래 글줄보다 들어가 보인다
            modifier = Modifier.offset(x = TotalShift).alignByBaseline(),
        )
        if (beads > 0) {
            Spacer(
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(PERIOD_SIZE)
                    .alignBy { it.measuredHeight }
                    .drawBehind { drawBead(sprites, color, center, size.minDimension) },
            )
        }
    }
}

@Composable
private fun totalText(history: HistoryYear): String = when {
    history.beads == 0 -> stringResource(R.string.habit_detail_history_empty)
    history.totalDays == 1 -> pluralStringResource(R.plurals.habit_detail_history_first_day, history.beads)
    else -> pluralStringResource(
        R.plurals.habit_detail_history_on_days,
        history.beads,
        history.beadDays.size,
        history.totalDays,
    )
}

/** 함께 채우는 병: 이 해에 각자 담은 수. */
@Composable
private fun SharedTotals(state: HabitDetailState, history: HistoryYear, modifier: Modifier = Modifier) {
    val shared = state.shared ?: return
    val counts = history.drops.groupingBy { shared.owner(it)?.uid }.eachCount()
    Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = modifier.padding(top = 14.dp)) {
        shared.members.sortedBy { it.uid != shared.myUid }.forEach { member ->
            val name = if (member.uid == shared.myUid) {
                stringResource(R.string.habit_detail_shared_you)
            } else {
                member.displayLabel()
            }
            MemberCount(color = member.color, name = name, count = counts[member.uid] ?: 0)
        }
    }
}

/**
 * 최근 2주: 화면 왼쪽 끝에서 들어온 실에 하루 한 알씩 꿰여 있고 오늘에서 매듭이 진다. 담지 않은 날은 실만 보인다.
 * 화면을 열면 구슬이 왼쪽에서 미끄러져 들어와 제자리에 선다.
 */
@Composable
private fun RecentThread(history: HistoryYear, sprites: BeadSprites, modifier: Modifier = Modifier) {
    val slide = remember { Animatable(0f) }
    LaunchedEffect(Unit) { slide.animateTo(1f, tween(SLIDE_MILLIS, easing = LinearEasing)) }
    val days = history.recentDays
    val thread = HistoryThread.now
    // 아래 큰 구슬들과 같은 이야기라 읽어 주지 않는다: 연속 일수는 바로 아래 글로 읽힌다
    Column(modifier = modifier.fillMaxWidth().clearAndSetSemantics {}) {
        Canvas(modifier = Modifier.fillMaxWidth().height(THREAD_HEIGHT)) {
            val side = HISTORY_SIDE.toPx()
            val column = (size.width - side * 2) / days.size
            val y = size.height / 2f
            val end = side + column * (days.size - HALF) + THREAD_TAIL.toPx()
            // 펼친 폴드에서는 이 자리가 화면 끝보다 안쪽이라, 더 왼쪽에서부터 긋는다
            drawLine(thread, Offset(-side, y), Offset(end, y), strokeWidth = 1.dp.toPx())
            drawCircle(thread, radius = 2.dp.toPx(), center = Offset(end, y))
            days.forEachIndexed { index, day ->
                val shown = history.days[day] ?: return@forEachIndexed
                val home = side + column * (index + HALF)
                // 오른쪽 끝 구슬부터 차례로 들어온다
                val order = (days.lastIndex - index) * SLIDE_STAGGER
                val moved = BitraMotion.Emphasized.transform(((slide.value - order) / SLIDE_SHARE).coerceIn(0f, 1f))
                val x = -column + (home + column) * moved
                val largest = minOf(column * THREAD_BEAD_SHARE, THREAD_BEAD_MAX.toPx())
                drawHistoryDay(sprites, shown, Offset(x, y), largest)
            }
        }
        DayLetters(history = history)
    }
}

@Composable
private fun DayLetters(history: HistoryYear, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    Row(modifier = modifier.fillMaxWidth().padding(horizontal = HISTORY_SIDE)) {
        history.recentDays.forEach { day ->
            val isToday = day == history.today
            Text(
                text = day.dayOfWeek.getDisplayName(DateTextStyle.NARROW, locale),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isToday) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (isToday) MaterialTheme.colorScheme.onBackground else HistoryInk.faint,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 지금 연속 · 가장 긴 연속 · 한 주 평균. 지난 해에는 지금 연속을 뺀다. */
@Composable
private fun HistoryFacts(history: HistoryYear, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val number = remember(locale) { NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 } }
    Column(modifier = modifier.padding(horizontal = HISTORY_SIDE)) {
        HorizontalDivider(color = HistoryLine.now, thickness = 1.dp)
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            if (history.isThisYear) {
                val streak = history.currentStreak
                Fact(
                    value = number.format(streak),
                    label = pluralStringResource(R.plurals.habit_detail_history_streak, streak),
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(color = HistoryLine.now, thickness = 1.dp, modifier = Modifier.fillMaxHeight())
            }
            Fact(
                value = number.format(history.longestRun),
                label = stringResource(R.string.habit_detail_history_longest),
                modifier = Modifier.weight(1f).padding(start = if (history.isThisYear) FACT_GAP else 0.dp),
            )
            VerticalDivider(color = HistoryLine.now, thickness = 1.dp, modifier = Modifier.fillMaxHeight())
            Fact(
                value = number.format(history.daysPerWeek),
                label = stringResource(R.string.habit_detail_history_per_week),
                modifier = Modifier.weight(1f).padding(start = FACT_GAP),
            )
        }
        HorizontalDivider(color = HistoryLine.now, thickness = 1.dp)
    }
}

@Composable
private fun Fact(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(vertical = 16.dp).semantics(mergeDescendants = true) {}) {
        Text(
            text = stringResource(R.string.habit_detail_history_days, value),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
        )
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = HistoryInk.quiet)
    }
}

/** 화면 옆 여백과 머리 위 여백. */
internal val HISTORY_SIDE = 24.dp
internal val HERO_TOP = 16.dp

private val TotalStyle = TextStyle(
    fontFamily = MaruBuri,
    fontWeight = FontWeight.SemiBold,
    fontSize = 88.textDp,
    lineHeight = 100.textDp,
    letterSpacing = (-3).textDp,
)
private val TotalShift = (-4).dp
private val NameSize = 16.textDp
private val PERIOD_SIZE = 19.dp
private val FACT_GAP = 16.dp

private val THREAD_HEIGHT = 40.dp
private val THREAD_TAIL = 16.dp
private val THREAD_BEAD_MAX = 24.dp
private const val THREAD_BEAD_SHARE = 0.86f
private const val HALF = 0.5f
private const val SLIDE_MILLIS = 1_100
private const val SLIDE_STAGGER = 0.03f
private const val SLIDE_SHARE = 0.6f

internal val HeadingSize = 22.textDp
// 낮 색은 비치는 갈색이다: 땅거미에 가라앉은 바탕 위에서도 바탕보다 밝게 뜨지 않고 흰 바탕에서와 같은 만큼 짙다
internal val HistoryThread = DayNight(Color(0x80AB977F), Color(0xFFA79C8E))
internal val HistoryLine = DayNight(Color(0x40B3A38F), NightTones.Line)
internal val SoftInk = Color(0xFF6A6058)
internal val QuietInk = DayNight(Color(0xFF857A6F), NightTones.Quiet)
internal val FaintInk = DayNight(Color(0xFFA0958A), NightTones.Faint)

/** 기록 화면의 흐린 글자. 땅거미에는 [com.habittracker.bitra.core.designsystem.component.RoomInk] 가 가라앉은 바탕만큼 짙게 한다. */
internal object HistoryInk {
    val quiet: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.onSurfaceVariant

    /** 요일·달마다의 수처럼 한 단계 더 물러난 글자. */
    val faint: Color
        @Composable @ReadOnlyComposable
        get() = quiet.copy(alpha = FAINT)

    private const val FAINT = 0.78f
}
