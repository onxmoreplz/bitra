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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import java.time.LocalDate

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
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f).padding(top = TitleTopPadding)) {
                Text(text = state.title, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = stringResource(R.string.habit_detail_pace, state.dailyLimit, state.streakDays),
                    style = MaterialTheme.typography.bodyLarge,
                    color = SubInk,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                BeadCount(state = state)
                // 시안: "기록 보기 ›" 는 담은 수 바로 아래 오른쪽 글자 링크
                Text(
                    text = stringResource(R.string.habit_detail_open_board),
                    style = MaterialTheme.typography.labelLarge,
                    color = SubInk,
                    modifier = Modifier
                        .clickable(role = Role.Button) { onIntent(HabitDetailIntent.OpenYearBoard) }
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                )
            }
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

/** "86" 은 진하게, "/100" 은 옅게 (시안). 구슬을 담을 때마다 "86" 이 위로 밀려 오르고 새 숫자가 올라온다 (되돌리면 반대로). */
@Composable
private fun BeadCount(state: HabitDetailState) {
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
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = countDescription
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        BitraRollingNumber(
            value = state.beadsInJar,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = CountSize, lineHeight = CountSize),
        )
        Text(
            text = total,
            style = MaterialTheme.typography.headlineMedium.copy(fontSize = TotalSize, lineHeight = CountSize),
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
            containerColor = BeadWoodLight,
            contentColor = OnBeadWoodLight,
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

/** 하단 버튼 바탕 (2026-12-15 시안). */
private val BeadWoodLight = Color(0xFFC2B4A1)
private val OnBeadWoodLight = Color(0xFF4A3828)

/** 이름 줄이 큰 숫자 가운데쯤에 오도록 내리는 양. */
private val TitleTopPadding = 8.dp

private val CountSize = 52.sp

/** "/100" 은 앞의 담은 수보다 작게. */
private val TotalSize = 30.sp
private val DividerInk = Color(0xFFEEECE8)
private val SubInk = Color(0xFF94806C)
private val TotalInk = Color(0xFFBBAA96)
