package com.habittracker.bitra.feature.calendar

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder

/**
 * 일정을 적고 고치는 창 (2026-12-24). 많이 쓰는 달력 앱들과 같은 차례로 놓는다: 무엇을(이름과 아이콘) → 언제(시작과 종료) → 반복·알림.
 * 그날 이미 적은 일정은 달력 아래에 보이므로 여기에는 지금 적는 하나만 둔다. 아이콘은 이름 앞 접시를 눌러 따로 고른다 ([IconSheet]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScheduleSheet(
    state: CalendarState,
    form: ScheduleForm,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var choosingIcon by rememberSaveable { mutableStateOf(false) }
    BitraSheet(onDismissRequest = { onIntent(ScheduleFormIntent.Close) }, modifier = modifier) {
        ScheduleSheetContent(
            state = state,
            form = form,
            onIntent = onIntent,
            onOpenIcons = { choosingIcon = true },
        )
    }
    if (choosingIcon) {
        IconSheet(
            selected = form.kind,
            unlocked = state.iconsUnlocked,
            onChoose = { onIntent(ScheduleFormIntent.ChooseKind(it)) },
            onDismiss = { choosingIcon = false },
        )
    }
}

/** 저장 버튼은 늘 아래에 붙어 있고, 넘치는 내용은 그 위에서 스크롤한다. */
@Composable
internal fun ScheduleSheetContent(
    state: CalendarState,
    form: ScheduleForm,
    onIntent: (CalendarIntent) -> Unit,
    onOpenIcons: () -> Unit,
    modifier: Modifier = Modifier,
    /** 처음부터 펼쳐 둘 고르기 (미리 보기용). */
    initiallyOpen: WhenPart? = null,
) {
    Column(modifier = modifier.fillMaxWidth().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SIDE),
        ) {
            TitleRow(form = form, onIntent = onIntent, onOpenIcons = onOpenIcons)
            SheetLine()
            WhenSection(
                form = form,
                today = state.today,
                onIntent = onIntent,
                initiallyOpen = initiallyOpen,
            )
            SheetLine()
            MoreChoices(form = form, onIntent = onIntent)
        }
        FormButtons(form = form, onIntent = onIntent)
    }
}

/** 아이콘 접시와 이름. 이름은 상자 없이 큰 마루부리로 바로 쓴다. 비워 두면 고른 아이콘의 이름이 된다. */
@Composable
private fun TitleRow(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit, onOpenIcons: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
    ) {
        IconDish(kind = form.kind, onClick = onOpenIcons)
        TitleField(form = form, onIntent = onIntent, modifier = Modifier.weight(1f))
    }
}

/** 붙일 도자기 조각이 놓이는 옅은 동그라미. 비어 있으면 옅은 + 가 보인다. */
@Composable
private fun IconDish(kind: ScheduleKind, onClick: () -> Unit) {
    val description = if (kind.hasIcon) {
        stringResource(R.string.calendar_form_icon_change, stringResource(kind.label))
    } else {
        stringResource(R.string.calendar_form_icon_add)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(DISH_SIZE)
            .background(DishFill, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description },
    ) {
        val piece = CalendarPiece.of(kind)
        if (piece == null) {
            BitraIconImage(icon = BitraIcon.Plus, tint = FaintInk)
        } else {
            Image(
                painter = painterResource(piece.image),
                contentDescription = null,
                modifier = Modifier.size(DISH_PIECE),
            )
        }
    }
}

@Composable
private fun TitleField(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.titleLarge.copy(
        fontSize = 21.textDp,
        lineHeight = 30.textDp,
        color = MaterialTheme.colorScheme.onBackground,
    )
    val hint = stringResource(if (form.kind.hasIcon) form.kind.label else R.string.calendar_form_hint)
    BasicTextField(
        value = form.title,
        onValueChange = { onIntent(ScheduleFormIntent.TypeTitle(it)) },
        singleLine = true,
        textStyle = style,
        cursorBrush = SolidColor(BitraWalnut),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Done,
        ),
        modifier = modifier,
        decorationBox = { inner ->
            Box(modifier = Modifier.padding(vertical = 10.dp)) {
                if (form.title.isEmpty()) Text(text = hint, style = style, color = FaintInk)
                inner()
            }
        },
    )
}

/** 반복 · 알림. */
@Composable
private fun MoreChoices(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
    Column {
        ChoiceLine(
            stringResource(R.string.calendar_form_repeat),
            Choices(
                Choice(stringResource(R.string.calendar_form_once), selected = !form.yearly) {
                    onIntent(ScheduleFormIntent.TurnYearly(false))
                },
                Choice(stringResource(R.string.calendar_detail_yearly), selected = form.yearly) {
                    onIntent(ScheduleFormIntent.TurnYearly(true))
                },
            ),
        )
        val reminders = ScheduleReminder.entries.map { reminder ->
            Choice(stringResource(reminder.label), selected = reminder == form.reminder) {
                onIntent(ScheduleFormIntent.ChooseReminder(reminder))
            }
        }
        ChoiceLine(stringResource(R.string.calendar_form_reminder), Choices(reminders))
    }
}

/** 새로 적을 때는 저장 하나, 고칠 때는 왼쪽에 지우기가 함께 있다. 닫기는 시트를 내리면 된다. */
@Composable
private fun FormButtons(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
    val untitled = stringResource(form.kind.label)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(start = SIDE, end = SIDE, top = 12.dp, bottom = 16.dp),
    ) {
        if (form.id != null) {
            BitraSecondaryButton(
                text = stringResource(R.string.calendar_form_delete),
                onClick = { onIntent(ScheduleFormIntent.Delete) },
                modifier = Modifier.weight(1f),
            )
        }
        BitraButton(
            text = stringResource(R.string.calendar_form_save),
            onClick = { onIntent(ScheduleFormIntent.Save(untitled)) },
            enabled = form.canSave,
            containerColor = BitraWalnut,
            contentColor = Color.White,
            modifier = Modifier.weight(SAVE_WEIGHT),
        )
    }
}

private const val SAVE_WEIGHT = 2f
private val SIDE = 24.dp
private val DISH_SIZE = 56.dp
private val DISH_PIECE = 42.dp
