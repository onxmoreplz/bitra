package com.habittracker.bitra.feature.calendar

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconImage
import com.habittracker.bitra.core.designsystem.component.BitraScreenHeader
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.CalendarPiece
import com.habittracker.bitra.core.designsystem.component.buttonWidth
import com.habittracker.bitra.core.designsystem.motion.BitraMotion
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.model.ScheduleKind
import com.habittracker.bitra.core.model.ScheduleReminder
import java.time.LocalDate

/**
 * 일정을 적고 고치는 화면 (2026-12-24, 2026-12-27 바텀 시트에서 한 화면으로): 병 수정 화면처럼 달력 위에 겹쳐 그리고
 * [CalendarState.form] 으로 열고 닫는다. 뒤로 가면 저장하지 않고 닫는다.
 */
@Composable
internal fun ScheduleFormOverlay(
    state: CalendarState,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(enabled = state.form != null) { onIntent(ScheduleFormIntent.Close) }
    AnimatedContent(
        targetState = state.form,
        // 값을 고치는 동안은 같은 화면이다. 열고 닫을 때만 움직인다
        contentKey = { it != null },
        transitionSpec = {
            (fadeIn(BitraMotion.screenFade()) + slideInVertically(BitraMotion.screen()) { it / SLIDE_FRACTION })
                .togetherWith(
                    fadeOut(BitraMotion.screenFade()) +
                        slideOutVertically(BitraMotion.screen()) { it / SLIDE_FRACTION },
                )
        },
        label = "scheduleForm",
        modifier = modifier.fillMaxSize(),
    ) { form ->
        if (form != null) ScheduleFormWithIcons(state = state, form = form, onIntent = onIntent)
    }
}

/** 적는 화면과, 아이콘 자리를 누르면 그 위로 올라오는 [IconSheet]. */
@Composable
private fun ScheduleFormWithIcons(state: CalendarState, form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
    var choosingIcon by rememberSaveable { mutableStateOf(false) }
    ScheduleFormPage(
        form = form,
        today = state.today,
        onIntent = onIntent,
        onOpenIcons = { choosingIcon = true },
        // 아래 달력이 눌리지 않게 빈 곳의 누름을 받아 둔다
        modifier = Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
        ),
    )
    if (choosingIcon) {
        IconSheet(
            selected = form.kind,
            unlocked = state.iconsUnlocked,
            onChoose = { onIntent(ScheduleFormIntent.ChooseKind(it)) },
            onDismiss = { choosingIcon = false },
        )
    }
}

/**
 * 위에서부터 무엇을(아이콘과 이름) → 언제(시작과 종료) → 하루 종일·매년 → 알림. 상자로 묶지 않고 여백과 가는 선으로 나눈다.
 * 저장 버튼은 늘 아래에 붙어 있고, 넘치는 내용은 그 위에서 스크롤한다.
 */
@Composable
internal fun ScheduleFormPage(
    form: ScheduleForm,
    today: LocalDate?,
    onIntent: (CalendarIntent) -> Unit,
    onOpenIcons: () -> Unit,
    modifier: Modifier = Modifier,
    /** 처음부터 펼쳐 둘 고르기 (미리 보기용). */
    initiallyOpen: WhenPart? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().background(Color.White).windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        BitraScreenHeader(
            backDescription = stringResource(R.string.calendar_back),
            onBack = { onIntent(ScheduleFormIntent.Close) },
            title = stringResource(if (form.id == null) R.string.calendar_form_new else R.string.calendar_form_edit),
            modifier = Modifier.padding(start = SIDE, top = 8.dp, bottom = 8.dp),
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                // 펼친 폴드·태블릿에서는 시작과 종료가 멀리 떨어지지 않게 가운데로 모은다
                .fillMaxWidth()
                .wrapContentWidth()
                .widthIn(max = FORM_MAX_WIDTH)
                .padding(start = SIDE, end = SIDE, top = 12.dp, bottom = 16.dp),
        ) {
            TitleRow(form = form, onIntent = onIntent, onOpenIcons = onOpenIcons)
            WhenSection(
                form = form,
                today = today,
                onIntent = onIntent,
                modifier = Modifier.padding(top = 32.dp),
                initiallyOpen = initiallyOpen,
            )
            ReminderLine(form = form, onIntent = onIntent)
        }
        FormButtons(form = form, onIntent = onIntent)
    }
}

/** 아이콘 자리와 이름. 이름은 상자 없이 마루부리로 밑줄 위에 바로 쓴다. 비워 두면 고른 아이콘의 이름이 된다. */
@Composable
private fun TitleRow(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit, onOpenIcons: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
        IconTile(kind = form.kind, onClick = onOpenIcons)
        Column(verticalArrangement = Arrangement.Bottom, modifier = Modifier.weight(1f).height(TILE_HEIGHT)) {
            TitleField(form = form, onIntent = onIntent, modifier = Modifier.fillMaxWidth())
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.onBackground))
        }
    }
}

/** 아이콘이 놓이는 옅은 자리. 비어 있으면 + 와 "아이콘" 이 보인다. */
@Composable
private fun IconTile(kind: ScheduleKind, onClick: () -> Unit) {
    val description = if (kind.hasIcon) {
        stringResource(R.string.calendar_form_icon_change, stringResource(kind.label))
    } else {
        stringResource(R.string.calendar_form_icon_add)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(TILE_WIDTH, TILE_HEIGHT)
            .background(DishFill, RoundedCornerShape(TILE_CORNER))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .clearAndSetSemantics { contentDescription = description },
    ) {
        val piece = CalendarPiece.of(kind)
        if (piece == null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BitraIconImage(icon = BitraIcon.Plus, tint = LabelInk, size = 18.dp)
                Text(
                    text = stringResource(R.string.calendar_form_icon),
                    style = MaterialTheme.typography.bodySmall,
                    color = LabelInk,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        } else {
            Image(
                painter = painterResource(piece.image),
                contentDescription = null,
                modifier = Modifier.size(TILE_PIECE),
            )
        }
    }
}

@Composable
private fun TitleField(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.titleLarge.copy(
        fontSize = 22.textDp,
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
            Box(modifier = Modifier.padding(top = 10.dp, bottom = 12.dp)) {
                if (form.title.isEmpty()) Text(text = hint, style = style, color = FaintInk)
                inner()
            }
        },
    )
}

@Composable
private fun ReminderLine(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
    val reminders = ScheduleReminder.entries.map { reminder ->
        Choice(stringResource(reminder.label), selected = reminder == form.reminder) {
            onIntent(ScheduleFormIntent.ChooseReminder(reminder))
        }
    }
    ChoiceLine(stringResource(R.string.calendar_form_reminder), Choices(reminders))
}

/** 새로 적을 때는 저장 하나, 고칠 때는 왼쪽에 삭제가 함께 있다. 닫기는 뒤로 가면 된다. */
@Composable
private fun FormButtons(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
    val untitled = stringResource(form.kind.label)
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(start = SIDE, end = SIDE, top = 12.dp, bottom = 16.dp).buttonWidth(),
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
            modifier = Modifier.weight(SAVE_WEIGHT),
        )
    }
}

private const val SAVE_WEIGHT = 2f
private val SIDE = 24.dp
private val TILE_WIDTH = 72.dp
private val TILE_HEIGHT = 88.dp
private val TILE_PIECE = 52.dp
private val FORM_MAX_WIDTH = 520.dp
private const val SLIDE_FRACTION = 12
