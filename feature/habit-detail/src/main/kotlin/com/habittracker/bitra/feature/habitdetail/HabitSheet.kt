package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import com.habittracker.bitra.core.designsystem.component.BitraRollingNumber
import com.habittracker.bitra.core.designsystem.component.BitraButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
internal fun HabitSheet(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
    onShelfSlotPlace: (Offset) -> Unit = {},
) {
    Column(
        modifier = modifier
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
    ) {
        // 글자를 크게 키워도 버튼이 잘리지 않도록 위쪽(이름·수·선반)만 스크롤하고 버튼은 아래에 고정한다
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            HorizontalDivider(color = DividerInk)
            SheetHeader(state = state, onIntent = onIntent, modifier = Modifier.padding(top = 22.dp))
            SharedCounts(state = state, onIntent = onIntent, modifier = Modifier.padding(top = 14.dp))
            ShelfRow(
                jars = state.shelfJars,
                capacity = state.jarSize.beads,
                beadStyle = state.beadStyle,
                modifier = Modifier.padding(top = 28.dp),
                onNextSlotPlace = onShelfSlotPlace,
                onOpenJar = { onIntent(HabitDetailShelfIntent.OpenShelfJar(it)) },
            )
        }
        SheetActions(
            state = state,
            onIntent = onIntent,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        )
    }
}

