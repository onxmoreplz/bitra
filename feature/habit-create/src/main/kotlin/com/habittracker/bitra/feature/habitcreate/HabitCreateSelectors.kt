package com.habittracker.bitra.feature.habitcreate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraChip
import com.habittracker.bitra.core.designsystem.component.BitraRadioRow
import com.habittracker.bitra.core.model.JarSize

@Composable
internal fun JarSizeSelector(
    selected: JarSize,
    onSelect: (JarSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = 24.dp)) {
        Text(
            text = stringResource(R.string.habit_create_jar_size),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(modifier = Modifier.selectableGroup()) {
            JarSize.entries.forEach { size ->
                BitraRadioRow(
                    label = stringResource(
                        when (size) {
                            JarSize.TINY -> R.string.habit_create_jar_tiny
                            JarSize.SMALL -> R.string.habit_create_jar_small
                            JarSize.LARGE -> R.string.habit_create_jar_large
                        },
                        size.beads,
                    ),
                    selected = selected == size,
                    onClick = { onSelect(size) },
                )
            }
        }
    }
}

@Composable
internal fun DailyLimitSelector(
    selected: Int?,
    perPerson: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = 24.dp)) {
        Text(
            // 함께 채우는 병은 한도를 사람마다 따로 센다
            text = stringResource(
                if (perPerson) R.string.habit_create_daily_limit_per_person else R.string.habit_create_daily_limit,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .padding(top = 8.dp)
                .selectableGroup(),
        ) {
            HabitCreateState.DAILY_LIMIT_OPTIONS.forEach { limit ->
                BitraChip(
                    text = limit.toString(),
                    selected = selected == limit,
                    onClick = { onSelect(limit) },
                )
            }
        }
    }
}
