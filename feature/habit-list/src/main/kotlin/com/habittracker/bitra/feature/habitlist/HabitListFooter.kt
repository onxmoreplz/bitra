package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton

/**
 * 선반 아래 끝맺음 (2026-12-14 시안): 오늘의 습관 진행 알약과 "새 습관/병 추가하기" 버튼.
 * 예전 선반 끝의 간유리 빈 병(새 병 자리)을 대신한다. 병이 없으면 진행 알약은 보이지 않는다.
 */
@Composable
internal fun HabitListFooter(
    state: HabitListState,
    onIntent: (HabitListIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth().padding(top = 28.dp),
    ) {
        if (state.habits.isNotEmpty()) {
            TodayProgressPill(
                done = state.habitsDoneToday,
                total = state.habits.size,
                hasNext = state.nextHabitToFill != null,
                onNext = { onIntent(HabitListIntent.OpenNextHabit) },
            )
        }
        BitraButton(
            text = stringResource(R.string.habit_list_create),
            onClick = { onIntent(HabitListIntent.CreateHabit) },
            containerColor = AddButtonBrown,
            contentColor = Color.White,
            modifier = Modifier.padding(top = 20.dp).width(ADD_BUTTON_WIDTH),
        )
    }
}

/** "오늘의 습관 3 / 8 완료 · 다음 구슬 채우기". 모두 담았으면 앞부분만 보인다. */
@Composable
private fun TodayProgressPill(
    done: Int,
    total: Int,
    hasNext: Boolean,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.labelLarge
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .shadow(2.dp, CircleShape)
            .background(PillFill, CircleShape)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        Text(
            text = stringResource(R.string.habit_list_today_progress, done, total),
            style = style,
            color = BookInk,
        )
        if (hasNext) {
            Text(text = SEPARATOR, style = style, color = BookInkSoft)
            Text(
                text = stringResource(R.string.habit_list_fill_next),
                style = style,
                color = BookInkSoft,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onNext)
                    .padding(vertical = 2.dp),
            )
        }
    }
}

private const val SEPARATOR = "  ·  "
private val ADD_BUTTON_WIDTH = 280.dp
private val AddButtonBrown = Color(0xFF9C6E52)
