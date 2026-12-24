package com.habittracker.bitra.feature.calendar

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder

/**
 * 달력에 붙일 아이콘 고르기 (2026-12-23): 붙을 도자기 조각을 글자 없이 일곱 칸 세 줄로 늘어놓는다.
 * 고른 것의 이름은 위 글줄 끝에만 보인다. 고른 것을 다시 누르면 뗀다.
 */
@Composable
internal fun IconPicker(
    selected: ScheduleKind,
    unlocked: Boolean,
    onChoose: (ScheduleKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = LINE_HEIGHT)) {
            LineLabel(text = stringResource(R.string.calendar_form_icon), modifier = Modifier.weight(1f))
            Text(
                text = when {
                    selected.hasIcon -> stringResource(selected.label)
                    unlocked -> stringResource(R.string.calendar_form_icon_none)
                    else -> stringResource(R.string.calendar_form_icon_locked)
                },
                style = MaterialTheme.typography.titleMedium.copy(fontSize = ChoiceSize),
                color = if (selected.hasIcon) ClayInk else FaintInk,
            )
        }
        CalendarPiece.kinds.entries.chunked(ICONS_PER_ROW).forEach { row ->
            Row(modifier = Modifier.selectableGroup()) {
                row.forEach { (kind, piece) ->
                    IconPiece(
                        kind = kind,
                        piece = piece,
                        selected = kind == selected,
                        onClick = { onChoose(if (kind == selected) ScheduleKind.EVENT else kind) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** 조각 하나. 고르면 백유 접시 위에 놓이고 조금 커진다. */
@Composable
private fun IconPiece(
    kind: ScheduleKind,
    piece: CalendarPiece,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lift by animateFloatAsState(if (selected) 1f else 0f, label = "iconLift")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .selectable(
                selected = selected,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .drawBehind { drawCircle(DishFill, radius = size.minDimension * DISH_SHARE, alpha = lift) },
    ) {
        Image(
            painter = painterResource(piece.image),
            contentDescription = stringResource(kind.label),
            modifier = Modifier.size(PIECE_SIZE).graphicsLayer {
                val scale = 1f + lift * LIFTED
                scaleX = scale
                scaleY = scale
            },
        )
    }
}

/** 고를 수 있는 말 하나. */
@Immutable
internal class Choice(val text: String, val selected: Boolean, val onChoose: () -> Unit)

@Immutable
internal class Choices(val items: List<Choice>) {
    constructor(vararg items: Choice) : this(items.toList())
}

/**
 * 시간·반복·알림 한 줄: 왼쪽에 이름, 오른쪽에 고를 말들. 스위치나 칩 대신 고른 말만 짙어지고 그 아래에 흙 구슬이 찍힌다.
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
            color = if (choice.selected) MaterialTheme.colorScheme.onBackground else FaintInk,
        )
        if (choice.selected) Box(modifier = Modifier.offset(y = DotDrop).size(4.dp).background(ClayInk, CircleShape))
    }
}

@Composable
private fun LineLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = ChoiceSize),
        color = LabelInk,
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

private const val ICONS_PER_ROW = 7
private const val DISH_SHARE = 0.48f
private const val LIFTED = 0.1f
private val PIECE_SIZE = 38.dp
private val LINE_HEIGHT = 52.dp
private val WORD_GAP = 20.dp
private val DotDrop = 14.dp
private val ChoiceSize = 15.textDp

/** 달력 판과 같은 백유 색. */
private val DishFill = Color(0xFFF1EBE0)

/** 붉은 흙: 달력의 고리·구슬·막대와 같은 색. */
internal val ClayInk = Color(0xFFA9553A)
internal val LabelInk = Color(0xFF6A6058)
internal val FaintInk = Color(0xFF9A9087)
