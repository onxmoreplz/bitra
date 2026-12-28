package com.habittracker.bitra.feature.calendar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.BeadColor

/** 켜고 끄는 한 줄 (2026-12-27): 네모 체크 대신 빈 고리에 병 속 나무 구슬이 담긴다. */
@Composable
internal fun BeadCheck(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filled by animateFloatAsState(if (checked) 1f else 0f, label = "bead")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .toggleable(
                value = checked,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .heightIn(min = 52.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(RING).border(1.dp, RingInk.now, CircleShape),
        ) {
            BeadDot(color = BeadColor.WOOD, size = RING, modifier = Modifier.alpha(filled))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.textDp),
            color = if (checked) MaterialTheme.colorScheme.onBackground else LabelInk.now,
        )
    }
}

private val RING = 22.dp
private val RingInk = DayNight(Color(0xFFBFB1A1), Color(0xFF9B9186))
