package com.habittracker.bitra.feature.diary

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.component.BitraIcon
import com.habittracker.bitra.core.designsystem.component.BitraIconButton
import com.habittracker.bitra.core.designsystem.component.PickedDot
import com.habittracker.bitra.core.designsystem.component.RoomLight
import com.habittracker.bitra.core.designsystem.component.Text
import com.habittracker.bitra.core.designsystem.component.WEEK_DAYS
import com.habittracker.bitra.core.designsystem.component.asDateTitle
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.designsystem.component.rememberDateFormat
import com.habittracker.bitra.core.designsystem.theme.DayNight
import com.habittracker.bitra.core.designsystem.theme.Fraunces
import com.habittracker.bitra.core.designsystem.theme.GowunDodum
import com.habittracker.bitra.core.designsystem.theme.MaruBuri
import com.habittracker.bitra.core.designsystem.theme.NightTones
import com.habittracker.bitra.core.designsystem.theme.textDp
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale
import java.time.format.TextStyle as DateNameStyle

/**
 * 벽에 건 한 달 (2027-01-01 사용자 선택 "도자기 이름표"). 날마다 작은 황동 핀이 박혀 있고, 글을 쓰면 도자기 이름표가 걸린다.
 * 고른 날은 같은 이름표에 짙은 철유를 입힌다. 글이 없는 날을 고르면 숫자 아래 점 하나를 찍는다. 오늘은 숫자가 흙색이다.
 * 칸의 높이([dayHeight])는 부르는 쪽이 화면에 맞춰 정한다 ([MonthHeadHeight] 를 뺀 나머지를 주의 수로 나눈다).
 */
