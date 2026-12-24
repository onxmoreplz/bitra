package com.habittracker.bitra.feature.calendar

import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.habittracker.bitra.core.designsystem.theme.textDp
import androidx.compose.ui.zIndex
import com.habittracker.bitra.core.designsystem.component.CalendarDayArt
import com.habittracker.bitra.core.designsystem.component.CalendarLayout
import com.habittracker.bitra.core.designsystem.component.DayLook
import com.habittracker.bitra.core.designsystem.component.HolidayBar
import com.habittracker.bitra.core.designsystem.component.drawDayPieces
import com.habittracker.bitra.core.designsystem.component.drawHolidayBar
import com.habittracker.bitra.core.designsystem.component.monthPlaque
import com.habittracker.bitra.core.designsystem.component.monthWeeks
import com.habittracker.bitra.core.model.DayMarks
import com.habittracker.bitra.core.model.HolidaySpan
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale
import kotlin.math.roundToInt
import com.habittracker.bitra.core.designsystem.R as DesignR

/**
 * 도자기 벽걸이 달력 (2026-12-23 사진 시안): 오크 막대와 삼끈으로 벽에 건 백유 판에 날짜 타일이 걸려 있다.
 * 달은 판 안의 명패, 해는 막대에 작게 찍은 낙인, 앞뒤 달로 가는 화살표와 요일은 판에 눌러 찍은 도장이다.
 * 판·막대·끈·못·화살표는 한 장의 그림(`calendar_board`)이고, 자리는 [CalendarLayout] 이 정한다. 첫 요일은 기기 지역 설정을 따른다.
 */
@Composable
internal fun CeramicBoard(
    month: YearMonth,
    art: CalendarDayArt,
    marks: MonthMarks,
    today: LocalDate,
    selectedDay: LocalDate,
    onIntent: (CalendarIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val firstDayOfWeek = remember(locale) { WeekFields.of(locale).firstDayOfWeek }
    val weeks = remember(month, firstDayOfWeek) { monthWeeks(month, firstDayOfWeek).map(::MonthWeek) }
    val board = ImageBitmap.imageResource(R.drawable.calendar_board)
    val stamps = ImageBitmap.imageResource(DesignR.drawable.weekday_stamps)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth(BOARD_SHARE)
            .aspectRatio(CalendarLayout.WIDTH / CalendarLayout.HEIGHT)
            .drawBehind {
                drawFill(board)
                drawWeekdays(stamps, firstDayOfWeek)
            },
    ) {
        val unit = maxWidth / CalendarLayout.WIDTH
        BoardTitle(month = month, unit = unit, locale = locale)
        MonthArrow(
            description = stringResource(R.string.calendar_previous_month),
            onClick = { onIntent(CalendarIntent.ShowPreviousMonth) },
            modifier = at(unit, CalendarLayout.PLAQUE_CENTER, ARROW_TOUCH, x = -CalendarLayout.ARROW_X),
        )
        MonthArrow(
            description = stringResource(R.string.calendar_next_month),
            onClick = { onIntent(CalendarIntent.ShowNextMonth) },
            modifier = at(unit, CalendarLayout.PLAQUE_CENTER, ARROW_TOUCH, x = CalendarLayout.ARROW_X),
        )
        Column(modifier = Modifier.offset(unit * CalendarLayout.GRID_LEFT, unit * CalendarLayout.GRID_TOP)) {
            weeks.forEach { week ->
                WeekRow(
                    week = week,
                    cell = DpSize(unit * CalendarLayout.CELL_WIDTH, unit * CalendarLayout.CELL_HEIGHT),
                    art = art,
                    marks = marks,
                    today = today,
                    selectedDay = selectedDay,
                    onSelectDay = { onIntent(CalendarIntent.SelectDay(it)) },
                )
            }
        }
    }
}

/** 막대의 낙인(해)과 판의 명패(달). 읽어 주는 글은 명패 하나에 "2026년 12월" 로 모은다. */
@Composable
private fun BoxScope.BoardTitle(month: YearMonth, unit: Dp, locale: Locale) {
    val formatter = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, TITLE_PATTERN_SKELETON), locale)
    }
    val title = formatter.format(month)
    Box(
        contentAlignment = Alignment.Center,
        modifier = at(unit, CalendarLayout.BAR_CENTER, YEAR_BOX),
    ) {
        Text(text = month.year.toString(), style = BrandedYear, modifier = Modifier.clearAndSetSemantics {})
    }
    Image(
        painter = painterResource(monthPlaque(month.month)),
        contentDescription = null,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .offset(y = unit * (CalendarLayout.PLAQUE_CENTER - CalendarLayout.PLAQUE_HEIGHT / 2f))
            .size(unit * CalendarLayout.PLAQUE_WIDTH, unit * CalendarLayout.PLAQUE_HEIGHT)
            .semantics {
                contentDescription = title
                heading()
            },
    )
}

/** 판에 찍힌 화살표 위의 누르는 자리. 그림은 판에 이미 있다. */
@Composable
private fun MonthArrow(description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
    )
}

