package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraMenu
import com.habittracker.bitra.core.designsystem.component.BitraMenuItem
import com.habittracker.bitra.core.designsystem.component.BitraRoundButton

/**
 * 연·월 보기 맨 위 줄 (2026-12-11): 왼쪽 뒤로 가기, 가운데 "연 | 월" 전환, 오른쪽 ⋯ (기록 요약).
 * 전환을 두 페이지에서 같은 자리에 두어, 월 보기로 가도 전환이 사라지지 않고 누를 때 위치가 바뀌지 않는다.
 */
@Composable
internal fun BoardTopBar(
    monthly: Boolean,
    onIntent: (HabitDetailIntent) -> Unit,
    onShowStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TOP_BAR_HEIGHT)
            .padding(horizontal = 4.dp),
    ) {
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.habit_detail_back_description),
            onClick = { onIntent(HabitDetailIntent.CloseYearBoard) },
            modifier = Modifier.align(Alignment.CenterStart),
        )
        BoardViewToggle(
            monthly = monthly,
            onChoose = { onIntent(HabitDetailIntent.ChooseBoardView(it)) },
            modifier = Modifier.align(Alignment.Center),
        )
        Box(modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)) {
            BitraRoundButton(
                symbol = stringResource(R.string.habit_detail_menu_symbol),
                contentDescription = stringResource(R.string.habit_detail_menu_description),
                onClick = { menuOpen = true },
                contentAlignment = Alignment.CenterEnd,
            )
            BitraMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                BitraMenuItem(
                    text = stringResource(R.string.habit_detail_menu_stats),
                    onClick = {
                        menuOpen = false
                        onShowStats()
                    },
                )
            }
        }
    }
}

/** "연 | 월" 전환: Material 3 의 단일 선택 세그먼트 버튼. 고른 쪽이 채워진다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BoardViewToggle(
    monthly: Boolean,
    onChoose: (monthly: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = listOf(
        false to R.string.habit_detail_board_view_year,
        true to R.string.habit_detail_board_view_month,
    )
    val colors = SegmentedButtonDefaults.colors(
        activeContainerColor = MaterialTheme.colorScheme.primary,
        activeContentColor = MaterialTheme.colorScheme.onPrimary,
        activeBorderColor = MaterialTheme.colorScheme.primary,
        inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
    )
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = monthly == value,
                onClick = { onChoose(value) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                colors = colors,
                icon = {},
                label = { Text(text = stringResource(label), style = MaterialTheme.typography.labelLarge) },
            )
        }
    }
}

private val TOP_BAR_HEIGHT = 56.dp
