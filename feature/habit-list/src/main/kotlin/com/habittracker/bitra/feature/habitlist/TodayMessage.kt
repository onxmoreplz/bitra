package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.jarscene.dayName

/**
 * 날짜 아래 안내: 첫 줄에 이름을 부르고, 다음 줄에 오늘의 습관이 어디까지 왔는지 알려 준다 (2026-12-24).
 * 로그인하지 않았거나 계정에 이름이 없으면 이름 줄 없이 같은 말만 한다. 누르지 않는다.
 */
@Composable
internal fun TodayMessage(state: HabitListState, light: RoomLight, modifier: Modifier = Modifier) {
    val event = state.todayEvent
    val total = state.habitsToDoToday
    // 담을 수 있는 습관이 없으면(모두 잠김) 알려 줄 것이 없다
    if (total == 0) return
    val done = state.habitsDoneToday
    val message = when {
        // 기념일에는 그날의 구슬을 받을 때까지 오늘이 무슨 날인지 알린다 (2026-12-29)
        event != null -> stringResource(R.string.habit_list_event_today, stringResource(event.dayName))
        done == 0 -> pluralStringResource(R.plurals.habit_list_today_waiting, total, total)
        done == total -> stringResource(R.string.habit_list_today_all_done)
        else -> stringResource(R.string.habit_list_today_some_done, total, done)
    }
    Text(
        text = state.userName?.takeIf { event == null }
            ?.let { stringResource(R.string.habit_list_today_named, it, message) }
            ?: message,
        style = MaterialTheme.typography.bodyMedium,
        color = light.look.inkSoft ?: MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(start = 24.dp, end = 24.dp, bottom = 4.dp),
    )
}