@Composable
internal fun DiaryMonth(
    month: YearMonth,
    state: DiaryListState,
    onIntent: (DiaryListIntent) -> Unit,
    dayHeight: Dp,
    light: RoomLight,
    modifier: Modifier = Modifier,
) {
    val written = remember(state.entries) { state.entries.mapTo(HashSet()) { it.date } }
    val arrived = rememberArrival(state)
    val art = rememberCeramicTagArt()
    Column(modifier = modifier.fillMaxWidth()) {
        MonthHeading(month = month, state = state, onIntent = onIntent)
        WeekdayRow()
        rememberWeeks(month).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth().height(dayHeight)) {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        if (date != null) {
                            key(date) {
                                DayCell(
                                    date = date,
                                    state = state,
                                    tag = DayTag(
                                        written = date in written,
                                        picked = date == state.selected,
                                        variant = variantOf(date),
                                        arrives = date == arrived,
                                        isFuture = state.today?.let { date > it } == true,
                                    ),
                                    art = art,
                                    light = light,
                                    onClick = { onIntent(DiaryListIntent.SelectDate(date)) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 이 화면을 마지막으로 본 뒤에 새로 쓴 글의 날짜. 그날의 이름표만 걸리는 움직임을 보인다.
 * 처음 열었을 때와, 동기화로 여러 편이 한꺼번에 들어왔을 때는 모두 걸린 채로 보인다.
 */
@Composable
private fun rememberArrival(state: DiaryListState): LocalDate? {
    val written = remember(state.entries) { state.entries.mapTo(HashSet()) { it.date } }
    var hung by rememberSaveable { mutableStateOf<LongArray?>(null) }
    val arrived = remember(written) { newlyWritten(hung, written) }
    LaunchedEffect(written) { hung = written.map(LocalDate::toEpochDay).toLongArray() }
    return arrived
}

@Composable
internal fun rememberWeeks(month: YearMonth): List<List<LocalDate?>> {
    val locale = Locale.getDefault()
    return remember(month, locale) { monthWeeks(month, WeekFields.of(locale).firstDayOfWeek) }
}

/**
 * 큰 달 이름과 작은 해. 달 이름이 숫자로 시작하는 언어("12월", "12月")에서는 숫자만 크게 세우고, 이름으로 부르는 언어
 * ("December")에서는 이름을 크게 적는다.
 */
@Composable
private fun MonthHeading(month: YearMonth, state: DiaryListState, onIntent: (DiaryListIntent) -> Unit) {
    val locale = Locale.getDefault()
    val spoken = rememberDateFormat("yMMMM").format(month)
    val name = month.month.getDisplayName(DateNameStyle.FULL_STANDALONE, locale).asDateTitle(locale)
    val number = name.takeWhile(Char::isDigit)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(HeadingHeight)) {
        Row(
            modifier = Modifier.weight(1f).padding(start = GridInset).clearAndSetSemantics {
                contentDescription = spoken
                heading()
            },
        ) {
            if (number.isNotEmpty()) {
                Text(
                    text = number,
                    style = MonthNumberStyle,
                    color = PressInk,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline().padding(end = 6.dp),
                )
            }
            Text(
                text = name.removePrefix(number),
                style = if (number.isEmpty()) MonthNameStyle else MonthUnitStyle,
                color = PressInk,
                maxLines = 1,
                // 달 이름이 길어도 해가 먼저 제 폭을 갖는다
                modifier = Modifier.weight(1f, fill = false).alignByBaseline(),
            )
            Text(
                text = month.year.toString(),
                style = YearStyle,
                color = PressSoft,
                maxLines = 1,
                modifier = Modifier.alignByBaseline().padding(start = 8.dp),
            )
        }
        BitraIconButton(
            icon = BitraIcon.Back,
            contentDescription = stringResource(R.string.diary_previous_month),
            enabled = state.canGoPrevious,
            onClick = { onIntent(DiaryListIntent.PreviousMonth) },
        )
        BitraIconButton(
            icon = BitraIcon.Forward,
            contentDescription = stringResource(R.string.diary_next_month),
            enabled = state.canGoNext,
            onClick = { onIntent(DiaryListIntent.NextMonth) },
        )
    }
}

@Composable
private fun WeekdayRow() {
    val locale = Locale.getDefault()
    val firstDay = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    Row(modifier = Modifier.fillMaxWidth().height(WeekdayHeight).clearAndSetSemantics {}) {
        repeat(WEEK_DAYS) { column ->
            Text(
                text = firstDay.plus(column.toLong()).getDisplayName(DateNameStyle.SHORT, locale),
                style = WeekdayStyle,
                color = PressSoft,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 하루. 이름표와 숫자는 칸이 좁으면 함께 작아진다. */
@Composable
private fun DayCell(
    date: LocalDate,
    state: DiaryListState,
    tag: DayTag,
    art: CeramicTagArt,
    light: RoomLight,
    onClick: () -> Unit,
) {
    val entryLabel = stringResource(R.string.diary_has_entry)
    val motion = rememberTagMotion(tag)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(enabled = !tag.isFuture, role = Role.Button, onClick = onClick)
            .semantics {
                selected = tag.picked
                if (tag.written) stateDescription = entryLabel
            },
    ) {
        val scale = minOf(maxHeight / FullCellHeight, maxWidth / FullCellWidth, 1f)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .ceramicTag(tag = tag, art = art, light = light, motion = motion, scale = scale)
                .then(if (tag.written) Modifier.swingingWith(motion, scale) else Modifier),
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = dayNumberStyle(tag, scale),
                color = dayNumberInk(tag = tag, isToday = date == state.today),
                softWrap = false,
                modifier = Modifier.offset(y = NumberDrop * scale),
            )
            if (!tag.written) PickedDot(selected = tag.picked, modifier = Modifier.offset(y = DotDrop * scale))
        }
    }
}

/** 이름표의 숫자는 유약 아래 눌러 찍은 것이다: 눌린 아래쪽 가장자리에 빛이 걸린다. */
@Composable
private fun dayNumberStyle(tag: DayTag, scale: Float): TextStyle {
    val size = (DIGIT_SIZE * scale).textDp
    if (!tag.written) return DigitStyle.copy(fontSize = size)
    val pressed = with(LocalDensity.current) { PressDepth.toPx() }
    return DigitStyle.copy(
        fontSize = size,
        shadow = Shadow(
            color = if (tag.picked) IronPressLight else WhitePressLight,
            offset = Offset(pressed * PRESS_LEAN, pressed),
            blurRadius = pressed * PRESS_BLUR,
        ),
    )
}

@Composable
private fun dayNumberInk(tag: DayTag, isToday: Boolean): Color = when {
    tag.written && tag.picked -> IronNumber
    // 이름표는 밤에도 희므로 그 위의 글자는 낮과 같다
    tag.written -> if (isToday) TodayNumber else WhiteNumber
    isToday -> TodayInk.now
    tag.isFuture -> PressFaint.now
    tag.picked -> PressInk
    else -> PressSoft
}

private val MonthNumberStyle = TextStyle(
    fontFamily = Fraunces,
    fontSize = 72.textDp,
    lineHeight = 80.textDp,
    letterSpacing = (-2).textDp,
)
private val MonthUnitStyle = TextStyle(fontFamily = MaruBuri, fontSize = 17.textDp, lineHeight = 24.textDp)

/** 가장 좁은 화면(320dp)에서도 가장 긴 달 이름(스페인어 Septiembre)과 해가 꺾쇠 옆에 다 들어가는 크기다. */
private val MonthNameStyle = TextStyle(fontFamily = MaruBuri, fontSize = 26.textDp, lineHeight = 34.textDp)
private val YearStyle = TextStyle(fontFamily = Fraunces, fontSize = 14.textDp, lineHeight = 18.textDp)
private val WeekdayStyle = TextStyle(fontFamily = GowunDodum, fontSize = 12.textDp, lineHeight = 16.textDp)
private val DigitStyle = TextStyle(fontFamily = Fraunces, lineHeight = 24.textDp)
private const val DIGIT_SIZE = 18f

/** 첫 칸의 숫자가 칸 가운데 있어, 달 이름과 글은 칸의 왼쪽 끝보다 이만큼 안쪽에서 시작한다. */
internal val GridInset = 14.dp
private val HeadingHeight = 96.dp
private val WeekdayHeight = 30.dp

/** 달 이름과 요일이 차지하는 높이. */
internal val MonthHeadHeight = HeadingHeight + WeekdayHeight

/** 이름표를 줄이지 않고 걸 수 있는 칸의 크기. */
private val FullCellHeight = 52.dp
private val FullCellWidth = 42.dp

/** 구멍 아래로 내려온 숫자의 자리와, 고른 날의 점. */
private val NumberDrop = 4.dp
private val DotDrop = 20.dp

/** 흰 유약 위의 철 안료, 철유 위의 흰 흙. */
private val WhiteNumber = Color(0xFF4A3B30)
private val IronNumber = Color(0xFFF1E6D6)
private val TodayNumber = Color(0xFFA04A2C)
private val TodayInk = DayNight(day = TodayNumber, night = NightTones.Clay)
private val WhitePressLight = Color(0xE6FFFFFF)
private val IronPressLight = Color(0x99000000)
private val PressDepth = 0.7.dp
private const val PRESS_LEAN = 0.6f
private const val PRESS_BLUR = 0.6f
