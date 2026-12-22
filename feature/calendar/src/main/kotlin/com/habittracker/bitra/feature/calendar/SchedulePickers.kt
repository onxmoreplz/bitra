package com.habittracker.bitra.feature.calendar

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraChip
import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder

/** 달력에 붙일 아이콘 고르기: 붙을 도자기 조각 그대로 한 줄에 보여 준다. */
@Composable
internal fun IconPicker(selected: ScheduleKind, onChoose: (ScheduleKind) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        CalendarPiece.kinds.forEach { (kind, piece) ->
            IconTile(
                kind = kind,
                piece = piece,
                selected = kind == selected,
                onClick = { onChoose(kind) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun IconTile(
    kind: ScheduleKind,
    piece: CalendarPiece,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(TileShape)
            .background(if (selected) TileFill else Color.Transparent)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Image(painter = painterResource(piece.image), contentDescription = null, modifier = Modifier.size(PIECE_SIZE))
        Text(
            text = stringResource(kind.label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
    Column(modifier = modifier.fillMaxWidth().padding(top = 14.dp)) {
        Text(text = stringResource(R.string.calendar_form_reminder), style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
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
private val PIECE_SIZE = 40.dp
