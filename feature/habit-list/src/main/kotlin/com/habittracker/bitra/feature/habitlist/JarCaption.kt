package com.habittracker.bitra.feature.habitlist

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot

internal val BookInk = Color(0xFF3A2E24)
internal val BookInkSoft = Color(0xFF7A6652)
private val DoneToday = Color(0xFF46563A)
private const val SEPARATOR = " · "

/** 병 위의 글줄: 이름 → 담은 수 → 오늘 여부. */
@Composable
internal fun JarCaption(habit: HabitCardUi, done: Boolean) {
    val countDescription = pluralStringResource(
        R.plurals.habit_list_count_description,
        habit.beadsInCurrentJar,
        habit.beadsInCurrentJar,
        habit.jarCapacity,
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = habit.title,
            style = MaterialTheme.typography.labelLarge,
            color = BookInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Row(
            verticalAlignment = Alignment.Bottom,
            // "86" "/100" 을 따로 읽지 않고 한 문장으로
            modifier = Modifier.clearAndSetSemantics { contentDescription = countDescription },
        ) {
            Text(
                text = habit.beadsInCurrentJar.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = BookInk,
            )
            Text(
                text = stringResource(R.string.habit_list_of_jar, habit.jarCapacity),
                style = MaterialTheme.typography.labelSmall,
                color = BookInkSoft,
                modifier = Modifier.padding(start = 2.dp, bottom = 2.dp),
            )
        }
        habit.shared?.let { SharedLine(it) }
        Text(
            text = if (done) {
                stringResource(R.string.habit_list_today_beads, habit.todayBeads)
            } else {
                stringResource(R.string.habit_list_today_none)
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (done) DoneToday else BookInkSoft,
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
}

/** 함께 채우는 병의 몫 "● 41 · ● 35 · with Mina" (시안 31). 이름이 길면 이름만 줄인다. */
@Composable
private fun SharedLine(shared: SharedCardUi, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.labelSmall
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        shared.counts.forEachIndexed { index, member ->
            if (index > 0) Text(text = SEPARATOR, style = style, color = BookInkSoft)
            BeadDot(member.color, size = 7.dp)
            Text(
                text = member.count.toString(),
                style = style,
                color = BookInk,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}
