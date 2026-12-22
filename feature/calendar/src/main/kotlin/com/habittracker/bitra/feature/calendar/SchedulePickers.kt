package com.habittracker.bitra.feature.calendar

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BeadDot
import com.habittracker.bitra.core.designsystem.component.BitraChip
import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.model.BeadColor
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder

/** 일정의 종류 고르기: 달력에 붙을 조각 그대로 보여 준다. 넘치면 옆으로 넘긴다. */
@Composable
internal fun KindPicker(selected: ScheduleKind, onChoose: (ScheduleKind) -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        ScheduleKind.entries.forEach { kind ->
            KindTile(kind = kind, selected = kind == selected, onClick = { onChoose(kind) })
        }
    }
}

@Composable
private fun KindTile(kind: ScheduleKind, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(TileShape)
            .background(if (selected) TileFill else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .width(TILE_WIDTH)
            .padding(vertical = 8.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(PIECE_SIZE)) {
            val piece = CalendarPiece.of(kind)
            if (piece == null) {
                BeadDot(color = BeadColor.WOOD, size = 16.dp)
            } else {
                Image(
                    painter = painterResource(piece.image),
                    contentDescription = null,
                    modifier = Modifier.size(PIECE_SIZE),
                )
            }
        }
        Text(
            text = stringResource(kind.label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** 알림: 안 함 · 당일 · 하루 전. 시각은 오전 9시로 정해져 있다. */
@Composable
internal fun ReminderPicker(
    selected: ScheduleReminder,
    onChoose: (ScheduleReminder) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(text = stringResource(R.string.calendar_form_reminder), style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
            ScheduleReminder.entries.forEach { reminder ->
                BitraChip(
                    text = stringResource(reminder.label),
                    selected = reminder == selected,
                    onClick = { onChoose(reminder) },
                    modifier = Modifier.weight(1f),
                    horizontalPadding = 0.dp,
                )
            }
        }
    }
}

@get:StringRes
private val ScheduleKind.label: Int
    get() = when (this) {
        ScheduleKind.EVENT -> R.string.calendar_kind_event
        ScheduleKind.BIRTHDAY -> R.string.calendar_kind_birthday
        ScheduleKind.WEDDING -> R.string.calendar_kind_wedding
        ScheduleKind.BABY -> R.string.calendar_kind_baby
        ScheduleKind.DOG -> R.string.calendar_kind_dog
        ScheduleKind.CAT -> R.string.calendar_kind_cat
        ScheduleKind.SPECIAL -> R.string.calendar_kind_special
    }

/** 이름 칸에 흐리게 보이는 예시. */
@get:StringRes
internal val ScheduleKind.hint: Int
    get() = when (this) {
        ScheduleKind.EVENT -> R.string.calendar_form_hint
        ScheduleKind.BIRTHDAY -> R.string.calendar_hint_birthday
        ScheduleKind.WEDDING -> R.string.calendar_hint_wedding
        ScheduleKind.BABY -> R.string.calendar_hint_baby
        ScheduleKind.DOG, ScheduleKind.CAT -> R.string.calendar_hint_pet
        ScheduleKind.SPECIAL -> R.string.calendar_hint_special
    }

@get:StringRes
private val ScheduleReminder.label: Int
    get() = when (this) {
        ScheduleReminder.NONE -> R.string.calendar_reminder_none
        ScheduleReminder.SAME_DAY -> R.string.calendar_reminder_same_day
        ScheduleReminder.DAY_BEFORE -> R.string.calendar_reminder_day_before
    }

private val TileShape = RoundedCornerShape(14.dp)
private val TileFill = Color(0xFFF1E9DD)
private val TILE_WIDTH = 68.dp
private val PIECE_SIZE = 40.dp
