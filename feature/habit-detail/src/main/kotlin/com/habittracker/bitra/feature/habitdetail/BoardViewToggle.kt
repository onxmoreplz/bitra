package com.habittracker.bitra.feature.habitdetail

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/** 한 해 보기 위쪽 줄 오른쪽의 "연 / 월" 전환. 고른 쪽이 원목색 알약으로 채워진다. */
@Composable
internal fun BoardViewToggle(
    monthly: Boolean,
    onChoose: (monthly: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(TOGGLE_CORNER))
            .padding(TOGGLE_PADDING),
    ) {
        ToggleOption(
            label = stringResource(R.string.habit_detail_board_view_year),
            selected = !monthly,
            onClick = { onChoose(false) },
        )
        ToggleOption(
            label = stringResource(R.string.habit_detail_board_view_month),
            selected = monthly,
            onClick = { onChoose(true) },
        )
    }
}

@Composable
private fun ToggleOption(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(TOGGLE_HEIGHT)
            .background(
                if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                RoundedCornerShape(TOGGLE_CORNER),
            )
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = TOGGLE_OPTION_PADDING),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 달 단위 보기의 위쪽 줄 가운데: 이전 달, "Dec" / "12월" 같은 짧은 달 이름과 그 아래 작은 연도, 다음 달. 시작한 달과 이번 달 밖으로는 넘기지 못한다. */
@Composable
internal fun MonthSwitcher(
    state: HabitDetailState,
    year: Int,
    month: Int,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, MONTH_PATTERN_SKELETON), locale)
    }
    val yearFormatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, YEAR_PATTERN_SKELETON), locale)
    }
    val current = YearMonth.of(year, month)
    val first = state.firstBoardMonth ?: current
    val last = state.today?.let(YearMonth::from) ?: current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.habit_detail_board_previous_month),
            onClick = { onIntent(HabitDetailIntent.ShowPreviousMonth) },
            enabled = current.isAfter(first),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
            Text(text = formatter.format(current), style = MaterialTheme.typography.titleLarge)
            Text(
                text = yearFormatter.format(current),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.habit_detail_board_next_month),
            onClick = { onIntent(HabitDetailIntent.ShowNextMonth) },
            enabled = current.isBefore(last),
        )
    }
}

/** 한 해 보기 위쪽의 이전 해 / 해 이름 / 다음 해. */
@Composable
internal fun YearSwitcher(
    state: HabitDetailState,
    year: Int,
    onIntent: (HabitDetailIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.habit_detail_board_previous),
            onClick = { onIntent(HabitDetailIntent.ShowPreviousYear) },
            enabled = year > (state.firstBoardYear ?: year),
        )
        Text(
            text = stringResource(R.string.habit_detail_board_year, year),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.habit_detail_board_next),
            onClick = { onIntent(HabitDetailIntent.ShowNextYear) },
            enabled = year < (state.today?.year ?: year),
        )
    }
}

private const val MONTH_PATTERN_SKELETON = "MMM"
private const val YEAR_PATTERN_SKELETON = "y"
private val TOGGLE_CORNER = 12.dp
private val TOGGLE_PADDING = 3.dp
private val TOGGLE_HEIGHT = 32.dp
private val TOGGLE_OPTION_PADDING = 10.dp
