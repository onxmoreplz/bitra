package com.habittracker.bitra.feature.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.textDp
import com.habittracker.bitra.core.designsystem.component.BitraButton
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.BitraSecondaryButton
import com.habittracker.bitra.core.designsystem.component.BitraSheet
import com.habittracker.bitra.core.designsystem.component.BitraWalnut
import com.habittracker.bitra.core.designsystem.component.CalendarDayArt
import com.habittracker.bitra.core.designsystem.component.DayLook
import com.habittracker.bitra.core.designsystem.component.TimeWheel
import com.habittracker.bitra.core.designsystem.component.drawDayPieces
import com.habittracker.bitra.core.designsystem.component.drawDayTile
import com.habittracker.bitra.core.model.ScheduleReminder
import java.time.format.DateTimeFormatter

/**
 * 날짜를 누르면 올라오는 그날의 창 (2026-12-23): 맨 위에 그날의 도자기 타일, 이미 적은 일정, 그 아래에 새 일정을 적는 자리.
 * 타일은 지금 고르는 대로(아이콘·고리) 바로 바뀌어, 저장하면 달력에 어떻게 걸릴지 보여 준다.
 * 상자·스위치·칩을 두지 않는다: 종이에 쓰듯 이름을 적고, 조각을 집고, 말을 고른다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DaySheet(
    state: CalendarState,
    form: ScheduleForm,
    art: CalendarDayArt,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    BitraSheet(onDismissRequest = { onIntent(ScheduleFormIntent.Close) }, modifier = modifier) {
        DaySheetContent(state = state, form = form, art = art, onIntent = onIntent)
    }
}

/** 저장 버튼은 늘 아래에 붙어 있고, 넘치는 내용은 그 위에서 스크롤한다. */
@Composable
internal fun DaySheetContent(
    state: CalendarState,
    form: ScheduleForm,
    art: CalendarDayArt,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().imePadding()) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SIDE),
        ) {
            val look = DayLook(form.date, isToday = form.date == state.today, marks = state.formPreview)
            DayHeader(look = look, art = art, onIntent = onIntent)
            // 하나를 고치는 동안에는 그것만 보인다
            if (form.id == null) {
                state.formDay.schedules.forEach { schedule ->
                    ScheduleRow(schedule = schedule, onClick = { onIntent(CalendarIntent.OpenSchedule(schedule.id)) })
                    SheetLine()
                }
            }
            TitleField(form = form, onIntent = onIntent)
            IconPicker(
                selected = form.kind,
                unlocked = state.iconsUnlocked,
                onChoose = { onIntent(ScheduleFormIntent.ChooseKind(it)) },
                modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
            )
            SheetLine()
            FormChoices(form = form, onIntent = onIntent)
        }
        FormButtons(form = form, onIntent = onIntent)
    }
}

/** 그날의 타일과 날짜. 화살표로 하루씩 옮긴다 (고치는 중이면 그 일정의 날짜가 바뀐다). */
@Composable
private fun DayHeader(look: DayLook, art: CalendarDayArt, onIntent: (CalendarIntent) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    // 기기 형식은 영어를 "2026 Thursday" 로 늘어놓아 순서를 언어팩에서 정한다 (2026-12-24)
    val yearPattern = stringResource(R.string.calendar_form_year_pattern)
    val weekday = remember(look.day, locale, yearPattern) {
        DateTimeFormatter.ofPattern(yearPattern, locale).format(look.day)
    }
    val holidays = look.marks.holidays.map { holidayLabel(it) }.joinToString()
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        // 타일의 그림자 여백만큼 왼쪽으로 당겨 아래 글줄과 왼쪽 끝을 맞춘다
        Spacer(
            modifier = Modifier
                .offset(x = -TileMargin)
                .size(TILE_SIZE)
                .drawBehind {
                    val unit = size.width / TILE_UNITS
                    drawDayTile(art, look, center, unit)
                    drawDayPieces(art, look, center, unit)
                },
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            Text(
                text = remember(look.day, locale) { dayFormatter(locale, "MMMMd").format(look.day) },
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = buildAnnotatedString {
                    append(weekday)
                    if (holidays.isNotEmpty()) withStyle(SpanStyle(color = HolidayInk)) { append("  $holidays") }
                },
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.textDp, lineHeight = 20.textDp),
                color = LabelInk,
            )
        }
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.calendar_form_day_before),
            onClick = { onIntent(ScheduleFormIntent.MoveDate(-1)) },
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.calendar_form_day_after),
            onClick = { onIntent(ScheduleFormIntent.MoveDate(1)) },
            modifier = Modifier.offset(x = 12.dp),
        )
    }
}

/** 일정 이름. 상자 없이 큰 마루부리로 바로 쓰고 아래에 가는 줄 하나만 긋는다. 비워 두면 고른 아이콘의 이름이 된다. */
@Composable
private fun TitleField(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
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
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Column {
                Box(modifier = Modifier.padding(top = 18.dp, bottom = 14.dp)) {
                    if (form.title.isEmpty()) Text(text = hint, style = style, color = FaintInk)
                    inner()
                }
                SheetLine()
            }
        },
    )
}

/** 시간 · 반복 · 알림. */
@Composable
private fun FormChoices(form: ScheduleForm, onIntent: (CalendarIntent) -> Unit) {
    Column {
        ChoiceLine(
            stringResource(R.string.calendar_form_time),
            Choices(
                Choice(stringResource(R.string.calendar_all_day), selected = form.time == null) {
                    onIntent(ScheduleFormIntent.TurnTime(false))
                },
                Choice(
                    text = form.time?.let { rememberTimeText(it) } ?: stringResource(R.string.calendar_form_time_set),
                    selected = form.time != null,
                ) { onIntent(ScheduleFormIntent.TurnTime(true)) },
            ),
        )
        AnimatedVisibility(visible = form.time != null) {
            // 휠을 끝까지 돌린 손짓이 창을 끌어내리지 않게 여기서 멈춘다. 닫히는 동안에도 마지막 시각을 보여 준다
            Box(modifier = Modifier.nestedScroll(KeepScrollInside).padding(bottom = 10.dp)) {
                TimeWheel(
                    time = form.time ?: CalendarReducer.DEFAULT_TIME,
                    onTimeChange = { onIntent(ScheduleFormIntent.ChooseTime(it)) },
                )
            }
        }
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

private object KeepScrollInside : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}

private const val SAVE_WEIGHT = 2f
private val SIDE = 24.dp
private val TILE_SIZE = 92.dp

/** 타일 그림 칸을 [TILE_SIZE] 안에 몇 단위로 담을지. 붙은 조각까지 들어오는 크기다. */
private const val TILE_UNITS = 58f
private val TileMargin = 12.dp
private val HolidayInk = Color(0xFFA83426)