@Composable
private fun WeekRow(
    week: MonthWeek,
    cell: DpSize,
    art: CalendarDayArt,
    marks: MonthMarks,
    today: LocalDate,
    selectedDay: LocalDate,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 고른 날의 바탕이 위아래 줄의 타일을 덮지 않게 그 줄을 먼저 그린다
    val picked = selectedDay in week.days
    val bars = remember(week, marks) { marks.barsIn(week) }
    val overlay = Modifier.drawWithContent {
        drawContent()
        // 연휴 막대는 타일들 위에, 조각은 그 막대 위에 놓인다
        val middle = Offset(cell.width.roundToPx() / 2f, size.height / 2)
        val step = cell.width.roundToPx().toFloat()
        val unit = step / CalendarLayout.CELL_WIDTH
        bars.forEach { drawHolidayBar(art, it, middle + Offset(step * it.first, 0f), step, unit) }
        week.days.forEachIndexed { column, day ->
            if (day != null) {
                drawDayPieces(art, DayLook(day, day == today, marks[day]), middle + Offset(step * column, 0f), unit)
            }
        }
    }
    Row(modifier = modifier.zIndex(if (picked) -1f else 0f).then(overlay)) {
        week.days.forEach { day ->
            if (day == null) {
                Spacer(modifier = Modifier.size(cell))
            } else {
                DayCell(
                    day = day,
                    art = art,
                    marks = marks[day],
                    isToday = day == today,
                    selected = day == selectedDay,
                    onSelect = onSelectDay,
                    modifier = Modifier.size(cell),
                )
            }
        }
    }
}

/** 한 주(첫 요일부터 7칸). 달 밖의 칸은 null. Compose 가 안정적으로 다루도록 목록을 감싼다. */
@Immutable
internal class MonthWeek(val days: List<LocalDate?>)

/** 날짜마다 표시할 것과 연휴 기간. Compose 가 안정적으로 다루도록 감싼다. */
@Immutable
internal class MonthMarks(private val marks: Map<LocalDate, DayMarks>, private val spans: List<HolidaySpan>) {
    operator fun get(day: LocalDate): DayMarks = marks[day] ?: DayMarks.NONE

    /** [week] 에 걸치는 연휴 막대들. */
    fun barsIn(week: MonthWeek): List<HolidayBar> = spans.mapNotNull { span ->
        val covered = week.days.indices.filter { i -> week.days[i]?.let { it >= span.start && it <= span.end } == true }
        if (covered.isEmpty()) return@mapNotNull null
        HolidayBar(
            first = covered.first(),
            last = covered.last(),
            fromEarlier = week.days[covered.first()] != span.start,
            intoLater = week.days[covered.last()] != span.end,
        )
    }
}

private fun DrawScope.drawFill(image: ImageBitmap) = drawImage(
    image = image,
    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
    filterQuality = FilterQuality.High,
)

/** 판에 찍은 요일. 그림에는 월요일부터 일요일까지 일곱 칸이 있고, 첫 요일부터 차례로 옮겨 그린다. */
private fun DrawScope.drawWeekdays(stamps: ImageBitmap, first: DayOfWeek) {
    val unit = size.width / CalendarLayout.WIDTH
    val source = IntSize(stamps.width / CalendarLayout.COLUMNS, stamps.height)
    val target = IntSize((CalendarLayout.CELL_WIDTH * unit).roundToInt(), (WEEKDAY_HEIGHT * unit).roundToInt())
    for (column in 0 until CalendarLayout.COLUMNS) {
        val left = (CalendarLayout.GRID_LEFT + CalendarLayout.CELL_WIDTH * column) * unit
        drawImage(
            image = stamps,
            srcOffset = IntOffset(first.plus(column.toLong()).ordinal * source.width, 0),
            srcSize = source,
            dstOffset = IntOffset(
                left.roundToInt(),
                ((CalendarLayout.WEEKDAY_CENTER - WEEKDAY_HEIGHT / 2f) * unit).roundToInt(),
            ),
            dstSize = target,
            filterQuality = FilterQuality.High,
        )
    }
}

/** 위 가운데에서 단위로 ([x], [centerY]) 떨어진 곳에 가운데를 둔 [side] 크기의 정사각형 자리. */
private fun BoxScope.at(unit: Dp, centerY: Float, side: Dp, x: Float = 0f): Modifier =
    Modifier.align(Alignment.TopCenter).offset(x = unit * x, y = unit * centerY - side / 2).size(side)

/** 나무에 찍은 낙인: 탄 자국은 짙고, 아래 턱이 가는 빛을 받는다. */
private val BrandedYear = TextStyle(
    fontFamily = FontFamily(Font(R.font.cutive_digits)),
    fontSize = 11.textDp,
    letterSpacing = 1.5.textDp,
    color = Color(0xE63A1F0E),
    shadow = Shadow(Color(0x66FFE9C8), Offset(0f, 1.5f), blurRadius = 0.5f),
)

private const val TITLE_PATTERN_SKELETON = "yMMMM"
private const val WEEKDAY_HEIGHT = 18f
private val ARROW_TOUCH = 48.dp
private val YEAR_BOX = 56.dp

/** 달력 그림의 폭. 양옆 그림자 여백까지다. */
private const val BOARD_SHARE = 0.975f

/** 달력이 차지하는 높이: [width] 는 달력을 놓을 칸의 너비. 화면이 낮은지 가늠하는 데 쓴다. */
internal fun ceramicBoardHeight(width: Dp): Dp = width * BOARD_SHARE * CalendarLayout.HEIGHT / CalendarLayout.WIDTH
