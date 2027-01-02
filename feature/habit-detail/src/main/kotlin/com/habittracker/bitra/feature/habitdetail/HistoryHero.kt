package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.text.NumberFormat

/**
 * 기록 화면의 머리: 습관 이름, 큰 숫자, 며칠 담았는지. 구슬은 여기 놓지 않는다 (2027-01-02 사용자 지적):
 * 같은 구슬이 숫자 옆·2주의 실·달력에 세 번 나와, 막 시작한 사람에게는 되풀이로만 보였다. 구슬은 달력에만 있다.
 */
@Composable
internal fun HistoryHero(
    state: HabitDetailState,
    history: HistoryYear,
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
            if (history.beads > 0) Total(beads = history.beads, modifier = Modifier.padding(top = 2.dp))
            Text(
                text = totalText(history),
                style = MaterialTheme.typography.bodyLarge,
                color = HistoryInk.quiet,
                modifier = Modifier.padding(top = if (history.beads > 0) 2.dp else 10.dp),
            )
        }
        SharedTotals(state = state, history = history, modifier = Modifier.padding(horizontal = HISTORY_SIDE))
        if (history.beads > 0) {
            HistoryFacts(history = history, modifier = Modifier.padding(top = 28.dp))
        }
    }
}

/** 올해 담은 구슬 수. 숫자만 두면 무엇을 센 것인지 알 수 없어 단위를 붙인다 (2027-01-02 사용자 지적). */
@Composable
private fun Total(beads: Int, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    Row(horizontalArrangement = Arrangement.spacedBy(UNIT_GAP), modifier = modifier) {
        Text(
            text = remember(beads, locale) { NumberFormat.getIntegerInstance(locale).format(beads) },
            style = TotalStyle,
            maxLines = 1,
            // 큰 숫자는 글자 왼쪽에 빈 곳이 있어 아래 글줄보다 들어가 보인다
            modifier = Modifier.offset(x = TotalShift).alignByBaseline(),
        )
        Text(
            text = pluralStringResource(R.plurals.habit_detail_history_unit, beads),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            modifier = Modifier.alignByBaseline(),
        )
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
 * 지금 연속 · 가장 긴 연속 · 한 주 평균. 새로 알려 주는 것이 있는 값만 둔다: 지금이 가장 긴 연속이면 한 칸으로 합치고,
 * 평균은 두 주가 지나야 나온다. 지난해에는 지금 연속이 없다.
 */
@Composable
private fun HistoryFacts(history: HistoryYear, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val number = remember(locale) { NumberFormat.getNumberInstance(locale).apply { maximumFractionDigits = 1 } }
    val facts = buildList {
        if (history.isOnLongestRun) {
            add(number.format(history.currentStreak) to stringResource(R.string.habit_detail_history_on_longest))
        } else {
            if (history.isThisYear) {
                val streak = history.currentStreak
                add(number.format(streak) to pluralStringResource(R.plurals.habit_detail_history_streak, streak))
            }
            add(number.format(history.longestRun) to stringResource(R.string.habit_detail_history_longest))
        }
        if (history.hasWeeklyPace) {
            add(number.format(history.daysPerWeek) to stringResource(R.string.habit_detail_history_per_week))
        }
    }
    Column(modifier = modifier.padding(horizontal = HISTORY_SIDE)) {
        HorizontalDivider(color = HistoryLine.now, thickness = 1.dp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(FACT_GAP),
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
        ) {
            facts.forEach { (value, label) -> Fact(value = value, label = label, modifier = Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Fact(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = HistoryInk.quiet)
        Text(
            text = stringResource(R.string.habit_detail_history_days, value),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** 화면 옆 여백과 머리 위 여백. */
internal val HISTORY_SIDE = 24.dp
internal val HERO_TOP = 16.dp

private val TotalStyle = TextStyle(
    fontFamily = MaruBuri,
    fontWeight = FontWeight.SemiBold,
    fontSize = 64.textDp,
    lineHeight = 76.textDp,
    letterSpacing = (-2).textDp,
)
private val TotalShift = (-3).dp
private val NameSize = 16.textDp
private val FACT_GAP = 16.dp
private val UNIT_GAP = 2.dp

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