@Composable
private fun SheetHeader(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 숫자가 굴러 바뀌는 동안 움직이는 글자의 밑선을 읽으면 정렬이 흔들린다(2026-12-15). 밑선은 글자 모양에서 미리 재서 고정한다
    val countStyle = MaterialTheme.typography.headlineMedium.copy(fontSize = CountSize, lineHeight = CountSize)
    val countBaseline = rememberTextMeasurer().measure(text = "0", style = countStyle).firstBaseline.roundToInt()
    Column(modifier = modifier) {
        // 이름·담은 수가 한 줄, 다짐·"기록 보기" 가 다음 줄: 두 줄 모두 글자 밑선(baseline)을 맞춰 한 덩어리로 읽히게 한다
        Row {
            Text(
                text = state.title,
                style = titleStyleFor(state.title.length),
                maxLines = TITLE_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).alignByBaseline(),
            )
            BeadCount(state = state, style = countStyle, modifier = Modifier.alignBy { countBaseline })
        }
        Row {
            Text(
                text = stringResource(R.string.habit_detail_pace, state.dailyLimit, state.streakDays),
                style = MaterialTheme.typography.bodyLarge,
                color = SubInk,
                modifier = Modifier.weight(1f).alignByBaseline(),
            )
            Text(
                text = stringResource(R.string.habit_detail_open_board),
                style = MaterialTheme.typography.labelLarge,
                color = SubInk,
                modifier = Modifier
                    .alignByBaseline()
                    .clickable(role = Role.Button) { onIntent(HabitDetailIntent.OpenYearBoard) }
                    .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
            )
        }
        if (state.isJarFullPending) {
            Text(
                text = stringResource(R.string.habit_detail_jar_full),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = stringResource(R.string.habit_detail_jar_full_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 이름이 길면 글자를 줄여 윗부분이 넘치지 않게 한다 (2026-12-17). 글자 수 구간별로 한 단계씩 줄이고 두 줄까지 보인다. */
@Composable
private fun titleStyleFor(length: Int): TextStyle {
    val base = MaterialTheme.typography.headlineMedium
    val scale = when {
        length <= TITLE_SHORT -> 1f
        length <= TITLE_MEDIUM -> TITLE_MEDIUM_SCALE
        else -> TITLE_LONG_SCALE
    }
    return if (scale == 1f) base else base.copy(fontSize = base.fontSize * scale, lineHeight = base.lineHeight * scale)
}

/** "86" 은 진하게, "/100" 은 옅게 (시안). 구슬을 담을 때마다 "86" 이 위로 밀려 오르고 새 숫자가 올라온다 (되돌리면 반대로). */
@Composable
private fun BeadCount(state: HabitDetailState, style: TextStyle, modifier: Modifier = Modifier) {
    val countDescription = pluralStringResource(
        R.plurals.habit_detail_count_description,
        state.beadsInJar,
        state.beadsInJar,
        state.jarSize.beads,
    )
    val total = stringResource(R.string.habit_detail_count_total, state.jarSize.beads)
    Row(
        verticalAlignment = Alignment.Bottom,
        // "86/100" 대신 문장으로 읽고, 구슬을 담을 때마다 바뀐 수를 알린다
        modifier = modifier.clearAndSetSemantics {
            contentDescription = countDescription
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        BitraRollingNumber(
            value = state.beadsInJar,
            style = style,
        )
        Text(
            text = total,
            style = style.copy(fontSize = TotalSize),
            color = TotalInk,
        )
    }
}

@Composable
private fun SheetActions(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        if (state.isDailyLimitReached && !state.isJarFullPending) {
            Text(
                text = pluralStringResource(
                    R.plurals.habit_detail_daily_limit_reached,
                    state.dailyLimit,
                    state.dailyLimit,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        val label = if (state.isJarFullPending) R.string.habit_detail_seal else R.string.habit_detail_drop
        BitraButton(
            text = stringResource(label),
            onClick = {
                onIntent(if (state.isJarFullPending) HabitDetailIntent.SealJar else HabitDetailIntent.DropBead)
            },
            enabled = state.canDropBead || (state.isJarFullPending && !state.isSealing),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(heightDp = 400)
@Composable
internal fun HabitSheetEmptyShelfPreview() {
    HabitTrackerTheme {
        HabitSheet(
            state = HabitDetailState(
                isLoading = false,
                title = "Morning stretch",
                subtitle = "Ten minutes to wake up",
                startDate = LocalDate.of(2026, 12, 2),
                today = LocalDate.of(2026, 12, 10),
                totalBeads = 53,
                todayBeads = 2,
            ),
            onIntent = {},
        )
    }
}

@Preview(heightDp = 400)
@Composable
internal fun HabitSheetPreview() {
    HabitTrackerTheme {
        HabitSheet(
            state = HabitDetailState(
                isLoading = false,
                title = "Read 10 pages",
                startDate = LocalDate.of(2026, 12, 2),
                today = LocalDate.of(2026, 12, 3),
                totalBeads = 186,
                todayBeads = 12,
            ),
            onIntent = {},
        )
    }
}

/** 담은 수가 한 자리·두 자리·세 자리일 때, 이름이 짧거나 아주 길 때 헤더 정렬이 깨지지 않는지 본다 (2026-12-15). */
@Preview(heightDp = 400)
@Composable
internal fun HabitSheetOneDigitPreview() = HeaderCase(title = "운동", totalBeads = 1)

@Preview(heightDp = 400)
@Composable
internal fun HabitSheetTwoDigitsPreview() = HeaderCase(title = "운동해", totalBeads = 86)

@Preview(heightDp = 400)
@Composable
internal fun HabitSheetThreeDigitsLongTitlePreview() =
    HeaderCase(title = "아침에 일어나자마자 가볍게 스트레칭하고 물 한 잔 마시기", totalBeads = 100)

@Composable
private fun HeaderCase(title: String, totalBeads: Int) {
    HabitTrackerTheme {
        HabitSheet(
            state = HabitDetailState(
                isLoading = false,
                title = title,
                startDate = LocalDate.parse("2026-12-02"),
                today = LocalDate.parse("2026-12-15"),
                totalBeads = totalBeads,
                todayBeads = 1,
            ),
            onIntent = {},
        )
    }
}

/** 하단 버튼 바탕 (2026-12-15 시안). */

private const val TITLE_SHORT = 8
private const val TITLE_MEDIUM = 14
private const val TITLE_MEDIUM_SCALE = 0.8f
private const val TITLE_LONG_SCALE = 0.64f
private const val TITLE_MAX_LINES = 2
private val CountSize = 52.sp

/** "/100" 은 앞의 담은 수보다 작게. */
private val TotalSize = 30.sp
private val DividerInk = Color(0xFFEEECE8)
private val SubInk = Color(0xFF94806C)
private val TotalInk = Color(0xFFBBAA96)
