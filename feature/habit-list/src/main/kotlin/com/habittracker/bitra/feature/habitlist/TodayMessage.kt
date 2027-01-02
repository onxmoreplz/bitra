package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text

/**
 * 날짜 아래 안내 (2027-01-02 사용자 시안): 이름, "오늘 목표 15개 중 8개 채웠어요", 그 아래 황동 막대에 꿴 구슬.
 * 로그인하지 않았거나 계정에 이름이 없으면 이름 줄이 없다. 누르지 않는다. 기념일의 안내는 선반의 그릇 위에 있다.
 */
@Composable
internal fun TodayMessage(state: HabitListState, light: RoomLight, modifier: Modifier = Modifier) {
    val total = state.habitsToDoToday
    // 담을 수 있는 습관이 없으면(모두 잠김) 알려 줄 것이 없다
    if (total == 0) return
    val done = state.habitsDoneToday
    val ink = light.look.inkSoft ?: MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier = modifier.padding(start = 24.dp, end = 24.dp, bottom = 4.dp)) {
        state.userName?.let {
            Text(
                text = stringResource(R.string.habit_list_today_greeting, it),
                style = MaterialTheme.typography.bodyMedium,
                color = ink,
            )
        }
        Text(
            text = stringResource(R.string.habit_list_today_progress, total, done),
            style = MaterialTheme.typography.bodyMedium,
            color = ink,
        )
        TodayBeadString(done = done, total = total, light = light, modifier = Modifier.padding(top = 4.dp))
    }
}
