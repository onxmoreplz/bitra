package com.habittracker.bitra.feature.calendar

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder

/** 고를 수 있는 말 하나. */
@Immutable
internal class Choice(val text: String, val selected: Boolean, val onChoose: () -> Unit)

@Immutable
internal class Choices(val items: List<Choice>) {
    constructor(vararg items: Choice) : this(items.toList())
}

/**
 * 알림 한 줄: 왼쪽에 이름, 오른쪽에 고를 말들. 스위치나 칩 대신 고른 말만 짙어지고 그 아래에 흙 구슬이 찍힌다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChoiceLine(label: String, choices: Choices, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().heightIn(min = LINE_HEIGHT),
    ) {
        LineLabel(text = label)
        FlowRow(horizontalArrangement = Arrangement.End, modifier = Modifier.weight(1f).selectableGroup()) {
            choices.items.forEach { ChoiceWord(it) }
        }
    }
}

@Composable
private fun ChoiceWord(choice: Choice) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .heightIn(min = LINE_HEIGHT)
            .selectable(
                selected = choice.selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = choice.onChoose,
            )
            // 마지막 말의 끝이 다른 줄의 끝과 나란하도록 왼쪽에만 여백을 둔다
            .padding(start = WORD_GAP),
    ) {
        Text(
            text = choice.text,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = ChoiceSize),
            color = if (choice.selected) MaterialTheme.colorScheme.onBackground else FaintInk.now,
        )
        if (choice.selected) {
            Box(modifier = Modifier.offset(y = DotDrop).size(4.dp).background(ClayInk.now, CircleShape))
        }
    }
}

@Composable
private fun LineLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = ChoiceSize),
        color = LabelInk.now,
        modifier = modifier,
    )
}

/** 아이콘 이름. 이름을 비워 두고 저장하면 일정 이름이 된다. */
@get:StringRes
internal val ScheduleKind.label: Int
    get() = KindLabels.getValue(this)

internal val KindLabels: Map<ScheduleKind, Int> = mapOf(
    ScheduleKind.EVENT to R.string.calendar_kind_event,
    ScheduleKind.BIRTHDAY to R.string.calendar_kind_birthday,
    ScheduleKind.WEDDING to R.string.calendar_kind_wedding,
    ScheduleKind.BABY to R.string.calendar_kind_baby,
    ScheduleKind.DOG to R.string.calendar_kind_dog,
    ScheduleKind.CAT to R.string.calendar_kind_cat,
    ScheduleKind.SPECIAL to R.string.calendar_kind_special,
    ScheduleKind.DATE to R.string.calendar_kind_date,
    ScheduleKind.GIFT to R.string.calendar_kind_gift,
    ScheduleKind.FLOWER to R.string.calendar_kind_flower,
    ScheduleKind.LUNCH to R.string.calendar_kind_lunch,
    ScheduleKind.DINNER to R.string.calendar_kind_dinner,
    ScheduleKind.COFFEE to R.string.calendar_kind_coffee,
    ScheduleKind.DRINK to R.string.calendar_kind_drink,
    ScheduleKind.HOSPITAL to R.string.calendar_kind_hospital,
    ScheduleKind.TRIP to R.string.calendar_kind_trip,
    ScheduleKind.WORKOUT to R.string.calendar_kind_workout,
    ScheduleKind.STUDY to R.string.calendar_kind_study,
    ScheduleKind.MOVIE to R.string.calendar_kind_movie,
    ScheduleKind.HAIR to R.string.calendar_kind_hair,
    ScheduleKind.PAYDAY to R.string.calendar_kind_payday,
    ScheduleKind.HOME to R.string.calendar_kind_home,
)

@get:StringRes
internal val ScheduleReminder.label: Int
    get() = when (this) {
        ScheduleReminder.NONE -> R.string.calendar_reminder_none
        ScheduleReminder.SAME_DAY -> R.string.calendar_reminder_same_day
        ScheduleReminder.DAY_BEFORE -> R.string.calendar_reminder_day_before
    }

private val LINE_HEIGHT = 52.dp
private val WORD_GAP = 20.dp
private val DotDrop = 14.dp
private val ChoiceSize = 15.textDp

/** 아이콘 자리의 옅은 바탕과 둥근 모서리. */
internal val DishFill = DayNight(Color(0xFFF1EBE0), NightTones.Dish)
internal val TILE_CORNER = 14.dp

/** 붉은 흙: 달력의 고리·구슬·막대와 같은 색. */
internal val ClayInk = DayNight(Color(0xFFA9553A), NightTones.Clay)
internal val LabelInk = DayNight(Color(0xFF6A6058), NightTones.Soft)
internal val FaintInk = DayNight(Color(0xFF9A9087), NightTones.Faint)
