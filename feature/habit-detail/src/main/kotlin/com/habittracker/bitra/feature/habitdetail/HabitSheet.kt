package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import android.text.format.DateFormat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.habittracker.bitra.core.designsystem.component.BitraRollingNumber
import com.habittracker.bitra.core.designsystem.component.BitraTextSwap
import com.habittracker.bitra.core.designsystem.component.BitraButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import java.time.format.DateTimeFormatter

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
            .padding(start = 24.dp, end = 24.dp, top = 32.dp, bottom = 16.dp),
    ) {
        // 글자를 크게 키워도 버튼이 잘리지 않도록 위쪽(이름·수·선반)만 스크롤하고 버튼은 아래에 고정한다
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            SheetHeader(state = state, onIntent = onIntent)
            SharedCounts(state = state, onIntent = onIntent, modifier = Modifier.padding(top = 14.dp))
            ShelfRow(
                jars = state.shelfJars,
                capacity = state.jarSize.beads,
                beadStyle = state.beadStyle,
                modifier = Modifier.padding(top = 20.dp),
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
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = state.title, style = MaterialTheme.typography.titleLarge)
                state.subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val countDescription = pluralStringResource(
                R.plurals.habit_detail_count_description,
                state.beadsInJar,
                state.beadsInJar,
                state.jarSize.beads,
            )
            // "86" 은 진하게, "/100" 은 옅게 (시안)
            val total = stringResource(R.string.habit_detail_count_total, state.jarSize.beads)
            val quiet = MaterialTheme.colorScheme.onSurfaceVariant
            // 구슬을 담을 때마다 "86" 이 위로 밀려 오르고 새 숫자가 올라온다 (되돌리면 반대로)
            Row(
                verticalAlignment = Alignment.Bottom,
                // "86/100" 대신 문장으로 읽고, 구슬을 담을 때마다 바뀐 수를 알린다
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = countDescription
                    liveRegion = LiveRegionMode.Polite
                },
            ) {
                BitraRollingNumber(value = state.beadsInJar, style = MaterialTheme.typography.displaySmall)
                Text(
                    text = total,
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = TotalSize),
                    color = quiet,
                )
            }
        }
        MetaRow(state = state, onIntent = onIntent, modifier = Modifier.padding(top = 6.dp))
        Box(modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(1.dp).background(RuleColor))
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

@Composable
private fun MetaRow(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        BitraTextSwap(
            text = stringResource(
                R.string.habit_detail_meta,
                sinceLabel(state.startDate, state.today),
                state.todayBeads,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        // 시안: "기록 보기 ›" 는 정보 줄 오른쪽 글자 링크 (예전에는 담기 버튼 옆 보조 버튼이었다)
        Text(
            text = stringResource(R.string.habit_detail_open_board),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clickable(role = Role.Button) { onIntent(HabitDetailIntent.OpenYearBoard) }
                .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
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

/** 시작한 날: 오늘이면 "today", 아니면 기기 언어의 짧은 월·일 (영어 "Dec 2", 한국어 "12월 2일"). */
@Composable
private fun sinceLabel(startDate: LocalDate?, today: LocalDate?): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, MONTH_DAY_SKELETON), locale)
    }
    return when (startDate) {
        null -> ""
        today -> stringResource(R.string.habit_detail_since_today)
        else -> startDate.format(format)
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

private val RuleColor = Color(0xFFE6DCCB)

/** "/100" 은 앞의 담은 수(44sp)보다 작게 (2026-12-10). */
private val TotalSize = 28.sp
private const val MONTH_DAY_SKELETON = "MMMd"
