package com.habittracker.bitra.feature.habitcreate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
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
                RadioRow(
                    label = stringResource(
                        if (size == JarSize.SMALL) R.string.habit_create_jar_small else R.string.habit_create_jar_large,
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
private fun RadioRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
internal fun DailyLimitSelector(
    selected: Int?,
    onSelect: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = 24.dp)) {
        Text(
            text = stringResource(R.string.habit_create_daily_limit),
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
                FilterChip(
                    selected = selected == limit,
                    onClick = { onSelect(limit) },
                    label = {
                        Text(
                            text = limit?.toString() ?: stringResource(R.string.habit_create_daily_limit_none),
                        )
                    },
                )
            }
        }
    }
}
