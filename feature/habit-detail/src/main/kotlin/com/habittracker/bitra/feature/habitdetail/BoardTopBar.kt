package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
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

/** 한 해 보기 맨 위 줄: 왼쪽 뒤로 가기, 가운데 제목, 오른쪽 ⋯ (기록 요약). */
@Composable
internal fun BoardTopBar(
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
        Text(
            text = stringResource(R.string.habit_detail_board_title),
            style = MaterialTheme.typography.titleMedium,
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

private val TOP_BAR_HEIGHT = 56.dp
