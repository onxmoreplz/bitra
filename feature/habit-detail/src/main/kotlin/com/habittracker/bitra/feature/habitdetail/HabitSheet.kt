package com.habittracker.bitra.feature.habitdetail

import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.platform.LocalConfiguration
import android.text.format.DateFormat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.habittracker.bitra.core.designsystem.component.BitraTextLink
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.HabitTrackerTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
internal fun HabitSheet(
    state: HabitDetailState,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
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
            SheetHeader(state = state)
            ShelfRow(
                jars = state.shelfJars,
                capacity = state.jarSize.beads,
                beadStyle = state.beadStyle,
                modifier = Modifier.padding(top = 20.dp),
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
            Text(
                text = buildAnnotatedString {
                    append(state.beadsInJar.toString())
                    withStyle(SpanStyle(color = quiet)) { append(total) }
                },
                style = MaterialTheme.typography.displaySmall,
                // "86/100" 대신 문장으로 읽고, 구슬을 담을 때마다 바뀐 수를 알린다
                modifier = Modifier.semantics {
                    contentDescription = countDescription
                    liveRegion = LiveRegionMode.Polite
                },
            )
        }
        Text(
            text = stringResource(
                R.string.habit_detail_meta,
                sinceLabel(state.startDate, state.today),
                state.todayBeads,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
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
        if (state.showUndo) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(text = stringResource(R.string.habit_detail_dropped), style = MaterialTheme.typography.bodyMedium)
                BitraTextLink(
                    text = stringResource(R.string.habit_detail_undo),
                    onClick = { onIntent(HabitDetailIntent.UndoLastBead) },
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
        if (state.isDailyLimitReached && !state.isJarFullPending) {
            Text(
                text = (state.dailyLimit ?: 0).let {
                    pluralStringResource(R.plurals.habit_detail_daily_limit_reached, it, it)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        if (!state.isJarFullPending) {
            BitraSecondaryButton(
                text = stringResource(R.string.habit_detail_open_board),
                onClick = { onIntent(HabitDetailIntent.OpenYearBoard) },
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

private const val MONTH_DAY_SKELETON = "MMMd"
