package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.jarscene.beadName
import com.habittracker.bitra.core.jarscene.dayName
import com.habittracker.bitra.core.model.EventBead

/**
 * 날짜 아래 안내: 이름을 부르고, 오늘의 습관이 어디까지 왔는지 실에 꿴 구슬로 보여 준다 (2027-01-02, 글줄 "3개 중 1개를 했어요"를 바꿈).
 * 로그인하지 않았거나 계정에 이름이 없으면 이름 줄이 없다. 기념일에는 그날의 구슬을 받을 때까지 이름 대신 오늘을 알린다. 누르지 않는다.
 */
@Composable
internal fun TodayMessage(state: HabitListState, light: RoomLight, modifier: Modifier = Modifier) {
    val total = state.habitsToDoToday
    // 담을 수 있는 습관이 없으면(모두 잠김) 알려 줄 것이 없다
    if (total == 0) return
    val done = state.habitsDoneToday
    // 구슬 줄은 눈으로 보는 것이라, 화면 읽기에는 전의 글줄을 그대로 읽어 준다
    val sentence = when (done) {
        0 -> pluralStringResource(R.plurals.habit_list_today_waiting, total, total)
        total -> stringResource(R.string.habit_list_today_all_done)
        else -> stringResource(R.string.habit_list_today_some_done, total, done)
    }
    val event = state.todayEvent.takeUnless { state.todayEventEarned }
    Column(modifier = modifier.padding(start = 24.dp, end = 24.dp, bottom = 4.dp)) {
        if (event != null) {
            EventMessage(event, light)
        } else {
            state.userName?.let {
                Text(
                    text = stringResource(R.string.habit_list_today_greeting, it),
                    style = MaterialTheme.typography.bodyMedium,
                    color = light.look.inkSoft ?: MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        TodayBeadString(
            done = done,
            total = total,
            light = light,
            description = sentence,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/** 기념일에는 그날의 구슬을 받을 때까지, 무슨 날인지와 어떻게 받는지를 또렷하게 알린다 (2026-12-31). */
@Composable
private fun EventMessage(event: EventBead, light: RoomLight, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.habit_list_event_today, stringResource(event.dayName)),
            style = MaterialTheme.typography.titleMedium,
            color = light.look.ink ?: BookInk,
        )
        Text(
            text = stringResource(R.string.habit_list_event_reward, stringResource(event.beadName)),
            style = MaterialTheme.typography.bodyMedium,
            color = light.look.ink ?: BookInk,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
