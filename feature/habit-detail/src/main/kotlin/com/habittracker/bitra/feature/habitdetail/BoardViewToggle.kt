package com.habittracker.bitra.feature.habitdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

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

private val TOGGLE_CORNER = 12.dp
private val TOGGLE_PADDING = 3.dp
private val TOGGLE_HEIGHT = 32.dp
private val TOGGLE_OPTION_PADDING = 10.dp
